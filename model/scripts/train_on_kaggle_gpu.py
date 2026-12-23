#!/usr/bin/env python3
"""Headless free-GPU trainer launcher for QinAi-1.7B using Kaggle Kernels API (30 hrs/week free T4x2).

Usage:
  1. Provide KAGGLE_USERNAME and KAGGLE_KEY (or ~/.kaggle/kaggle.json).
  2. Run: python3 scripts/train_on_kaggle_gpu.py --username <your_kaggle_username>
  3. The script generates a self-contained Unsloth QLoRA + GGUF export kernel from
     notebooks/QinAi_1_7B_Colab_T4.ipynb, pushes it to Kaggle's free GPU queue, polls
     completion, and downloads QinAi-1.7B-Q4_K_M.gguf into exports/gguf/.
"""

from __future__ import annotations

import argparse
import json
import os
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
NOTEBOOK_PATH = ROOT / "notebooks" / "QinAi_1_7B_Colab_T4.ipynb"
STAGE_DIR = ROOT / "kaggle" / "staged"
OUT_DIR = ROOT / "exports" / "gguf"


def build_kaggle_script(nb_path: Path, dst: Path) -> None:
    """Convert Colab notebook code cells into a standalone Kaggle GPU Python script."""
    nb = json.loads(nb_path.read_text(encoding="utf-8"))
    lines = [
        "#!/usr/bin/env python3",
        "# Auto-generated headless Kaggle T4 GPU trainer for QinAi-1.7B",
        "import os, subprocess, sys",
        "",
        "def pip_install(args):",
        "    subprocess.check_call([sys.executable, '-m', 'pip', 'install', '-q'] + args)",
        "",
        "pip_install(['--no-deps', 'bitsandbytes', 'accelerate', 'peft', 'trl', 'triton', 'cut_cross_entropy', 'unsloth_zoo'])",
        "pip_install(['sentencepiece', 'protobuf', 'datasets>=3.4.1,<4.0.0', 'huggingface_hub', 'hf_transfer'])",
        "pip_install(['--no-deps', 'unsloth'])",
        "",
    ]

    for idx, cell in enumerate(nb["cells"]):
        if cell["cell_type"] != "code" or idx == 1:
            continue
        lines.append(f"\n# --- Cell {idx} ---")
        for src_line in cell["source"]:
            stripped = src_line.strip()
            if stripped.startswith("!"):
                continue
            if "SAVE_TO_GOOGLE_DRIVE = True" in src_line:
                lines.append("SAVE_TO_GOOGLE_DRIVE = False\n")
            elif "from google.colab import drive" in src_line:
                lines.append("# Google Drive disabled on Kaggle; outputs saved to /kaggle/working/\n")
            elif "drive.mount(" in src_line:
                continue
            else:
                lines.append(src_line)
        lines.append("\n")

    lines.extend([
        "\n# Copy final GGUF files to /kaggle/working/ so `kaggle kernels output` fetches them",
        "import shutil",
        "from pathlib import Path",
        "dst_root = Path('/kaggle/working')",
        "for g in Path('exports/gguf').glob('*.gguf'):",
        "    target = dst_root / f'QinAi-1.7B-{g.name.split(\"-\")[-1]}'",
        "    shutil.copy2(g, target)",
        "    print('Saved Kaggle artifact:', target, f'({target.stat().st_size / 1e6:.0f} MB)')",
    ])
    dst.write_text("".join(line if line.endswith("\n") else line + "\n" for line in lines), encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Train QinAi-1.7B headlessly on Kaggle free T4 GPU")
    parser.add_argument("--username", required=True, help="Your Kaggle username")
    parser.add_argument("--slug", default="qinai-1-7b-trainer", help="Kernel slug")
    parser.add_argument("--dry-run", action="store_true", help="Only generate staged script & metadata")
    parser.add_argument("--poll-seconds", type=int, default=30, help="Status polling interval")
    args = parser.parse_args()

    if not NOTEBOOK_PATH.exists():
        print(f"ERROR: Notebook not found at {NOTEBOOK_PATH}", file=sys.stderr)
        return 1

    STAGE_DIR.mkdir(parents=True, exist_ok=True)
    script_path = STAGE_DIR / "train_qinai_kaggle.py"
    build_kaggle_script(NOTEBOOK_PATH, script_path)

    meta = json.loads((ROOT / "kaggle" / "kernel-metadata.json").read_text(encoding="utf-8"))
    meta["id"] = f"{args.username}/{args.slug}"
    meta_path = STAGE_DIR / "kernel-metadata.json"
    meta_path.write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")

    print(f"Staged Kaggle trainer at {STAGE_DIR}")
    if args.dry_run:
        print("Dry-run complete. Inspect train_qinai_kaggle.py and kernel-metadata.json.")
        return 0

    if shutil.which("kaggle") is None:
        print("Installing kaggle CLI...")
        subprocess.check_call([sys.executable, "-m", "pip", "install", "-q", "kaggle"])

    if not (os.environ.get("KAGGLE_KEY") or (Path.home() / ".kaggle" / "kaggle.json").exists()):
        print(
            "ERROR: Missing Kaggle credentials. Set KAGGLE_USERNAME & KAGGLE_KEY env vars or ~/.kaggle/kaggle.json.",
            file=sys.stderr,
        )
        return 2

    print(f"Pushing kernel {meta['id']} to Kaggle free GPU queue...")
    subprocess.check_call(["kaggle", "kernels", "push", "-p", str(STAGE_DIR)])

    while True:
        res = subprocess.run(
            ["kaggle", "kernels", "status", meta["id"]],
            capture_output=True,
            text=True,
            check=False,
        )
        status_line = (res.stdout + res.stderr).strip()
        print(f"[Kaggle] {status_line}", flush=True)
        lower = status_line.lower()
        if "complete" in lower:
            break
        if "error" in lower or "cancel" in lower:
            print("Kernel failed — check Kaggle logs for details.", file=sys.stderr)
            return 3
        time.sleep(args.poll_seconds)

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    subprocess.check_call(["kaggle", "kernels", "output", meta["id"], "-p", str(OUT_DIR)])
    print(f"Downloaded QinAi-1.7B GGUF files to {OUT_DIR}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
