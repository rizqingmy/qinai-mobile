# Phase 2 Blueprint — Qing Native Android App (Galaxy Z Flip 5)

This specification captures the exact contract between the **QinAi-1.7B** GGUF model (Phase 1) and the native Kotlin + Jetpack Compose + `llama.cpp` Android app (Phase 2).

## Target Hardware & Software
- **Device:** Samsung Galaxy Z Flip 5 (SM-F731B/U/N)
- **SoC:** Snapdragon 8 Gen 2 for Galaxy (ARMv9, `dotprod`, `i8mm`, Adreno 740 Vulkan)
- **RAM / OS:** 8 GB RAM running **One UI 7 (Android 15)**, **Rooted**
- **Displays:**
  - Main inner display: 6.7" 1080×2640 (plus **Flex Mode** half-folded tabletop posture via Jetpack WindowManager `FoldingFeature`)
  - Modded Cover Screen (**OnigiriDex**): 3.4" 720×748 compact viewport

## Core Features
1. **Dual Mode Switcher**
   - **Coding / Debugging Mode (`/think`):** Syntax-highlighted fenced code blocks, 1-tap Copy Code button, monospace horizontal scroll, temperature `0.6`, `top_p 0.95`.
   - **Roleplay Mode (`/no_think` or optional Deep Plot `/think`):** Custom Character Cards (name, persona, scenario, greeting, avatar), italicized `*action*` styling, temperature `0.85`, `repeat_penalty 1.10`.
2. **Collapsible Thinking Box (Neon-style)**
   - Stateful token-stream parser (`<think>...</think>`) with zero raw-tag flicker.
   - Live animated "Thinking..." accordion while reasoning streams; auto-collapses when final answer begins; user toggle to enable/disable thinking per chat or per turn.
3. **Model Manager**
   - Direct Hugging Face GGUF downloader (resumable download + SHA256/size verification) for `QinAi-1.7B-Q4_K_M.gguf` and `Q5_K_M.gguf`.
   - Local Storage Access Framework (SAF) file picker to import any `.gguf` from `/sdcard/Download`.
4. **One UI 7 8GB RAM Guard & Root Performance Panel**
   - Real-time `/proc/meminfo` HUD (Available RAM + ZRAM used) with warning banner if `MemAvailable < 1500 MB`.
   - Hard One UI 7 safety defaults: `use_mmap = true`, `use_mlock = false`, KV cache `Q8_0`, Flash Attention `ON`, `ctx = 4096` (inner) / `2048` (cover screen), `threads = 4`.
   - Optional Root (`su`) toggles:
     - Pin inference worker threads to SD 8 Gen 2 performance cores (`0xf8`, cores 3–7).
     - Pre-load clean cache flush (`echo 3 > /proc/sys/vm/drop_caches`) before loading a model.
     - Safe `oom_score_adj = 100` (protects inference over idle background apps without ever starving One UI 7 SystemUI).
5. **Foldable & OnigiriDex Cover Screen UX**
   - **Cover Screen Mode (`widthDp < 380 && heightDp < 420`):** Automatically switches to ultra-compact single-column chat with quick-mode pill (`Code` / `RP` / `Think`), large thumb-friendly send/stop button, and hides secondary toolbars so it feels native on the 3.4" Flex Window.
   - **Flex Mode (`FoldingFeature.State.HALF_OPENED`):** Upper half displays streaming chat/code output; lower half holds input composer, quick character/prompt chips, and RAM/tok-s telemetry.
