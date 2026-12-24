<div align="center">

<img src="assets/qinai_banner.png" alt="QinAi Banner" width="100%" />

# ✨ QinAi — Local, Cloud & 3D VTuber AI for Android

[![Release](https://img.shields.io/github/v/release/rizqingmy/qinai-mobile?style=for-the-badge&color=B9A6F7&label=Latest%20APK&logo=android)](https://github.com/rizqingmy/qinai-mobile/releases/latest)
[![Android](https://img.shields.io/badge/Android-13%2B%20ARM64-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/rizqingmy/qinai-mobile/releases)
[![COUI](https://img.shields.io/badge/UI-ColorOS%2017%20Glass-7B61FF?style=for-the-badge)](https://github.com/suqi8/coui)
[![Colab](https://img.shields.io/badge/Train%20Model-Google%20Colab-F9AB00?style=for-the-badge&logo=googlecolab&logoColor=white)](https://colab.research.google.com/github/rizqingmy/qinai-mobile/blob/main/model/colab/QinAi_1_7B_Train_and_GGUF.ipynb)

**On-device ARM64 `llama.cpp` · Bring-Your-Own Cloud API Key · Foldable RPG & 18 Dere Roleplay · ColorOS 17 Frosted Glass · 3D VTuber Companion Server (OBS Ready)**

</div>

---

<table>
<tr>
<td width="110" align="center">
  <img src="assets/qinai_icon.png" alt="QinAi App Icon" width="88" />
  <br/><sub><b>QinAi Icon</b></sub>
</td>
<td>
  <b>QinAi</b> is a lightweight, fast, and customizable AI companion app built for modern Android phones — including tiny cover screens and foldables — without eating all your RAM. Run uncensored local GGUF models right on your phone, connect your own Cloud API key, restyle the entire app with a single <code>.json</code> theme file, or launch a live <b>3D VTuber Companion Server</b> straight into OBS!
</td>
<td width="110" align="center">
  <img src="assets/qinai_sprite.png" alt="QinAi Homescreen Sprite" width="88" />
  <br/><sub><b>Pixel Buddy</b></sub>
</td>
</tr>
</table>

---

## 🌸 What's Inside `v1.2.0`

### 🫧 ColorOS 17 Glass UI + Motion-Blur Transitions + Power Saving Mode
- **Frosted Glass Surfaces**: Built with [`suqi8/coui`](https://github.com/suqi8/coui) (ColorOS 17 Material Blur) over soft luminous ambient orbs — translucent drawers, overlays, and cards with crisp depth.
- **Fluid Motion-Blur Screen Transitions**: Smooth directional slide + subtle motion-blur pulse when switching between Chat, Roleplay, Companion Mode, Models, OTA, and Settings.
- **Power Saving Mode**: One toggle in Settings disables real-time blur, motion-blur transitions, and idle sprite animations whenever you want maximum battery or zero GPU overhead.
- **Universal & Compact-Screen Ready**: Adapts seamlessly from full-size displays and foldable tabletop posture down to tiny 3.4" cover screens.

### ⚔️ Foldable RPG Character Roster & 18 Dere Types
Expand any game section to pick your favorite character — or add your own custom cards:

| Game Universe | Included Characters |
| :--- | :--- |
| **Genshin Impact** | Keqing, Charlotte, Ganyu, Furina, Hu Tao, Raiden Ei, Nahida, Navia |
| **Honkai: Star Rail** | Firefly, Kafka, March 7th, Silver Wolf, Sparkle |
| **Zenless Zone Zero** | Ellen Joe, Miyabi, Burnice, Zhu Yuan |
| **Honkai Impact 3rd** | Elysia, Kiana Kaslana, Raiden Mei |
| **Silver Palace** | Detective Silver, Lady Alfie |
| **Neverness to Everness** | Mint, Nanally, Lacrimosa |
| **Wuthering Waves** | Camellya, Changli, Shorekeeper |

Mix & match any character with **18 selectable Dere Types**:
- **Core 5**: `Tsundere` · `Yandere` · `Kuudere` · `Dandere` · `Deredere`
- **Popular Spin-Offs (13)**: `Himedere / Oujidere` · `Kamidere` · `Bakadere` · `Sadodere` · `Undere` · `Hinedere` · `Mayadere` · `Dorodere` · `Darudere` · `Kekkondere` · `Nyandere` · `Kanedere` · `Byoukidere`

### 🎭 Companion Mode (3D VTuber AI Server for OBS)
Turn QinAi into an interactive **VTuber AI server** right on your phone:
- Supports **`.vrm`**, **`.glb`**, **`.gltf`**, and **`.pmx`** 3D avatar models (with a built-in animated pixel buddy fallback).
- **JSON Tool Calling**: When enabled, the AI emits `<companion_tool>{"emotion":"blush","motion":"shy","subtitle":"..."}</companion_tool>` so your 3D avatar reacts live!
- **External HTTP API**: `POST http://<phone-ip>:8765/api/react` with JSON `{ "emotion": "happy", "motion": "wave", "subtitle": "Hello chat!" }`.
- **OBS Browser Source Ready**: Add `http://<phone-ip>:8765/?obs=1&bg=transparent` in OBS Studio for a transparent stage + live stylized subtitles.

### 🎨 Single-File Custom Themes (`.json`)
Restyle QinAi with a single portable `.json` file (just like Antigravity / VS Code). Export your current theme or import any shared `.json` file from **Settings → Appearance & Single-File Themes**:

```json
{
  "name": "Keqing Electro Glass",
  "isDark": true,
  "isGlass": true,
  "isNightSky": false,
  "bg": "#0F0D1A",
  "surface": "#1A172B",
  "surfaceHigh": "#25203C",
  "userBubble": "#2B2547",
  "codeBg": "#0A0812",
  "text": "#F2EEFF",
  "textDim": "#ABA2C8",
  "border": "#352F54",
  "accent": "#B9A6F7",
  "onAccent": "#120F1F"
}
```

### ☁️ Cloud AI Provider (Bring Your Own API Key) + Local ARM64 `llama.cpp`
Switch effortlessly between three backends in **Settings**:
1. **On-Device ARM64 `llama.cpp` (Offline)**: Built-in JNI engine with `mmap`, Q8_0 KV cache, Flash Attention, and one-tap Hugging Face GGUF downloads (including **Qwen3-1.7B Abliterated**).
2. **Cloud AI API (Own Key)**: One-tap presets for **OpenRouter**, **OpenAI**, **DeepSeek**, **Google Gemini**, **Groq**, or any custom OpenAI-compatible Base URL + Model ID.
3. **Local `llama-server`**: Connect to a Termux or LAN `llama-server` instance.

### 📲 Dedicated Software Update (OTA) Page & GitHub Access
- Full-screen **Software Update** page with release notes, download progress bar, and one-tap APK install.
- Connect a GitHub Personal Access Token to browse your repositories or pull OTA updates from private repos.

---

## 📦 Download & Install

1. Download **`QinAi-v1.2.0.apk`** from the [Latest GitHub Release](https://github.com/rizqingmy/qinai-mobile/releases/latest).
2. Install the APK on any **Android 13+ (ARM64)** device.
3. Open **Models** to download a local GGUF (100% offline), or open **Settings → Cloud AI Provider** to paste your own API key.

---

## 🧠 Train Your Own Private QinAi-1.7B Model (Free Kaggle GPU or Colab)

Want to fine-tune your own **private** uncensored coding + RPG roleplay `QinAi-1.7B-Q4_K_M.gguf`?
- **Kaggle (Recommended — 30 hrs/week free `T4 × 2` / `P100`, 30 GB RAM, private Output tab)**: Download [`model/kaggle/QinAi_1_7B_Kaggle.ipynb`](model/kaggle/QinAi_1_7B_Kaggle.ipynb), import it into Kaggle, turn on **GPU T4 x2** + **Internet**, and click **Save & Run All**.
- **Google Colab**:

<p align="center">
  <a href="https://colab.research.google.com/github/rizqingmy/qinai-mobile/blob/main/model/notebooks/QinAi_1_7B_Colab_T4.ipynb">
    <img src="https://colab.research.google.com/assets/colab-badge.svg" alt="Open In Colab" height="32"/>
  </a>
</p>

---

## 🛠️ Build From Source

```bash
git clone https://github.com/rizqingmy/qinai-mobile.git
cd qinai-mobile
./gradlew testDebugUnitTest assembleDebug
```

The built APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

---

<div align="center">
  <sub>Made with 💜 by <b>rizqingmy</b> · Powered by <code>llama.cpp</code> & <code>suqi8/coui</code></sub>
</div>
