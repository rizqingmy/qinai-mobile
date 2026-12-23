# QinAi-1.7B — Custom Local LLM for Galaxy Z Flip 5

A custom **Coding + Reasoning + Roleplay** local LLM pipeline built on **`Qwen/Qwen3-1.7B`**, engineered specifically to run smoothly on a **Samsung Galaxy Z Flip 5 (Snapdragon 8 Gen 2, 8 GB RAM, One UI 7, Rooted)** without crashing One UI 7.

## Why 1.7B Instead of 4B?
On **One UI 7 (Android 15)** with **8 GB RAM**, Samsung's OS services + SystemUI + cover-screen mods (`OnigiriDex`) typically consume ~4.5–5.5 GB even when all user apps are closed. A 4B model (~2.5 GB weights + ~0.8–1.2 GB KV cache + buffers) pushes total memory past 8 GB and triggers Android's Low Memory Killer (`lmkd`) or crashes One UI.

**`QinAi-1.7B`** solves this:
| Quantization | GGUF Disk Size | Est. Total RAM (`-c 4096`, `Q8_0` KV cache) | Z Flip 5 One UI 7 Status |
| :--- | :---: | :---: | :--- |
| **`Q4_K_M`** *(Recommended)* | **~1.11 GB** | **~1.48 GB** | Ultra-safe, zero crashes, ~25–40 tok/s |
| **`Q5_K_M`** *(Higher Quality)* | **~1.28 GB** | **~1.66 GB** | Safe with normal headroom, sharper code/prose |

## Dual-Mode Intelligence (Hybrid `/think` & `/no_think`)
- **Coding & Bug Fixing (`/think`):** Uses Qwen3's native `<think>...</think>` reasoning traces (fine-tuned on DeepSeek-R1 coding traces from `prithivMLmods/OpenCodeReasoning-Cleaned`, `m-a-p/CodeFeedback-Filtered-Instruction`, and curated debugging examples) to analyze edge cases before outputting code.
- **Immersive Roleplay (`/no_think`):** Fine-tuned on character cards and multi-turn scenes (`hieunguyenminh/roleplay`, `agentlans/multi-character-dialogue`, and handcrafted cyberpunk/fantasy/mystery RP scenes) for fast, vivid, in-character replies with zero fourth-wall breaks.
- **Deep-Plot Roleplay (`/think`):** Optional brief hidden planning inside `<think>` for character subtext and continuity.

---

## Step 1: Train Your Model (Free Google Colab T4 GPU — ~25 Minutes)

1. Upload [`notebooks/QinAi_1_7B_Colab_T4.ipynb`](notebooks/QinAi_1_7B_Colab_T4.ipynb) to [Google Colab](https://colab.research.google.com/).
2. Go to **Runtime → Change runtime type → T4 GPU**.
3. Click **Runtime → Run all** (Cell 2 lets you tweak `TOTAL_SAMPLES`, `MAX_STEPS`, Google Drive save path, or optional Hugging Face upload).
4. When finished, your two phone-ready files appear in Google Drive (`/MyDrive/QinAi-1.7B/`):
   - `QinAi-1.7B-Q4_K_M.gguf` (~1.11 GB)
   - `QinAi-1.7B-Q5_K_M.gguf` (~1.28 GB)

### Optional: Run on Any Local/Cloud Linux GPU via CLI
```bash
pip install -r requirements.txt
# Plus Unsloth + PyTorch CUDA on your GPU machine
python -m src.dataset_builder --config config/model_config.yaml --output-dir data/processed
python -m src.train_qlora --config config/model_config.yaml --data-dir data/processed --max-steps 250
python -m src.eval_model --model-path outputs/qinai-1.7b-lora/final_adapter
python -m src.export_gguf --config config/model_config.yaml --adapter-dir outputs/qinai-1.7b-lora/final_adapter
```

---

## Step 2: Run Immediately on Your Rooted Galaxy Z Flip 5 (Before Phase 2 App)

### Option A — Termux + `llama.cpp` + Root Performance Tuner (Fastest & Best RAM Control)
In **Termux** on your Z Flip 5:
```bash
pkg update && pkg install -y git cmake clang
git clone https://github.com/ggml-org/llama.cpp
cmake -B llama.cpp/build -S llama.cpp -DGGML_NATIVE=ON -DLLAMA_CURL=OFF
cmake --build llama.cpp/build --config Release -j4 --target llama-server llama-cli
cp llama.cpp/build/bin/llama-server llama.cpp/build/bin/llama-cli $PREFIX/bin/
```

Copy `scripts/zflip5_tune.sh` and your `.gguf` to your phone, then run:
```bash
# 1. Check One UI 7 RAM headroom
bash zflip5_tune.sh --status

# 2. (Optional, rooted) Safely flush clean kernel caches before loading
bash zflip5_tune.sh --prep-ram

# 3. Launch tuned for Snapdragon 8 Gen 2 big/prime cores (0xf8) & Q8_0 KV cache
bash zflip5_tune.sh --run /sdcard/Download/QinAi-1.7B-Q4_K_M.gguf coding
# Modes: coding | roleplay | cover
```
Then open `http://127.0.0.1:8080` in your browser (even on your **OnigiriDex** cover screen!).

### Option B — PocketPal AI / ChatterUI
Import `QinAi-1.7B-Q4_K_M.gguf` and set:
- **Context Length:** `4096` (or `2048` on cover screen)
- **KV Cache Quantization:** `Q8_0` (K and V)
- **Flash Attention:** `ON`
- **Threads:** `4`
- **Use `mmap`:** `ON` | **Use `mlock`:** `OFF` (critical on One UI 7!)
- **System Presets:** Copy from [`config/inference_presets.json`](config/inference_presets.json)

---

## Project Layout
```
qing-llm/
├── config/
│   ├── model_config.yaml           # Base model, LoRA r=32, dataset mix, GGUF quants
│   └── inference_presets.json      # Coding (/think), Debugging, Roleplay (/no_think), Cover Screen presets
├── data/
│   └── seed_qing.jsonl         # Curated dual-mode anchor examples
├── src/
│   ├── formatting.py               # Qwen3 ChatML + <think> parser & 5 HF dataset normalizers
│   ├── dataset_builder.py          # Streaming dataset mixer, deduplicator & JSONL exporter
│   ├── train_qlora.py              # Unsloth QLoRA training with response-only loss masking
│   ├── export_gguf.py              # LoRA merge + Q4_K_M / Q5_K_M GGUF export + Modelfile
│   └── eval_model.py               # Automated dual-mode smoke test suite
├── notebooks/
│   └── QinAi_1_7B_Colab_T4.ipynb # 1-click self-contained Google Colab Free T4 notebook
├── scripts/
│   └── zflip5_tune.sh              # Root-aware SD 8 Gen 2 core-pinning & One UI 7 RAM guard
├── docs/
│   └── ANDROID_APP_SPEC.md         # Phase 2 native Android app blueprint (Flex Mode + OnigiriDex)
└── tests/
    └── test_pipeline.py            # Automated validation suite
```
