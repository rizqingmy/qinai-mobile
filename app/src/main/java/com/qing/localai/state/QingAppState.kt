package com.qing.localai.state

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.qing.localai.data.GitHubClient
import com.qing.localai.data.GitHubRepo
import com.qing.localai.data.GitHubUser
import com.qing.localai.data.OtaState
import com.qing.localai.data.OtaUpdater
import com.qing.localai.data.PrefsStore
import com.qing.localai.engine.QingNativeEngine
import com.qing.localai.engine.ThinkStreamParser
import com.qing.localai.model.BuiltInData
import com.qing.localai.model.CharacterCard
import com.qing.localai.model.ChatMessage
import com.qing.localai.model.ChatMode
import com.qing.localai.model.DownloadableModel
import com.qing.localai.model.EngineBackend
import com.qing.localai.model.LocalModelFile
import com.qing.localai.model.QingSettings
import com.qing.localai.system.DeviceMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong

@Stable
class QingAppState(
    private val appContext: Context,
    private val scope: CoroutineScope,
) {
    private val prefs = PrefsStore(appContext)
    val engine = QingNativeEngine()
    private val idCounter = AtomicLong(1L)
    private var generationJob: Job? = null
    private var downloadJob: Job? = null

    // Navigation: 0=Chat, 1=Characters, 2=Models, 3=Settings, 4=GitHub
    var selectedTab by mutableIntStateOf(0)
    var showNavDrawer by mutableStateOf(false)
    var showUsageOverlay by mutableStateOf(false)
    var showOtaSheet by mutableStateOf(false)
    var otaDismissedToPill by mutableStateOf(false)

    var settings by mutableStateOf(prefs.loadSettings())
        private set

    var chatMode by mutableStateOf(ChatMode.CODING)
    var thinkingEnabled by mutableStateOf(ChatMode.CODING.defaultThinking)

    val characters = mutableStateListOf<CharacterCard>().apply { addAll(BuiltInData.characters) }
    var activeCharacter by mutableStateOf(BuiltInData.characters.first())

    val messages = mutableStateListOf<ChatMessage>()
    var inputText by mutableStateOf("")
    var isGenerating by mutableStateOf(false)
    var isLoadingModel by mutableStateOf(false)
    var loadedModelName by mutableStateOf<String?>(null)
    var statusMessage by mutableStateOf<String?>(null)
    var lastTokensPerSec by mutableDoubleStateOf(0.0)

    // Models & Downloads
    val localModels = mutableStateListOf<LocalModelFile>()
    var downloadingModelId by mutableStateOf<String?>(null)
    var downloadProgress by mutableFloatStateOf(0f)
    var downloadStatusText by mutableStateOf("")

    // GitHub API Key & OTA state
    var githubUser by mutableStateOf<GitHubUser?>(
        prefs.githubLogin.takeIf { it.isNotBlank() }?.let {
            GitHubUser(login = it, name = prefs.githubName.ifBlank { it }, publicRepos = prefs.githubPublicRepos)
        },
    )
    val githubRepos = mutableStateListOf<GitHubRepo>()
    var githubBusy by mutableStateOf(false)
    var githubStatus by mutableStateOf<String?>(null)
    var otaState by mutableStateOf<OtaState>(OtaState.Idle)

    // Device / Root / Z Flip 5 Fold Telemetry
    var ramSnapshot by mutableStateOf(DeviceMonitor.readRamSnapshot())
    var rootAvailable by mutableStateOf(false)
    var isFlexMode by mutableStateOf(false)

    private val modelsDir: File
        get() = File(appContext.filesDir, "models").apply { mkdirs() }

    init {
        refreshLocalModels()
        scope.launch {
            OtaUpdater.state.collect { st ->
                otaState = st
            }
        }
        scope.launch {
            rootAvailable = DeviceMonitor.checkRootAvailable()
        }
        scope.launch {
            while (isActive) {
                ramSnapshot = DeviceMonitor.readRamSnapshot()
                delay(3000)
            }
        }
        // Auto-check OTA at most once per hour if repo configured
        if (settings.otaAutoCheck && settings.otaRepo.isNotBlank()) {
            val elapsed = System.currentTimeMillis() - prefs.otaLastCheckedMs
            if (elapsed > 60L * 60L * 1000L) {
                checkForUpdates(manual = false)
            }
        }
    }

    fun updateSettings(transform: (QingSettings) -> QingSettings) {
        val next = transform(settings)
        settings = next
        prefs.saveSettings(next)
    }

    fun estimateContextTokens(): Int {
        val chars = messages.sumOf { it.answer.length + it.thinking.length }
        return (chars / 4) + if (messages.isNotEmpty()) 180 else 0
    }

    fun switchMode(newMode: ChatMode) {
        if (chatMode == newMode) return
        chatMode = newMode
        thinkingEnabled = if (newMode == ChatMode.ROLEPLAY) {
            activeCharacter.deepPlotThink
        } else {
            newMode.defaultThinking
        }
    }

    fun selectCharacter(card: CharacterCard) {
        activeCharacter = card
        chatMode = ChatMode.ROLEPLAY
        thinkingEnabled = card.deepPlotThink
        messages.clear()
        seedCharacterGreeting(card)
        selectedTab = 0
        showNavDrawer = false
    }

    fun addCustomCharacter(name: String, subtitle: String, persona: String, greeting: String, deepThink: Boolean) {
        val card = CharacterCard(
            id = "custom_${System.currentTimeMillis()}",
            name = name.trim(),
            subtitle = subtitle.trim().ifBlank { "Custom Persona" },
            persona = persona.trim(),
            greeting = greeting.trim(),
            deepPlotThink = deepThink,
        )
        characters.add(0, card)
        selectCharacter(card)
    }

    private fun seedCharacterGreeting(card: CharacterCard) {
        if (card.greeting.isNotBlank()) {
            messages.add(
                ChatMessage(
                    id = idCounter.getAndIncrement(),
                    isUser = false,
                    answer = card.greeting,
                    mode = ChatMode.ROLEPLAY,
                ),
            )
        }
    }

    fun newChat() {
        stopGeneration()
        messages.clear()
        if (chatMode == ChatMode.ROLEPLAY) {
            seedCharacterGreeting(activeCharacter)
        }
    }

    fun setCustomSpriteUri(uri: Uri?) {
        updateSettings { it.copy(customSpriteUri = uri?.toString()) }
        statusMessage = if (uri != null) "Custom homescreen sprite updated!" else "Reset to default QinAi sprite"
    }

    // ---- GitHub API Key & OTA Actions ----

    fun verifyAndSaveGitHubToken(tokenInput: String) {
        val clean = tokenInput.trim()
        if (clean.isEmpty()) {
            githubStatus = "Please paste a GitHub Personal Access Token (ghp_… or github_pat_…)"
            return
        }
        githubBusy = true
        githubStatus = "Verifying key with GitHub…"
        scope.launch {
            val res = GitHubClient.verifyToken(clean)
            res.onSuccess { user ->
                updateSettings { it.copy(githubToken = clean) }
                githubUser = user
                prefs.githubLogin = user.login
                prefs.githubName = user.name
                prefs.githubPublicRepos = user.publicRepos
                githubStatus = "Connected as @${user.login}"
                refreshGitHubRepos()
            }.onFailure { err ->
                githubStatus = err.message ?: "Failed to verify GitHub API key"
            }
            githubBusy = false
        }
    }

    fun disconnectGitHub() {
        prefs.clearGitHubProfile()
        updateSettings { it.copy(githubToken = "") }
        githubUser = null
        githubRepos.clear()
        githubStatus = "Disconnected from GitHub"
    }

    fun refreshGitHubRepos() {
        val token = settings.githubToken
        if (token.isBlank()) return
        scope.launch {
            githubBusy = true
            GitHubClient.listRepos(token).onSuccess { list ->
                githubRepos.clear()
                githubRepos.addAll(list)
            }.onFailure { err ->
                githubStatus = err.message ?: "Could not load repositories"
            }
            githubBusy = false
        }
    }

    fun selectOtaRepo(repo: String) {
        val normalized = repo.trim().removePrefix("https://github.com/").trim('/')
        updateSettings { it.copy(otaRepo = normalized) }
        githubStatus = "OTA repository set to $normalized"
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (manual) {
            showOtaSheet = true
            otaDismissedToPill = false
        }
        scope.launch {
            OtaUpdater.checkForUpdate(
                repo = settings.otaRepo,
                token = settings.githubToken.takeIf { it.isNotBlank() },
            )
            prefs.otaLastCheckedMs = System.currentTimeMillis()
            if (!manual && OtaUpdater.state.value is OtaState.Available) {
                otaDismissedToPill = true
            }
        }
    }

    fun startOtaInstall() {
        val release = (otaState as? OtaState.Available)?.release
            ?: (otaState as? OtaState.Failed)?.release
            ?: return
        scope.launch {
            OtaUpdater.downloadAndInstall(
                ctx = appContext,
                release = release,
                token = settings.githubToken.takeIf { it.isNotBlank() },
            )
        }
    }

    // ---- Chat Generation ----

    fun sendMessage(isCoverScreen: Boolean) {
        val trimmed = inputText.trim()
        if (trimmed.isEmpty() || isGenerating) return
        inputText = ""

        messages.add(
            ChatMessage(
                id = idCounter.getAndIncrement(),
                isUser = true,
                answer = trimmed,
                mode = chatMode,
            ),
        )

        val assistantId = idCounter.getAndIncrement()
        val assistantIdx = messages.size
        messages.add(
            ChatMessage(
                id = assistantId,
                isUser = false,
                answer = "",
                thinking = "",
                isStreaming = true,
                isThinkingPhase = thinkingEnabled,
                mode = chatMode,
            ),
        )

        val systemPrompt = buildSystemPrompt(isCoverScreen)
        val historySnapshot = messages.dropLast(1).toList()
        val maxTok = if (isCoverScreen) 384 else if (chatMode == ChatMode.ROLEPLAY) 512 else 1536
        val mode = chatMode
        val think = thinkingEnabled

        isGenerating = true
        generationJob = scope.launch {
            val parser = ThinkStreamParser()
            var lastUiPush = 0L

            fun pushUi(force: Boolean = false) {
                val now = System.currentTimeMillis()
                if (!force && now - lastUiPush < 35L) return
                lastUiPush = now
                if (assistantIdx < messages.size && messages[assistantIdx].id == assistantId) {
                    messages[assistantIdx] = messages[assistantIdx].copy(
                        thinking = parser.thinking,
                        answer = parser.answer,
                        isThinkingPhase = parser.isCurrentlyThinking,
                    )
                }
            }

            val result = when (settings.backend) {
                EngineBackend.ON_DEVICE_JNI -> engine.generateOnDevice(
                    systemPrompt = systemPrompt,
                    history = historySnapshot,
                    enableThinking = think,
                    maxTokens = maxTok,
                    temperature = mode.temperature,
                    topP = mode.topP,
                    topK = mode.topK,
                    repeatPenalty = mode.repeatPenalty,
                    onToken = { chunk ->
                        parser.feed(chunk)
                        scope.launch(Dispatchers.Main) { pushUi(false) }
                    },
                )
                EngineBackend.LOCAL_SERVER -> engine.generateViaLocalServer(
                    baseUrl = settings.serverUrl,
                    systemPrompt = systemPrompt,
                    history = historySnapshot,
                    enableThinking = think,
                    maxTokens = maxTok,
                    temperature = mode.temperature,
                    topP = mode.topP,
                    onToken = { chunk ->
                        parser.feed(chunk)
                        scope.launch(Dispatchers.Main) { pushUi(false) }
                    },
                )
            }

            parser.finish()
            val tokSec = result.getOrElse { err ->
                if (parser.answer.isBlank() && assistantIdx < messages.size) {
                    messages[assistantIdx] = messages[assistantIdx].copy(
                        answer = "⚠ ${err.message ?: "Generation failed"}",
                        isStreaming = false,
                        isThinkingPhase = false,
                    )
                }
                0.0
            }
            if (tokSec > 0.1) lastTokensPerSec = tokSec
            if (assistantIdx < messages.size && messages[assistantIdx].id == assistantId) {
                val cur = messages[assistantIdx]
                messages[assistantIdx] = cur.copy(
                    thinking = parser.thinking,
                    answer = if (parser.answer.isNotBlank()) parser.answer else cur.answer,
                    isStreaming = false,
                    isThinkingPhase = false,
                    tokensPerSec = tokSec,
                )
            }
            isGenerating = false
            ramSnapshot = DeviceMonitor.readRamSnapshot()
        }
    }

    fun stopGeneration() {
        engine.stop()
        generationJob?.cancel()
        isGenerating = false
    }

    private fun buildSystemPrompt(isCoverScreen: Boolean): String {
        val base = when (chatMode) {
            ChatMode.CODING -> BuiltInData.codingSystemPrompt
            ChatMode.ROLEPLAY -> {
                val c = activeCharacter
                if (thinkingEnabled) {
                    "You are a master roleplay actor. Briefly plan character subtext inside <think>...</think> (2-3 sentences), then reply strictly in character with dialogue and *actions*.\n\nCharacter: ${c.persona}"
                } else {
                    "You are an immersive roleplay partner. Stay strictly in character, weave natural dialogue with vivid *actions and sensory details*, and never break the fourth wall.\n\nCharacter: ${c.persona}"
                }
            }
        }
        return if (isCoverScreen) base + BuiltInData.coverSystemSuffix else base
    }

    // ---- Models ----

    fun refreshLocalModels() {
        val found = modelsDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".gguf", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { LocalModelFile(name = it.name, path = it.absolutePath, sizeMb = it.length() / (1024 * 1024)) }
            ?: emptyList()
        localModels.clear()
        localModels.addAll(found)
    }

    fun loadLocalModel(model: LocalModelFile, isCoverScreen: Boolean) {
        if (isLoadingModel) return
        isLoadingModel = true
        statusMessage = "Loading ${model.name}…"
        scope.launch {
            if (rootAvailable && settings.rootDropCacheOnLoad) {
                DeviceMonitor.flushCleanCaches()
            }
            val ctx = if (isCoverScreen) settings.coverContextSize else settings.contextSize
            val res = engine.loadModel(
                modelPath = model.path,
                contextSize = ctx,
                threads = settings.threads,
                useQ8Kv = settings.useQ8KvCache,
                useFlashAttn = settings.useFlashAttention,
            )
            res.onSuccess {
                loadedModelName = model.name
                if (rootAvailable && settings.rootPerfCorePinning) {
                    DeviceMonitor.pinToPerformanceCores()
                }
                if (rootAvailable && settings.rootSafeOomAdj) {
                    DeviceMonitor.applyGentleOomScore()
                }
                statusMessage = "Loaded ${model.name} (ctx=$ctx, Q8 KV=${settings.useQ8KvCache})"
            }.onFailure { err ->
                loadedModelName = null
                statusMessage = err.message ?: "Failed to load model"
            }
            isLoadingModel = false
            ramSnapshot = DeviceMonitor.readRamSnapshot()
        }
    }

    fun unloadModel() {
        scope.launch {
            stopGeneration()
            engine.unload()
            loadedModelName = null
            statusMessage = "Model unloaded — RAM released"
            ramSnapshot = DeviceMonitor.readRamSnapshot()
        }
    }

    fun deleteLocalModel(model: LocalModelFile) {
        if (engine.loadedModelPath == model.path) {
            unloadModel()
        }
        runCatching { File(model.path).delete() }
        refreshLocalModels()
    }

    fun importLocalGgufUri(uri: Uri) {
        scope.launch {
            statusMessage = "Importing GGUF into app storage…"
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = resolveDisplayName(uri) ?: "imported_${System.currentTimeMillis()}.gguf"
                    val safeName = if (fileName.endsWith(".gguf", true)) fileName else "$fileName.gguf"
                    val target = File(modelsDir, safeName)
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(target).use { out -> input.copyTo(out, bufferSize = 256 * 1024) }
                    } ?: error("Unable to open selected file")
                    target
                }
            }
            res.onSuccess {
                refreshLocalModels()
                statusMessage = "Imported ${it.name} (${it.length() / (1024 * 1024)} MB)"
            }.onFailure {
                statusMessage = "Import failed: ${it.message}"
            }
        }
    }

    fun downloadModel(model: DownloadableModel) {
        if (downloadingModelId != null) return
        downloadingModelId = model.id
        downloadProgress = 0f
        downloadStatusText = "Connecting to Hugging Face…"

        downloadJob = scope.launch(Dispatchers.IO) {
            val partFile = File(modelsDir, "${model.fileName}.part")
            val finalFile = File(modelsDir, model.fileName)
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(model.url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                }
                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { out ->
                        val buf = ByteArray(128 * 1024)
                        var lastUpdate = 0L
                        while (isActive) {
                            val read = input.read(buf)
                            if (read < 0) break
                            out.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastUpdate > 250L) {
                                lastUpdate = now
                                val pct = if (totalBytes > 0) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                                val mb = downloaded / (1024 * 1024)
                                val totMb = if (totalBytes > 0) totalBytes / (1024 * 1024) else 0L
                                withContext(Dispatchers.Main) {
                                    downloadProgress = pct
                                    downloadStatusText = if (totMb > 0) "$mb / $totMb MB" else "$mb MB"
                                }
                            }
                        }
                    }
                }
                if (isActive) {
                    if (finalFile.exists()) finalFile.delete()
                    partFile.renameTo(finalFile)
                    withContext(Dispatchers.Main) {
                        downloadingModelId = null
                        downloadProgress = 1f
                        downloadStatusText = ""
                        refreshLocalModels()
                        statusMessage = "Downloaded ${model.fileName}"
                    }
                }
            } catch (e: Exception) {
                partFile.delete()
                withContext(Dispatchers.Main) {
                    downloadingModelId = null
                    downloadStatusText = ""
                    statusMessage = "Download failed: ${e.message}"
                }
            } finally {
                conn?.disconnect()
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadingModelId = null
        downloadProgress = 0f
        downloadStatusText = ""
    }

    fun applyRootTuneNow() {
        scope.launch {
            if (!rootAvailable) {
                statusMessage = "Root (su) not detected on this device"
                return@launch
            }
            val notes = mutableListOf<String>()
            if (settings.rootDropCacheOnLoad) {
                DeviceMonitor.flushCleanCaches().onSuccess { notes += "Caches flushed" }
            }
            if (settings.rootPerfCorePinning) {
                DeviceMonitor.pinToPerformanceCores().onSuccess { notes += "Pinned to SD8G2 cores 3–7" }
            }
            if (settings.rootSafeOomAdj) {
                DeviceMonitor.applyGentleOomScore().onSuccess { notes += "oom_score_adj=100" }
            }
            ramSnapshot = DeviceMonitor.readRamSnapshot()
            statusMessage = if (notes.isEmpty()) "Enable at least one Root toggle first" else notes.joinToString(" · ")
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
