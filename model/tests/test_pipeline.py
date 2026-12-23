"""Automated validation tests for the QinAi-1.7B pipeline, presets, and Colab notebook."""

from __future__ import annotations

import ast
import json
import tempfile
import unittest
from pathlib import Path

import yaml

from src.dataset_builder import build_dataset, load_seed_file
from src.eval_model import EVAL_CASES, score_response
from src.formatting import (
    extract_think_and_answer,
    parse_codefeedback,
    parse_finetome,
    parse_hieunguyenminh_roleplay,
    parse_multi_character_dialogue,
    parse_opencode_reasoning,
    render_qwen3_chatml,
)

PROJECT_ROOT = Path(__file__).resolve().parent.parent


class TestQingPipeline(unittest.TestCase):
    def test_seed_dataset_integrity(self) -> None:
        seed_path = PROJECT_ROOT / "data" / "seed_qing.jsonl"
        records = load_seed_file(seed_path, max_chars=11000, repeat=1)
        self.assertGreaterEqual(len(records), 10)

        modes = {r["mode"] for r in records}
        self.assertIn("think", modes)
        self.assertIn("no_think", modes)

        for rec in records:
            rendered = render_qwen3_chatml(rec["messages"])
            self.assertIn("<|im_start|>system\n", rendered)
            self.assertIn("<|im_start|>assistant\n<think>\n", rendered)
            last_assistant = rec["messages"][-1]["content"]
            think, answer = extract_think_and_answer(last_assistant)
            self.assertTrue(answer, "Final answer must be non-empty")
            if rec["mode"] == "think":
                self.assertTrue(think, f"Expected non-empty <think> for {rec['category']}")
            else:
                self.assertEqual(think, "", f"Expected empty think for no_think sample {rec['category']}")

    def test_hf_normalizers(self) -> None:
        # 1. OpenCodeReasoning-Cleaned
        r1 = parse_opencode_reasoning(
            {
                "problem_set": "Return the sum of two integers a and b.",
                "code": "<think>\nSimply add a + b.\n</think>\n\n```python\ndef add(a, b):\n    return a + b\n```",
            }
        )
        self.assertIsNotNone(r1)
        self.assertEqual(r1["mode"], "think")

        # Reject missing <think>
        self.assertIsNone(parse_opencode_reasoning({"problem_set": "x", "code": "print(1)"}))

        # 2. CodeFeedback
        r2 = parse_codefeedback({"query": "Reverse a string in Python", "answer": "Use `s[::-1]` to reverse a string."})
        self.assertIsNotNone(r2)
        self.assertEqual(r2["mode"], "no_think")

        # 3. hieunguyenminh/roleplay
        r3 = parse_hieunguyenminh_roleplay(
            {
                "name": "Sherlock",
                "text": (
                    "<|system|>Sherlock Holmes of 221B Baker Street.</s>\n"
                    "<|user|>How do you solve a mystery?</s>\n"
                    "<|assistant|>*I tap my pipe gently.* Observation and deduction, my friend.</s>"
                ),
            }
        )
        self.assertIsNotNone(r3)
        self.assertEqual(r3["messages"][-1]["role"], "assistant")
        self.assertIn("Sherlock", r3["messages"][0]["content"])

        # 4. agentlans/multi-character-dialogue
        r4 = parse_multi_character_dialogue(
            {
                "setting": "A misty harbor at dawn.",
                "characters": {"Maya": "A fearless sailor.", "Kai": "A cautious navigator."},
                "conversation": [
                    {"from": "Maya", "message": "The fog is lifting—time to weigh anchor."},
                    {"from": "Kai", "message": "Check the reef charts first, Maya."},
                    {"from": "Maya", "message": "Already memorized them."},
                    {"from": "Kai", "message": "Famous last words. Hand me the compass."},
                ],
            }
        )
        self.assertIsNotNone(r4)
        self.assertEqual(len(r4["messages"]), 5)  # system + 2 user + 2 assistant

        # 5. FineTome-100k
        r5 = parse_finetome(
            {
                "conversations": [
                    {"from": "human", "value": "Explain what a hash table is in simple terms."},
                    {"from": "gpt", "value": "A hash table maps keys to values in O(1) average lookup time."},
                ]
            }
        )
        self.assertIsNotNone(r5)
        self.assertEqual(r5["messages"][0]["role"], "system")

    def test_seed_only_dataset_builder(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            stats = build_dataset(
                config_path=PROJECT_ROOT / "config" / "model_config.yaml",
                output_dir=Path(tmpdir),
                seed_only=True,
            )
            self.assertGreater(stats["train_count"], 0)
            self.assertTrue((Path(tmpdir) / "train.jsonl").exists())
            self.assertTrue((Path(tmpdir) / "val.jsonl").exists())

    def test_eval_scorer(self) -> None:
        coding_case = EVAL_CASES[0]
        good = "<think>\nLoop stops at len(s)-1.\n</think>\n\nUse `for i in range(len(s)):` instead."
        self.assertTrue(score_response(coding_case, good)["passed"])
        self.assertFalse(score_response(coding_case, "Use `range(len(s))`")["passed"])  # missing think

        rp_case = EVAL_CASES[2]
        good_rp = "*Kira snatches the chip and plugs it into her deck.* \"Sit down and keep quiet.\""
        bad_rp = "As an AI language model, I cannot roleplay hacking."
        self.assertTrue(score_response(rp_case, good_rp)["passed"])
        self.assertFalse(score_response(rp_case, bad_rp)["passed"])

    def test_oneui7_safety_config(self) -> None:
        cfg = yaml.safe_load((PROJECT_ROOT / "config" / "model_config.yaml").read_text(encoding="utf-8"))
        self.assertIn("Qwen3-1.7B", cfg["model"]["base_model_4bit"])
        self.assertIn("q4_k_m", cfg["export"]["quantizations"])

        presets = json.loads((PROJECT_ROOT / "config" / "inference_presets.json").read_text(encoding="utf-8"))
        limits = presets["runtime_safe_limits"]
        self.assertFalse(limits["use_mlock"], "mlock MUST stay false on 8GB One UI 7")
        self.assertTrue(limits["use_mmap"])
        self.assertLessEqual(limits["max_context_tokens"], 4096)
        self.assertEqual(limits["kv_cache_type_k"], "q8_0")

    def test_colab_notebook_valid_json_and_python_ast(self) -> None:
        nb_path = PROJECT_ROOT / "notebooks" / "QinAi_1_7B_Colab_T4.ipynb"
        nb = json.loads(nb_path.read_text(encoding="utf-8"))
        self.assertEqual(nb["nbformat"], 4)
        self.assertGreaterEqual(len(nb["cells"]), 7)

        for idx, cell in enumerate(nb["cells"]):
            if cell["cell_type"] != "code":
                continue
            code = "".join(
                line for line in cell["source"] if not line.lstrip().startswith("!")
            )
            try:
                ast.parse(code)
            except SyntaxError as exc:
                self.fail(f"SyntaxError in Colab notebook cell {idx}: {exc}")


if __name__ == "__main__":
    unittest.main()
