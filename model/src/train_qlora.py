#!/usr/bin/env python3
"""Train QinAi-1.7B using Unsloth QLoRA on a CUDA GPU (e.g., Colab Free T4).

Key design choices for a 1.7B dual-mode (Coding + Roleplay) model:
- Base: unsloth/Qwen3-1.7B-unsloth-bnb-4bit (fits easily in 16GB T4 VRAM with 4096 context)
- LoRA r=32 across all attention + MLP projections (q,k,v,o,gate,up,down)
- Response-only loss masking via train_on_responses_only so capacity isn't wasted on system/user prompts
- Cosine LR schedule (1.5e-4) to learn coding reasoning + expressive roleplay without forgetting base skills
"""

from __future__ import annotations

import argparse
from pathlib import Path
from typing import Any, Dict

import yaml


def train(config_path: Path, data_dir: Path, max_steps_override: int | None = None) -> Path:
    import torch
    from datasets import load_dataset
    from trl import SFTConfig, SFTTrainer
    from unsloth import FastLanguageModel, is_bfloat16_supported
    from unsloth.chat_templates import train_on_responses_only

    cfg: Dict[str, Any] = yaml.safe_load(config_path.read_text(encoding="utf-8"))
    m_cfg = cfg["model"]
    l_cfg = cfg["lora"]
    t_cfg = cfg["training"]

    train_file = data_dir / "train.jsonl"
    val_file = data_dir / "val.jsonl"
    if not train_file.exists():
        raise FileNotFoundError(
            f"Training dataset not found at {train_file}. Run `python -m src.dataset_builder` first."
        )

    print(f"Loading base model: {m_cfg['base_model_4bit']} (max_seq_length={m_cfg['max_seq_length']})")
    model, tokenizer = FastLanguageModel.from_pretrained(
        model_name=m_cfg["base_model_4bit"],
        max_seq_length=int(m_cfg["max_seq_length"]),
        dtype=m_cfg.get("dtype"),
        load_in_4bit=bool(m_cfg.get("load_in_4bit", True)),
    )

    model = FastLanguageModel.get_peft_model(
        model,
        r=int(l_cfg["r"]),
        target_modules=list(l_cfg["target_modules"]),
        lora_alpha=int(l_cfg["lora_alpha"]),
        lora_dropout=float(l_cfg.get("lora_dropout", 0.0)),
        bias="none",
        use_gradient_checkpointing=l_cfg.get("use_gradient_checkpointing", "unsloth"),
        random_state=int(cfg["dataset"].get("seed", 42)),
        use_rslora=bool(l_cfg.get("use_rslora", False)),
        loftq_config=None,
    )

    data_files = {"train": str(train_file)}
    if val_file.exists() and val_file.stat().st_size > 0:
        data_files["validation"] = str(val_file)
    raw_ds = load_dataset("json", data_files=data_files)

    def format_batch(batch: Dict[str, Any]) -> Dict[str, Any]:
        texts = [
            tokenizer.apply_chat_template(
                msgs,
                tokenize=False,
                add_generation_prompt=False,
            )
            for msgs in batch["messages"]
        ]
        return {"text": texts}

    train_ds = raw_ds["train"].map(format_batch, batched=True, remove_columns=raw_ds["train"].column_names)
    val_ds = (
        raw_ds["validation"].map(format_batch, batched=True, remove_columns=raw_ds["validation"].column_names)
        if "validation" in raw_ds
        else None
    )

    max_steps = int(max_steps_override if max_steps_override is not None else t_cfg.get("max_steps", -1))
    use_bf16 = is_bfloat16_supported()
    output_dir = Path(t_cfg["output_dir"])
    output_dir.mkdir(parents=True, exist_ok=True)

    sft_args = SFTConfig(
        output_dir=str(output_dir),
        dataset_text_field="text",
        max_length=int(m_cfg["max_seq_length"]),
        per_device_train_batch_size=int(t_cfg["per_device_train_batch_size"]),
        gradient_accumulation_steps=int(t_cfg["gradient_accumulation_steps"]),
        num_train_epochs=float(t_cfg["num_train_epochs"]),
        max_steps=max_steps,
        learning_rate=float(t_cfg["learning_rate"]),
        warmup_ratio=float(t_cfg.get("warmup_ratio", 0.05)),
        lr_scheduler_type=str(t_cfg.get("lr_scheduler_type", "cosine")),
        weight_decay=float(t_cfg.get("weight_decay", 0.01)),
        optim=str(t_cfg.get("optim", "adamw_8bit")),
        fp16=not use_bf16,
        bf16=use_bf16,
        logging_steps=int(t_cfg.get("logging_steps", 10)),
        save_steps=int(t_cfg.get("save_steps", 100)),
        eval_strategy="steps" if val_ds is not None else "no",
        eval_steps=int(t_cfg.get("eval_steps", 100)),
        save_total_limit=2,
        packing=bool(t_cfg.get("packing", False)),
        seed=int(cfg["dataset"].get("seed", 42)),
        report_to="none",
    )

    trainer = SFTTrainer(
        model=model,
        processing_class=tokenizer,
        train_dataset=train_ds,
        eval_dataset=val_ds,
        args=sft_args,
    )

    if bool(t_cfg.get("train_on_responses_only", True)):
        trainer = train_on_responses_only(
            trainer,
            instruction_part="<|im_start|>user\n",
            response_part="<|im_start|>assistant\n",
        )

    gpu_name = torch.cuda.get_device_name(0) if torch.cuda.is_available() else "CPU"
    print(f"Starting QLoRA fine-tuning on {gpu_name} | train={len(train_ds)} | val={len(val_ds) if val_ds else 0}")
    stats = trainer.train()
    print(f"Training finished! Runtime: {stats.metrics.get('train_runtime', 0):.1f}s")

    lora_final_dir = output_dir / "final_adapter"
    model.save_pretrained(str(lora_final_dir))
    tokenizer.save_pretrained(str(lora_final_dir))
    print(f"Saved LoRA adapter to: {lora_final_dir}")
    return lora_final_dir


def main() -> None:
    parser = argparse.ArgumentParser(description="Fine-tune QinAi-1.7B with Unsloth QLoRA")
    parser.add_argument("--config", type=Path, default=Path("config/model_config.yaml"))
    parser.add_argument("--data-dir", type=Path, default=Path("data/processed"))
    parser.add_argument("--max-steps", type=int, default=None, help="Override max training steps (e.g. 250 for fast T4 run)")
    args = parser.parse_args()

    train(config_path=args.config, data_dir=args.data_dir, max_steps_override=args.max_steps)


if __name__ == "__main__":
    main()
