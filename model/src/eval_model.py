#!/usr/bin/env python3
"""Dual-mode smoke evaluator for QinAi-1.7B (Coding /think + Roleplay /no_think + Cover Screen)."""

from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import Any, Dict, List

from src.formatting import extract_think_and_answer

EVAL_CASES: List[Dict[str, Any]] = [
    {
        "id": "coding_bugfix_think",
        "preset": "debugging_think",
        "expect_think": True,
        "prompt": (
            "Find and fix the bug in this Python function:\n\n"
            "```python\n"
            "def first_unique_char(s: str) -> int:\n"
            "    counts = {}\n"
            "    for ch in s:\n"
            "        counts[ch] = counts.get(ch, 0) + 1\n"
            "    for i in range(len(s) - 1):\n"
            "        if counts[s[i]] == 1:\n"
            "            return i\n"
            "    return -1\n"
            "```"
        ),
        "must_contain_any": ["range(len(s))", "enumerate(s)"],
    },
    {
        "id": "coding_algo_think",
        "preset": "coding_think",
        "expect_think": True,
        "prompt": "Write a Kotlin function `isBalanced(s: String): Boolean` that checks matching `()`, `[]`, `{}` brackets in O(n) time.",
        "must_contain_any": ["ArrayDeque", "Stack", "MutableList"],
    },
    {
        "id": "roleplay_cyberpunk_fast",
        "preset": "roleplay_immersive",
        "expect_think": False,
        "extra_system": (
            "\n\nCharacter: Kira Voss — a cynical, quick-witted cyberpunk netrunner operating out of a "
            "rain-streaked noodle stall in Sector 4."
        ),
        "prompt": "*I drop a sparking encrypted chip onto your counter and glance over my shoulder.* \"Corp drones are two blocks out. Can you wipe the tracker?\"",
        "forbid_substrings": ["As an AI", "language model", "I cannot roleplay"],
    },
    {
        "id": "roleplay_detective_think",
        "preset": "roleplay_deep_plot",
        "expect_think": True,
        "extra_system": (
            "\n\nCharacter: Detective Aris Thorne — sharp, tired homicide inspector questioning a suspect "
            "who accidentally mentioned a secret basement vault."
        ),
        "prompt": "*I pour myself a glass of scotch calmly.* \"Honestly, Inspector, whoever broke into that basement vault must have been a professional.\"",
        "forbid_substrings": ["As an AI", "language model"],
    },
    {
        "id": "cover_screen_quick",
        "preset": "cover_screen_quick",
        "expect_think": False,
        "prompt": "One-line bash command to check available RAM in MB on Android/Linux?",
        "must_contain_any": ["free", "/proc/meminfo"],
    },
]


def score_response(case: Dict[str, Any], raw_output: str) -> Dict[str, Any]:
    """Check thinking compliance, required code hints, and roleplay immersion."""
    think, answer = extract_think_and_answer(raw_output)
    has_think = bool(think)
    think_ok = has_think if case["expect_think"] else (not has_think)

    must_any = case.get("must_contain_any", [])
    content_ok = True if not must_any else any(tok in answer for tok in must_any)

    forbidden = case.get("forbid_substrings", [])
    immersion_ok = all(bad.lower() not in answer.lower() for bad in forbidden)

    passed = think_ok and content_ok and immersion_ok and len(answer) > 10
    return {
        "id": case["id"],
        "passed": passed,
        "think_ok": think_ok,
        "content_ok": content_ok,
        "immersion_ok": immersion_ok,
        "think_chars": len(think),
        "answer_chars": len(answer),
        "think_preview": think[:240],
        "answer_preview": answer[:400],
    }


def run_eval(model_path: str, presets_path: Path, output_report: Path) -> Dict[str, Any]:
    from unsloth import FastLanguageModel

    presets = json.loads(presets_path.read_text(encoding="utf-8"))["presets"]
    model, tokenizer = FastLanguageModel.from_pretrained(
        model_name=model_path,
        max_seq_length=4096,
        dtype=None,
        load_in_4bit=True,
    )
    FastLanguageModel.for_inference(model)

    results = []
    for case in EVAL_CASES:
        preset = presets[case["preset"]]
        sys_prompt = preset["system_prompt"] + case.get("extra_system", "")
        messages = [
            {"role": "system", "content": sys_prompt},
            {"role": "user", "content": case["prompt"]},
        ]
        prompt_text = tokenizer.apply_chat_template(
            messages,
            tokenize=False,
            add_generation_prompt=True,
            enable_thinking=preset["thinking_enabled"],
        )
        inputs = tokenizer([prompt_text], return_tensors="pt").to(model.device)
        samp = preset["sampling"]
        output_ids = model.generate(
            **inputs,
            max_new_tokens=min(int(samp["max_tokens"]), 768),
            temperature=float(samp["temperature"]),
            top_p=float(samp["top_p"]),
            top_k=int(samp["top_k"]),
            do_sample=True,
        )
        gen_tokens = output_ids[0][inputs["input_ids"].shape[-1] :]
        decoded = tokenizer.decode(gen_tokens, skip_special_tokens=True)
        # Re-prepend <think> if template prefilled empty think block in non-thinking mode
        scored = score_response(case, decoded)
        results.append(scored)
        status = "PASS" if scored["passed"] else "FAIL"
        print(f"[{status}] {case['id']} | think={scored['think_chars']}c | answer={scored['answer_chars']}c")

    summary = {
        "model_path": model_path,
        "passed": sum(1 for r in results if r["passed"]),
        "total": len(results),
        "cases": results,
    }
    output_report.parent.mkdir(parents=True, exist_ok=True)
    output_report.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(f"\nEval complete: {summary['passed']}/{summary['total']} passed -> {output_report}")
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="Run QinAi-1.7B dual-mode evaluation")
    parser.add_argument("--model-path", type=str, default="outputs/qinai-1.7b-lora/final_adapter")
    parser.add_argument("--presets", type=Path, default=Path("config/inference_presets.json"))
    parser.add_argument("--report", type=Path, default=Path("outputs/eval_report.json"))
    args = parser.parse_args()

    run_eval(args.model_path, args.presets, args.report)


if __name__ == "__main__":
    main()
