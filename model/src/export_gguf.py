#!/usr/bin/env python3
"""Merge QinAi-1.7B LoRA adapter and export quantized GGUF files for Galaxy Z Flip 5.

Default quantizations:
- q4_k_m (~1.11 GB): Ultra-safe on One UI 7 + 8GB RAM (~1.5 GB total RSS with Q8_0 KV cache)
- q5_k_m (~1.28 GB): Slightly sharper coding & roleplay prose (~1.7 GB total RSS)
"""

from __future__ import annotations

import argparse
from pathlib import Path
from typing import Any, Dict, List

import yaml


def write_modelfile(gguf_path: Path, output_dir: Path) -> Path:
    """Create a ready-to-use Ollama Modelfile alongside the GGUF export."""
    modelfile_content = f"""FROM ./{gguf_path.name}

PARAMETER temperature 0.6
PARAMETER top_p 0.95
PARAMETER top_k 20
PARAMETER repeat_penalty 1.05
PARAMETER num_ctx 4096

SYSTEM \"\"\"You are QinAi, a sharp local software engineer and immersive roleplay companion. Use /think for deep coding and debugging, or /no_think for fast roleplay and concise answers.\"\"\"
"""
    modelfile_path = output_dir / "Modelfile"
    modelfile_path.write_text(modelfile_content, encoding="utf-8")
    return modelfile_path


def export_gguf(
    config_path: Path,
    adapter_dir: Path,
    output_dir: Path | None = None,
    quantizations: List[str] | None = None,
    hf_repo: str | None = None,
    hf_token: str | None = None,
) -> List[Path]:
    from unsloth import FastLanguageModel

    cfg: Dict[str, Any] = yaml.safe_load(config_path.read_text(encoding="utf-8"))
    m_cfg = cfg["model"]
    e_cfg = cfg["export"]

    out_dir = Path(output_dir or e_cfg["output_dir"])
    out_dir.mkdir(parents=True, exist_ok=True)
    quants = quantizations or list(e_cfg.get("quantizations", ["q4_k_m", "q5_k_m"]))

    print(f"Loading trained LoRA adapter from: {adapter_dir}")
    model, tokenizer = FastLanguageModel.from_pretrained(
        model_name=str(adapter_dir),
        max_seq_length=int(m_cfg["max_seq_length"]),
        dtype=m_cfg.get("dtype"),
        load_in_4bit=bool(m_cfg.get("load_in_4bit", True)),
    )

    exported_files: List[Path] = []
    for quant in quants:
        print(f"\nExporting GGUF quantization: {quant} -> {out_dir}")
        model.save_pretrained_gguf(
            str(out_dir),
            tokenizer,
            quantization_method=quant,
        )

    for gguf in sorted(out_dir.glob("*.gguf")):
        size_mb = gguf.stat().st_size / (1024 * 1024)
        est_rss_mb = size_mb + 380  # ~120MB Q8_0 KV cache (4096 ctx) + ~260MB compute/runtime
        print(f"  [READY] {gguf.name}: {size_mb:.0f} MB on disk (est. ~{est_rss_mb:.0f} MB RAM on Z Flip 5)")
        exported_files.append(gguf)

    if exported_files:
        primary = next((p for p in exported_files if "q4_k_m" in p.name.lower()), exported_files[0])
        mf = write_modelfile(primary, out_dir)
        print(f"  [READY] Ollama Modelfile: {mf}")

    if hf_repo:
        print(f"\nUploading GGUF quantizations {quants} to Hugging Face Hub: {hf_repo}")
        model.push_to_hub_gguf(
            hf_repo,
            tokenizer,
            quantization_method=quants,
            token=hf_token,
        )

    return exported_files


def main() -> None:
    parser = argparse.ArgumentParser(description="Merge LoRA and export GGUF for Galaxy Z Flip 5")
    parser.add_argument("--config", type=Path, default=Path("config/model_config.yaml"))
    parser.add_argument("--adapter-dir", type=Path, default=Path("outputs/qinai-1.7b-lora/final_adapter"))
    parser.add_argument("--output-dir", type=Path, default=None)
    parser.add_argument("--quants", nargs="+", default=None, help="Quantization methods (e.g. q4_k_m q5_k_m)")
    parser.add_argument("--hf-repo", type=str, default=None, help="Optional Hugging Face repo id (user/QinAi-1.7B-GGUF)")
    parser.add_argument("--hf-token", type=str, default=None, help="Optional HF write token")
    args = parser.parse_args()

    export_gguf(
        config_path=args.config,
        adapter_dir=args.adapter_dir,
        output_dir=args.output_dir,
        quantizations=args.quants,
        hf_repo=args.hf_repo,
        hf_token=args.hf_token,
    )


if __name__ == "__main__":
    main()
