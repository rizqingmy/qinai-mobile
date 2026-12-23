"""Formatting, normalization, and validation utilities for QinAi-1.7B (Qwen3).

Matches Qwen/Qwen3-1.7B's official chat template semantics:
- Thinking mode (/think): assistant response contains `<think>...</think>` followed by final answer.
- Non-thinking mode (/no_think): assistant response has clean direct text; Qwen3's chat template
  renders `<think>\n\n</think>\n\n` on the final turn automatically when `enable_thinking=False`
  or when no reasoning block is present.
"""

from __future__ import annotations

import ast
import hashlib
import re
from typing import Any, Dict, List, Optional

CODE_THINK_SYSTEM = (
    "You are QinAi, a sharp local software engineer and problem-solver. "
    "Reason carefully inside <think>...</think> before answering: verify edge cases, "
    "trace bugs step by step, and then provide clean, runnable, well-structured code "
    "with concise explanations. /think"
)

CODE_FAST_SYSTEM = (
    "You are QinAi, a concise software engineer. Provide accurate, clean, "
    "runnable code and direct explanations without unnecessary fluff. /no_think"
)

ROLEPLAY_SYSTEM_PREFIX = (
    "You are an immersive roleplay partner. Stay strictly in character, match the tone "
    "and setting of the scene, weave natural dialogue with vivid *actions and sensory details*, "
    "and never break the fourth wall or speak like an AI assistant."
)

GENERAL_SYSTEM = (
    "You are QinAi, a helpful, sharp local AI assistant running privately on-device. /no_think"
)

_THINK_RE = re.compile(r"<think>(.*?)</think>(.*)", re.DOTALL)
_ROLEPLAY_TAG_RE = re.compile(r"<\|(system|user|assistant)\|>(.*?)(?=</s>|<\|(?:system|user|assistant)\|>|$)", re.DOTALL)


def extract_think_and_answer(text: str) -> tuple[str, str]:
    """Split a response into (thinking_text, final_answer)."""
    if not text:
        return "", ""
    m = _THINK_RE.search(text.strip())
    if not m:
        return "", text.strip()
    return m.group(1).strip(), m.group(2).strip()


def normalize_think_block(text: str) -> Optional[str]:
    """Ensure a reasoning response has a well-formed <think>...</think> + non-empty answer."""
    think, answer = extract_think_and_answer(text)
    if not think or not answer:
        return None
    return f"<think>\n{think}\n</think>\n\n{answer}"


def strip_think_tags(text: str) -> str:
    """Remove any stray <think>...</think> blocks for pure non-thinking replies."""
    if not text:
        return ""
    cleaned = re.sub(r"<think>.*?</think>", "", text, flags=re.DOTALL)
    cleaned = cleaned.replace("<think>", "").replace("</think>", "")
    return cleaned.strip()


def validate_messages(messages: List[Dict[str, str]], max_chars: int = 11000) -> bool:
    """Validate OpenAI-style conversation messages for Qwen3 SFT."""
    if not isinstance(messages, list) or len(messages) < 2:
        return False

    total_chars = 0
    has_user = False
    has_assistant = False
    last_role = None

    for idx, msg in enumerate(messages):
        if not isinstance(msg, dict):
            return False
        role = msg.get("role")
        content = msg.get("content")
        if role not in ("system", "user", "assistant"):
            return False
        if not isinstance(content, str) or not content.strip():
            return False
        if role == "system" and idx != 0:
            return False
        if role == last_role and role in ("user", "assistant"):
            return False
        if role == "user":
            has_user = True
        elif role == "assistant":
            has_assistant = True
        total_chars += len(content)
        last_role = role

    if not (has_user and has_assistant):
        return False
    if messages[-1]["role"] != "assistant":
        return False
    if total_chars > max_chars or total_chars < 40:
        return False
    return True


def conversation_fingerprint(messages: List[Dict[str, str]]) -> str:
    """Deterministic SHA-1 fingerprint for deduplicating samples."""
    key = "\n".join(f"{m['role']}:{m['content'].strip()[:300]}" for m in messages)
    return hashlib.sha1(key.encode("utf-8")).hexdigest()


def parse_opencode_reasoning(row: Dict[str, Any], max_chars: int = 11000) -> Optional[Dict[str, Any]]:
    """Normalize a row from prithivMLmods/OpenCodeReasoning-Cleaned."""
    problem = (row.get("problem_set") or row.get("input") or "").strip()
    raw_code = (row.get("code") or row.get("output") or "").strip()
    if not problem or not raw_code:
        return None

    formatted_answer = normalize_think_block(raw_code)
    if not formatted_answer:
        return None

    messages = [
        {"role": "system", "content": CODE_THINK_SYSTEM},
        {"role": "user", "content": problem},
        {"role": "assistant", "content": formatted_answer},
    ]
    if not validate_messages(messages, max_chars=max_chars):
        return None
    return {"category": "code_reasoning", "mode": "think", "messages": messages}


def parse_codefeedback(row: Dict[str, Any], max_chars: int = 11000) -> Optional[Dict[str, Any]]:
    """Normalize a row from m-a-p/CodeFeedback-Filtered-Instruction."""
    query = (row.get("query") or "").strip()
    answer = strip_think_tags(row.get("answer") or "")
    if not query or not answer:
        return None

    messages = [
        {"role": "system", "content": CODE_FAST_SYSTEM},
        {"role": "user", "content": query},
        {"role": "assistant", "content": answer},
    ]
    if not validate_messages(messages, max_chars=max_chars):
        return None
    return {"category": "code_practical", "mode": "no_think", "messages": messages}


def parse_hieunguyenminh_roleplay(row: Dict[str, Any], max_chars: int = 11000) -> Optional[Dict[str, Any]]:
    """Normalize a row from hieunguyenminh/roleplay (<|system|>...</s><|user|>...<|assistant|>...)."""
    text = (row.get("text") or "").strip()
    name = (row.get("name") or "").strip()
    if not text:
        return None

    matches = _ROLEPLAY_TAG_RE.findall(text)
    if not matches:
        return None

    messages: List[Dict[str, str]] = []
    for role, body in matches:
        clean_body = body.replace("</s>", "").strip()
        if not clean_body:
            continue
        if role == "system" and not messages:
            char_header = f"Character: {name}\n" if name else ""
            sys_prompt = f"{ROLEPLAY_SYSTEM_PREFIX}\n\n{char_header}{clean_body}\n/no_think"
            messages.append({"role": "system", "content": sys_prompt})
        elif role in ("user", "assistant"):
            # Merge consecutive turns if malformed, otherwise append
            if messages and messages[-1]["role"] == role:
                messages[-1]["content"] += "\n\n" + strip_think_tags(clean_body)
            else:
                messages.append({"role": role, "content": strip_think_tags(clean_body)})

    # Ensure conversation ends on assistant
    while messages and messages[-1]["role"] != "assistant":
        messages.pop()

    if not messages or messages[0]["role"] != "system":
        char_header = f"Character: {name}\n" if name else ""
        messages.insert(0, {"role": "system", "content": f"{ROLEPLAY_SYSTEM_PREFIX}\n\n{char_header}/no_think"})

    if not validate_messages(messages, max_chars=max_chars):
        return None
    return {"category": "roleplay_character", "mode": "no_think", "messages": messages}


def _maybe_literal_eval(val: Any) -> Any:
    if isinstance(val, (dict, list)):
        return val
    if isinstance(val, str):
        try:
            return ast.literal_eval(val)
        except (ValueError, SyntaxError):
            return None
    return None


def parse_multi_character_dialogue(row: Dict[str, Any], max_chars: int = 11000) -> Optional[Dict[str, Any]]:
    """Convert agentlans/multi-character-dialogue into a clean 1-on-1 roleplay conversation."""
    setting = (row.get("setting") or "").strip()
    characters = _maybe_literal_eval(row.get("characters"))
    convo = _maybe_literal_eval(row.get("conversation"))
    if not setting or not isinstance(characters, dict) or not isinstance(convo, list) or len(convo) < 4:
        return None

    # Pick the second speaker as the assistant persona and treat other speakers as user turns
    speakers = [turn.get("from", "").strip() for turn in convo if isinstance(turn, dict) and turn.get("from")]
    unique_speakers = list(dict.fromkeys(speakers))
    if len(unique_speakers) < 2:
        return None

    assistant_name = unique_speakers[1]
    assistant_bio = str(characters.get(assistant_name, "")).strip()
    other_bios = "\n".join(
        f"- {k}: {v}" for k, v in characters.items() if k != assistant_name
    )

    sys_prompt = (
        f"{ROLEPLAY_SYSTEM_PREFIX}\n\n"
        f"Setting: {setting}\n"
        f"Your Character ({assistant_name}): {assistant_bio}\n"
        f"Other Characters:\n{other_bios}\n"
        f"Respond strictly as {assistant_name}. /no_think"
    )

    messages: List[Dict[str, str]] = [{"role": "system", "content": sys_prompt}]
    for turn in convo:
        if not isinstance(turn, dict):
            continue
        speaker = str(turn.get("from") or "").strip()
        msg = strip_think_tags(str(turn.get("message") or ""))
        if not speaker or not msg:
            continue
        if speaker == assistant_name:
            role = "assistant"
            content = msg
        else:
            role = "user"
            content = f"{speaker}: {msg}"

        if len(messages) == 1 and role == "assistant":
            # Skip leading assistant turn so user opens the scene
            continue
        if messages[-1]["role"] == role:
            messages[-1]["content"] += "\n" + content
        else:
            messages.append({"role": role, "content": content})

    while messages and messages[-1]["role"] != "assistant":
        messages.pop()

    if not validate_messages(messages, max_chars=max_chars):
        return None
    return {"category": "roleplay_scene", "mode": "no_think", "messages": messages}


def parse_finetome(row: Dict[str, Any], max_chars: int = 11000) -> Optional[Dict[str, Any]]:
    """Normalize a ShareGPT-format row from mlabonne/FineTome-100k."""
    convs = row.get("conversations")
    if not isinstance(convs, list) or len(convs) < 2:
        return None

    role_map = {"system": "system", "human": "user", "user": "user", "gpt": "assistant", "assistant": "assistant"}
    messages: List[Dict[str, str]] = []
    for turn in convs:
        if not isinstance(turn, dict):
            continue
        raw_role = str(turn.get("from") or turn.get("role") or "").lower()
        role = role_map.get(raw_role)
        value = strip_think_tags(str(turn.get("value") or turn.get("content") or ""))
        if not role or not value:
            continue
        if role == "system" and messages:
            continue
        if messages and messages[-1]["role"] == role:
            messages[-1]["content"] += "\n\n" + value
        else:
            messages.append({"role": role, "content": value})

    if not messages or messages[0]["role"] != "system":
        messages.insert(0, {"role": "system", "content": GENERAL_SYSTEM})
    elif "/no_think" not in messages[0]["content"] and "/think" not in messages[0]["content"]:
        messages[0]["content"] = messages[0]["content"].rstrip() + " /no_think"

    while messages and messages[-1]["role"] != "assistant":
        messages.pop()

    if not validate_messages(messages, max_chars=max_chars):
        return None
    return {"category": "general_instruct", "mode": "no_think", "messages": messages}


def render_qwen3_chatml(messages: List[Dict[str, str]]) -> str:
    """Pure-Python faithful renderer for Qwen3's ChatML format (useful for preview/tests without transformers)."""
    # Find last non-tool user turn index (matching official Qwen3 template)
    last_query_idx = len(messages) - 1
    for idx in range(len(messages) - 1, -1, -1):
        if messages[idx]["role"] == "user":
            last_query_idx = idx
            break

    parts: List[str] = []
    for idx, msg in enumerate(messages):
        role = msg["role"]
        content = msg["content"]
        if role == "system" and idx == 0:
            parts.append(f"<|im_start|>system\n{content}<|im_end|>\n")
        elif role == "user":
            parts.append(f"<|im_start|>user\n{content}<|im_end|>\n")
        elif role == "assistant":
            think, answer = extract_think_and_answer(content)
            if idx > last_query_idx:
                if idx == len(messages) - 1 or think:
                    parts.append(
                        f"<|im_start|>assistant\n<think>\n{think}\n</think>\n\n{answer}<|im_end|>\n"
                    )
                else:
                    parts.append(f"<|im_start|>assistant\n{answer}<|im_end|>\n")
            else:
                parts.append(f"<|im_start|>assistant\n{answer}<|im_end|>\n")
    return "".join(parts)
