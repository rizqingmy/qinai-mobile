#!/usr/bin/env python3
"""Build a balanced, deduplicated Coding + Reasoning + Roleplay dataset for QinAi-1.7B.

Supports:
- Full mode (pulls verified Hugging Face datasets via streaming + local curated seed pack)
- Offline/seed-only mode (--seed-only) for fast smoke tests without downloading HF data
"""

from __future__ import annotations

import argparse
import json
import random
from collections import Counter
from pathlib import Path
from typing import Any, Callable, Dict, Iterable, List, Optional

import yaml

from src.formatting import (
    conversation_fingerprint,
    parse_codefeedback,
    parse_finetome,
    parse_hieunguyenminh_roleplay,
    parse_multi_character_dialogue,
    parse_opencode_reasoning,
    validate_messages,
)

PARSERS: Dict[str, Callable[[Dict[str, Any], int], Optional[Dict[str, Any]]]] = {
    "code_reasoning": parse_opencode_reasoning,
    "code_practical": parse_codefeedback,
    "roleplay_character": parse_hieunguyenminh_roleplay,
    "roleplay_scene": parse_multi_character_dialogue,
    "general_instruct": parse_finetome,
}


def load_seed_file(path: Path, max_chars: int, repeat: int = 1) -> List[Dict[str, Any]]:
    """Load and validate curated local JSONL seed conversations."""
    if not path.exists():
        return []
    records: List[Dict[str, Any]] = []
    with path.open("r", encoding="utf-8") as f:
        for line_no, line in enumerate(f, start=1):
            line = line.strip()
            if not line:
                continue
            item = json.loads(line)
            msgs = item.get("messages", [])
            if not validate_messages(msgs, max_chars=max_chars):
                raise ValueError(f"Invalid seed conversation at {path}:{line_no}")
            records.append(item)

    return records * max(1, repeat)


def collect_hf_source(
    source_name: str,
    hf_id: str,
    split: str,
    target_count: int,
    max_chars: int,
    seen_fps: set[str],
    seed: int = 42,
) -> List[Dict[str, Any]]:
    """Stream and normalize `target_count` valid unique samples from a Hugging Face dataset."""
    from datasets import load_dataset

    parser = PARSERS[source_name]
    ds: Iterable[Dict[str, Any]] = load_dataset(hf_id, split=split, streaming=True)
    # Shuffle buffer for streaming diversity
    if hasattr(ds, "shuffle"):
        ds = ds.shuffle(seed=seed, buffer_size=2000)

    collected: List[Dict[str, Any]] = []
    scanned = 0
    max_scan = max(target_count * 12, 5000)

    for row in ds:
        scanned += 1
        parsed = parser(row, max_chars)
        if parsed is not None:
            fp = conversation_fingerprint(parsed["messages"])
            if fp not in seen_fps:
                seen_fps.add(fp)
                collected.append(parsed)
                if len(collected) >= target_count:
                    break
        if scanned >= max_scan:
            break

    print(f"[{source_name}] collected {len(collected)}/{target_count} (scanned {scanned} rows from {hf_id})")
    return collected


def build_dataset(
    config_path: Path,
    output_dir: Path,
    total_samples_override: Optional[int] = None,
    seed_only: bool = False,
) -> Dict[str, Any]:
    """Assemble, shuffle, split, and write train.jsonl and val.jsonl."""
    cfg = yaml.safe_load(config_path.read_text(encoding="utf-8"))
    ds_cfg = cfg["dataset"]

    project_root = config_path.resolve().parent.parent
    seed_file = project_root / ds_cfg["local_seed_file"]
    max_chars = int(ds_cfg.get("max_chars_per_sample", 11000))
    seed = int(ds_cfg.get("seed", 42))
    val_ratio = float(ds_cfg.get("val_split_ratio", 0.03))
    total_samples = int(total_samples_override or ds_cfg.get("total_samples", 6000))
    seed_repeat = int(ds_cfg.get("local_seed_repeat", 8))

    rng = random.Random(seed)
    all_records: List[Dict[str, Any]] = []
    seen_fps: set[str] = set()

    # 1. Load local curated anchor examples (allowed to repeat to sharpen mode switching)
    seed_records = load_seed_file(seed_file, max_chars=max_chars, repeat=1 if seed_only else seed_repeat)
    for rec in seed_records:
        seen_fps.add(conversation_fingerprint(rec["messages"]))
    all_records.extend(seed_records)
    print(f"[local_seed] loaded {len(seed_records)} anchor samples from {seed_file}")

    # 2. Stream Hugging Face datasets unless running offline smoke test
    if not seed_only:
        remaining = max(0, total_samples - len(seed_records))
        sources = ds_cfg["sources"]
        weight_sum = sum(float(s["weight"]) for s in sources.values())
        for name, spec in sources.items():
            quota = int(round(remaining * (float(spec["weight"]) / weight_sum)))
            if quota <= 0:
                continue
            rows = collect_hf_source(
                source_name=name,
                hf_id=spec["hf_id"],
                split=spec.get("split", "train"),
                target_count=quota,
                max_chars=max_chars,
                seen_fps=seen_fps,
                seed=seed,
            )
            all_records.extend(rows)

    rng.shuffle(all_records)

    val_size = max(1, int(len(all_records) * val_ratio)) if len(all_records) >= 5 else 0
    val_records = all_records[:val_size]
    train_records = all_records[val_size:]

    output_dir.mkdir(parents=True, exist_ok=True)
    train_path = output_dir / "train.jsonl"
    val_path = output_dir / "val.jsonl"

    with train_path.open("w", encoding="utf-8") as f:
        for rec in train_records:
            f.write(json.dumps(rec, ensure_ascii=False) + "\n")

    with val_path.open("w", encoding="utf-8") as f:
        for rec in val_records:
            f.write(json.dumps(rec, ensure_ascii=False) + "\n")

    stats = {
        "train_count": len(train_records),
        "val_count": len(val_records),
        "categories": dict(Counter(r.get("category", "unknown") for r in all_records)),
        "modes": dict(Counter(r.get("mode", "unknown") for r in all_records)),
        "train_path": str(train_path),
        "val_path": str(val_path),
    }
    (output_dir / "dataset_stats.json").write_text(json.dumps(stats, indent=2), encoding="utf-8")
    print(f"Dataset built successfully: {json.dumps(stats, indent=2)}")
    return stats


def main() -> None:
    parser = argparse.ArgumentParser(description="Build QinAi-1.7B dual-mode training dataset")
    parser.add_argument("--config", type=Path, default=Path("config/model_config.yaml"))
    parser.add_argument("--output-dir", type=Path, default=Path("data/processed"))
    parser.add_argument("--total-samples", type=int, default=None, help="Override total sample count")
    parser.add_argument("--seed-only", action="store_true", help="Only build from local curated seed JSONL")
    args = parser.parse_args()

    build_dataset(
        config_path=args.config,
        output_dir=args.output_dir,
        total_samples_override=args.total_samples,
        seed_only=args.seed_only,
    )


if __name__ == "__main__":
    main()
