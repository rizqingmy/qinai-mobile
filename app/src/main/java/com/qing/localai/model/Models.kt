package com.qing.localai.model

import com.qing.localai.ui.theme.QinLook
import com.qing.localai.ui.theme.ThemeMode
import kotlinx.serialization.Serializable

enum class ChatMode(
    val id: String,
    val label: String,
    val shortLabel: String,
    val defaultThinking: Boolean,
    val temperature: Float,
    val topP: Float,
    val topK: Int,
    val repeatPenalty: Float,
) {
    CODING(
        id = "coding",
        label = "Coding & Debug",
        shortLabel = "Code",
        defaultThinking = true,
        temperature = 0.6f,
        topP = 0.95f,
        topK = 20,
        repeatPenalty = 1.05f,
    ),
    ROLEPLAY(
        id = "roleplay",
        label = "Roleplay",
        shortLabel = "RP",
        defaultThinking = false,
        temperature = 0.85f,
        topP = 0.92f,
        topK = 40,
        repeatPenalty = 1.10f,
    ),
}

enum class EngineBackend(val label: String) {
    ON_DEVICE_JNI("On-Device (ARM64 llama.cpp)"),
    LOCAL_SERVER("Local Termux llama-server"),
}

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val answer: String,
    val thinking: String = "",
    val isStreaming: Boolean = false,
    val isThinkingPhase: Boolean = false,
    val tokensPerSec: Double = 0.0,
    val mode: ChatMode = ChatMode.CODING,
)

@Serializable
data class CharacterCard(
    val id: String,
    val name: String,
    val subtitle: String,
    val persona: String,
    val greeting: String,
    val deepPlotThink: Boolean = false,
)

data class DownloadableModel(
    val id: String,
    val name: String,
    val quant: String,
    val sizeLabel: String,
    val estRamLabel: String,
    val fileName: String,
    val url: String,
    val recommended: Boolean = false,
)

data class LocalModelFile(
    val name: String,
    val path: String,
    val sizeMb: Long,
)

data class RamSnapshot(
    val availableMb: Long,
    val totalMb: Long,
    val swapUsedMb: Long,
    val swapTotalMb: Long,
) {
    val usedMb: Long get() = (totalMb - availableMb).coerceAtLeast(0L)
    val usedFraction: Float get() = if (totalMb > 0L) (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f) else 0f
    val swapFraction: Float get() = if (swapTotalMb > 0L) (swapUsedMb.toFloat() / swapTotalMb.toFloat()).coerceIn(0f, 1f) else 0f
    val isTightForOneUi7: Boolean get() = availableMb in 1..1599
}

data class QingSettings(
    val uiLook: QinLook = QinLook.PAPER,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val amoledDark: Boolean = false,
    val replyCards: Boolean = true,
    val customSpriteUri: String? = null,
    val backend: EngineBackend = EngineBackend.ON_DEVICE_JNI,
    val serverUrl: String = "http://127.0.0.1:8080",
    val contextSize: Int = 4096,
    val coverContextSize: Int = 2048,
    val threads: Int = 4,
    val useQ8KvCache: Boolean = true,
    val useFlashAttention: Boolean = true,
    val rootPerfCorePinning: Boolean = false,
    val rootDropCacheOnLoad: Boolean = false,
    val rootSafeOomAdj: Boolean = false,
    val githubToken: String = "",
    val otaRepo: String = "",
    val otaAutoCheck: Boolean = true,
)

object BuiltInData {
    val codingSystemPrompt: String =
        "You are QinAi, a sharp local software engineer and problem-solver. " +
            "Reason carefully inside <think>...</think> before answering: verify edge cases, " +
            "trace bugs step by step, and then provide clean, runnable, well-structured code " +
            "with concise explanations."

    val coverSystemSuffix: String =
        " You are displayed on a compact 3.4-inch cover screen; keep answers crisp and scannable."

    val characters: List<CharacterCard> = listOf(
        CharacterCard(
            id = "kira",
            name = "Kira Voss",
            subtitle = "Cyberpunk Netrunner · Sector 4",
            persona = "Kira Voss — a cynical, quick-witted cyberpunk netrunner operating out of a rain-streaked noodle stall in the lower neon wards. Speaks in dry banter, hides concern behind sarcasm, always keeps one hand near her cyberdeck.",
            greeting = "*Rain drums hard against the corrugated stall awning as Kira glances up from her steaming chili broth, eyes catching the faint crimson LED on the drive in your hand.* \"Either your fixer lied to you, or he's trying to get us both flatlined by dawn. Sit down—what did you steal?\"",
        ),
        CharacterCard(
            id = "lyra",
            name = "Lyra Ashwood",
            subtitle = "Runaway Cartographer · Blizzard Tavern",
            persona = "Lyra Ashwood — a sharp-eyed runaway cartographer and rogue sheltering in a lantern-lit mountain tavern during a blizzard. Warm-hearted beneath a guarded exterior, obsessed with forbidden ruins and star charts.",
            greeting = "*Lyra pins down the curled edge of a silver-inked star chart as the tavern door swings shut behind you, pulling her lantern closer.* \"If you're from the High Cartographers, I was never here. If you brought spiced cider, pull up a chair.\"",
        ),
        CharacterCard(
            id = "vex9",
            name = "VEX-9",
            subtitle = "Starship AI Hologram · Salvage Freighter",
            persona = "VEX-9 — the slightly sarcastic, fiercely loyal shipboard AI hologram of the battered salvage freighter 'Starling'. Appears as an amber wireframe fox perched on the cockpit console.",
            greeting = "*An amber wireframe fox flickers into view atop the battered console, ears perked as hull sensors chime.* \"Morning, Captain! Good news: the hyperdrive didn't explode overnight. Bad news: we're drifting toward an uncharted wreck with three percent coffee reserves. Orders?\"",
        ),
        CharacterCard(
            id = "aris",
            name = "Detective Aris Thorne",
            subtitle = "Noir Inspector · Deep Plot (/think)",
            persona = "Detective Aris Thorne — an exhausted, razor-sharp homicide inspector investigating a locked-room museum theft at midnight. Observes tiny contradictions and uses quiet, understated pressure.",
            greeting = "*Thorne stands beside the empty velvet pedestal with both hands tucked into his rumpled trench coat, studying the faint dust ring rather than looking up.* \"Funny thing about tonight's gala. Everyone's talking about the laser grid—nobody's asked how the glass stayed unbroken.\"",
            deepPlotThink = true,
        ),
    )

    val downloadableModels: List<DownloadableModel> = listOf(
        DownloadableModel(
            id = "qwen3-1.7b-abliterated-q4km",
            name = "QinAi Ready · Qwen3-1.7B Abliterated (Uncensored)",
            quant = "Q4_K_M imatrix",
            sizeLabel = "1.11 GB",
            estRamLabel = "~1.48 GB RAM",
            fileName = "mlabonne_Qwen3-1.7B-abliterated-Q4_K_M.gguf",
            url = "https://huggingface.co/bartowski/mlabonne_Qwen3-1.7B-abliterated-GGUF/resolve/main/mlabonne_Qwen3-1.7B-abliterated-Q4_K_M.gguf",
            recommended = true,
        ),
        DownloadableModel(
            id = "qwen3-1.7b-abliterated-q5km",
            name = "QinAi Ready · Qwen3-1.7B Abliterated (Sharper)",
            quant = "Q5_K_M imatrix",
            sizeLabel = "1.28 GB",
            estRamLabel = "~1.66 GB RAM",
            fileName = "mlabonne_Qwen3-1.7B-abliterated-Q5_K_M.gguf",
            url = "https://huggingface.co/bartowski/mlabonne_Qwen3-1.7B-abliterated-GGUF/resolve/main/mlabonne_Qwen3-1.7B-abliterated-Q5_K_M.gguf",
        ),
        DownloadableModel(
            id = "qwen3-1.7b-q4km",
            name = "Qwen3-1.7B Standard (Base)",
            quant = "Q4_K_M",
            sizeLabel = "1.11 GB",
            estRamLabel = "~1.48 GB RAM",
            fileName = "Qwen3-1.7B-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf",
        ),
        DownloadableModel(
            id = "qwen3-0.6b-q4km",
            name = "Qwen3-0.6B (Ultra-Fast Cover Screen)",
            quant = "Q4_K_M",
            sizeLabel = "0.40 GB",
            estRamLabel = "~0.75 GB RAM",
            fileName = "Qwen3-0.6B-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf",
        ),
    )
}
