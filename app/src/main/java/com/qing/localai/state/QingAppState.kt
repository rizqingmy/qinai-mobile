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
import com.qing.localai.companion.CompanionServer
import com.qing.localai.companion.CompanionToolParser
import com.qing.localai.data.ChatHistoryStore
import com.qing.localai.data.ChatSession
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
import com.qing.localai.model.DereType
import com.qing.localai.model.DownloadableModel
import com.qing.localai.model.EngineBackend
import com.qing.localai.model.LocalModelFile
import com.qing.localai.model.QingSettings
import com.qing.localai.system.DeviceMonitor
import com.qing.localai.system.NowPlayingInfo
import com.qing.localai.system.NowPlayingMonitor
import com.qing.localai.ui.theme.QinColors
import com.qing.localai.ui.theme.QinLook
import com.qing.localai.ui.theme.QinThemeSerializer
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
    private val historyStore = ChatHistoryStore(appContext)
    val engine = QingNativeEngine()
    val companionServer = CompanionServer(appContext, scope)
    private val idCounter = AtomicLong(1L)
    private var generationJob: Job? = null
    private var downloadJob: Job? = null

    // Navigation: 0=Chat, 1=Roleplay, 2=Models, 3=Settings, 4=GitHub, 5=Companion, 6=OTA Update, 7=Profile
    var selectedTab by mutableIntStateOf(0)
    var settingsSection by mutableStateOf<String?>(null)
    var showNavDrawer by mutableStateOf(false)
    var showUsageOverlay by mutableStateOf(false)
    var otaDismissedToPill by mutableStateOf(false)

    // Antigravity Remote Control state
    var remoteBusy by mutableStateOf(false)
    var remoteResponse by mutableStateOf("")
    var remoteConnected by mutableStateOf(false)

    var settings by mutableStateOf(prefs.loadSettings())
        private set

    var chatMode by mutableStateOf(ChatMode.CODING)
    var thinkingEnabled by mutableStateOf(ChatMode.CODING.defaultThinking)

    val characters = mutableStateListOf<CharacterCard>().apply { addAll(BuiltInData.characters) }
    var activeCharacter by mutableStateOf(BuiltInData.characters.first())

    val messages = mutableStateListOf<ChatMessage>()
    val chatSessions = mutableStateListOf<ChatSession>()
    var currentSessionId by mutableStateOf("chat_${System.currentTimeMillis()}")
    var heroQuoteIndex by mutableIntStateOf(((System.currentTimeMillis() / 13L) % 1000L).toInt())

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

    // Companion Mode (VTuber 3D Server)
    var companionServerRunning by mutableStateOf(false)
    var companionEmotion by mutableStateOf("neutral")
    var companionModelName by mutableStateOf<String?>(
        settings.companionModelPath?.let { File(it).takeIf(File::exists)?.name },
    )
    var companionLanUrl by mutableStateOf("http://127.0.0.1:${settings.companionPort}")

    // Discord-style Now Playing Music Status
    var nowPlaying by mutableStateOf<NowPlayingInfo?>(null)
    var hasNowPlayingAccess by mutableStateOf(NowPlayingMonitor.hasNotificationAccess(appContext))
    var mediaShuffleOn by mutableStateOf(false)
    var mediaRepeatOn by mutableStateOf(false)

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

    // Device / Root / Foldable Telemetry
    var ramSnapshot by mutableStateOf(DeviceMonitor.readRamSnapshot())
    var rootAvailable by mutableStateOf(false)
    var isFlexMode by mutableStateOf(false)

    // Pixelated Sky Live Weather & Time state
    var liveWeather by mutableStateOf(com.qing.localai.system.PixelSkyWeather.timeFallback())

    private val modelsDir: File
        get() = File(appContext.filesDir, "models").apply { mkdirs() }

    private val companionDir: File
        get() = File(appContext.filesDir, "companion_models").apply { mkdirs() }

    init {
        chatSessions.addAll(historyStore.loadAll())
        settings.companionModelPath?.let { path ->
            val f = File(path)
            if (f.exists()) companionServer.modelFile = f
        }
        refreshLocalModels()
        // Auto-restore the last selected local GGUF model after quitting/reopening the app
        val savedPath = prefs.lastLoadedModelPath
        if (settings.backend == EngineBackend.ON_DEVICE_JNI && savedPath.isNotBlank()) {
            val savedModel = localModels.firstOrNull { it.path == savedPath }
                ?: File(savedPath).takeIf { it.exists() && it.isFile }?.let {
                    LocalModelFile(name = it.name, path = it.absolutePath, sizeMb = it.length() / (1024 * 1024))
                }
            if (savedModel != null) {
                loadLocalModel(savedModel, isCompactScreen = false, silent = true)
            }
        }
        scope.launch {
            OtaUpdater.state.collect { st -> otaState = st }
        }
        scope.launch {
            rootAvailable = DeviceMonitor.checkRootAvailable()
        }
        scope.launch {
            liveWeather = com.qing.localai.system.PixelSkyWeather.fetchLiveOrFallback(forceRefresh = false)
        }
        scope.launch {
            while (isActive) {
                ramSnapshot = DeviceMonitor.readRamSnapshot()
                hasNowPlayingAccess = NowPlayingMonitor.hasNotificationAccess(appContext)
                nowPlaying = if (hasNowPlayingAccess) {
                    withContext(Dispatchers.Default) { NowPlayingMonitor.readNowPlaying(appContext) }
                } else {
                    null
                }
                delay(2000)
            }
        }
        if (settings.otaAutoCheck && settings.otaRepo.isNotBlank()) {
            val elapsed = System.currentTimeMillis() - prefs.otaLastCheckedMs
            if (elapsed > 60L * 60L * 1000L) {
                checkForUpdates(navigateToPage = false)
            }
        }
    }

    fun resolvedPixelSkyCondition(): com.qing.localai.ui.theme.PixelSkyCondition = when (settings.pixelSkyMode) {
        com.qing.localai.ui.theme.PixelSkyMode.AUTO_LIVE -> liveWeather.condition
        com.qing.localai.ui.theme.PixelSkyMode.SUNNY -> com.qing.localai.ui.theme.PixelSkyCondition.SUNNY
        com.qing.localai.ui.theme.PixelSkyMode.CLOUDY -> com.qing.localai.ui.theme.PixelSkyCondition.CLOUDY
        com.qing.localai.ui.theme.PixelSkyMode.RAIN -> com.qing.localai.ui.theme.PixelSkyCondition.RAIN
        com.qing.localai.ui.theme.PixelSkyMode.NIGHT -> com.qing.localai.ui.theme.PixelSkyCondition.NIGHT
    }

    fun refreshLiveWeather() {
        scope.launch {
            liveWeather = com.qing.localai.system.PixelSkyWeather.fetchLiveOrFallback(forceRefresh = true)
            statusMessage = "Sky synced: ${liveWeather.label}"
        }
    }

    fun openNowPlayingSettings() {
        NowPlayingMonitor.openNotificationAccessSettings(appContext)
    }

    fun mediaPlayPause() {
        NowPlayingMonitor.togglePlayPause(appContext)
        scope.launch {
            delay(250)
            nowPlaying = NowPlayingMonitor.readNowPlaying(appContext)
        }
    }

    fun mediaNext() {
        NowPlayingMonitor.skipNext(appContext)
        scope.launch {
            delay(350)
            nowPlaying = NowPlayingMonitor.readNowPlaying(appContext)
        }
    }

    fun mediaPrevious() {
        NowPlayingMonitor.skipPrevious(appContext)
        scope.launch {
            delay(350)
            nowPlaying = NowPlayingMonitor.readNowPlaying(appContext)
        }
    }

    fun mediaToggleShuffle() {
        mediaShuffleOn = !mediaShuffleOn
        NowPlayingMonitor.triggerCustomOrMediaKey(appContext, "shuffle")
    }

    fun mediaToggleRepeat() {
        mediaRepeatOn = !mediaRepeatOn
        NowPlayingMonitor.triggerCustomOrMediaKey(appContext, "repeat")
    }

    fun pingRemoteEndpoint() {
        val url = settings.remoteServerUrl.trim()
        if (url.isBlank()) {
            remoteResponse = "Set a Remote Endpoint URL first."
            return
        }
        remoteBusy = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5000
                        readTimeout = 5000
                        if (settings.remoteAuthToken.isNotBlank()) {
                            setRequestProperty("Authorization", "Bearer ${settings.remoteAuthToken}")
                        }
                    }
                    val code = conn.responseCode
                    val body = runCatching {
                        (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
                    }.getOrDefault("")
                    conn.disconnect()
                    "HTTP $code · ${body.take(180).ifBlank { "Connected" }}"
                }
            }
            remoteConnected = res.isSuccess
            remoteResponse = res.fold(
                onSuccess = { "OK: $it" },
                onFailure = { "Reach failed: ${it.message}" },
            )
            remoteBusy = false
        }
    }

    fun sendRemoteCommand(command: String) {
        val url = settings.remoteServerUrl.trim()
        if (url.isBlank()) {
            remoteResponse = "Set a Remote Endpoint URL first."
            return
        }
        remoteBusy = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val escaped = command.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                    val payload = """{"command":"$escaped","prompt":"$escaped","source":"qinai-mobile"}"""
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 8000
                        readTimeout = 20000
                        setRequestProperty("Content-Type", "application/json")
                        if (settings.remoteAuthToken.isNotBlank()) {
                            setRequestProperty("Authorization", "Bearer ${settings.remoteAuthToken}")
                        }
                        outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                    }
                    val code = conn.responseCode
                    val body = runCatching {
                        (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
                    }.getOrDefault("")
                    conn.disconnect()
                    "HTTP $code\n${body.take(600).ifBlank { "Command delivered." }}"
                }
            }
            remoteResponse = res.fold(
                onSuccess = { it },
                onFailure = { "Send failed: ${it.message}" },
            )
            remoteBusy = false
        }
    }

    fun rollHeroQuote() {
        heroQuoteIndex++
    }

    fun activeDere(): DereType? =
        BuiltInData.dereTypes.firstOrNull { it.id == settings.selectedDereId }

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
        if (settings.selectedDereId == "none" && card.defaultDereId != "none") {
            updateSettings { it.copy(selectedDereId = card.defaultDereId) }
        }
        messages.clear()
        seedCharacterGreeting(card)
        companionServer.updateReaction(
            character = card.name,
            dere = activeDere()?.name.orEmpty(),
            subtitle = card.greeting.take(180),
            emotion = "happy",
            motion = "wave",
        )
        selectedTab = 0
        showNavDrawer = false
    }

    fun selectDere(dereId: String) {
        updateSettings { it.copy(selectedDereId = dereId) }
        companionServer.updateReaction(dere = activeDere()?.name.orEmpty())
    }

    fun addCustomCharacter(name: String, game: String, subtitle: String, persona: String, greeting: String, dereId: String, deepThink: Boolean) {
        val card = CharacterCard(
            id = "custom_${System.currentTimeMillis()}",
            game = game.ifBlank { "Custom" },
            name = name.trim(),
            subtitle = subtitle.trim().ifBlank { "Custom RPG Persona" },
            persona = persona.trim(),
            greeting = greeting.trim(),
            defaultDereId = dereId,
            deepPlotThink = deepThink,
        )
        characters.add(0, card)
        selectCharacter(card)
    }

    private fun seedCharacterGreeting(card: CharacterCard) {
        if (card.greeting.isNotBlank()) {
            val personalized = card.greeting.replace("Traveler", settings.userName, ignoreCase = true)
            messages.add(
                ChatMessage(
                    id = idCounter.getAndIncrement(),
                    isUser = false,
                    answer = personalized,
                    mode = ChatMode.ROLEPLAY,
                ),
            )
        }
    }

    fun newChat() {
        stopGeneration()
        saveCurrentSession()
        currentSessionId = "chat_${System.currentTimeMillis()}"
        messages.clear()
        rollHeroQuote()
        if (chatMode == ChatMode.ROLEPLAY) {
            seedCharacterGreeting(activeCharacter)
        }
    }

    fun saveCurrentSession() {
        if (messages.none { it.isUser }) return
        val firstUser = messages.firstOrNull { it.isUser }?.answer?.trim().orEmpty()
        val title = when {
            chatMode == ChatMode.ROLEPLAY -> "${activeCharacter.name}: ${firstUser.take(32)}"
            firstUser.isNotBlank() -> firstUser.lineSequence().first().take(42)
            else -> "Untitled Chat"
        }
        val session = ChatSession(
            id = currentSessionId,
            title = title,
            modeName = chatMode.name,
            characterId = activeCharacter.id,
            updatedAtMs = System.currentTimeMillis(),
            messages = messages.map { ChatHistoryStore.toSaved(it) },
        )
        val idx = chatSessions.indexOfFirst { it.id == currentSessionId }
        if (idx >= 0) {
            chatSessions[idx] = session
        } else {
            chatSessions.add(0, session)
        }
        chatSessions.sortByDescending { it.updatedAtMs }
        val snapshot = chatSessions.toList()
        scope.launch(Dispatchers.IO) { historyStore.saveAll(snapshot) }
    }

    fun openSession(session: ChatSession) {
        stopGeneration()
        saveCurrentSession()
        currentSessionId = session.id
        chatMode = runCatching { ChatMode.valueOf(session.modeName) }.getOrDefault(ChatMode.CODING)
        characters.firstOrNull { it.id == session.characterId }?.let { activeCharacter = it }
        messages.clear()
        messages.addAll(session.messages.map { ChatHistoryStore.toMessage(it) })
        val maxId = messages.maxOfOrNull { it.id } ?: 0L
        if (maxId >= idCounter.get()) idCounter.set(maxId + 1L)
        selectedTab = 0
        showNavDrawer = false
    }

    fun deleteSession(sessionId: String) {
        chatSessions.removeAll { it.id == sessionId }
        if (currentSessionId == sessionId) {
            currentSessionId = "chat_${System.currentTimeMillis()}"
            messages.clear()
        }
        val snapshot = chatSessions.toList()
        scope.launch(Dispatchers.IO) { historyStore.saveAll(snapshot) }
    }

    fun setCustomSpriteUri(uri: Uri?) {
        updateSettings { it.copy(customSpriteUri = uri?.toString()) }
        statusMessage = if (uri != null) "Custom homescreen sprite updated!" else "Reset to default QinAi sprite"
    }

    fun importCustomAvatarUri(uri: Uri) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val target = File(appContext.filesDir, "user_avatar_${System.currentTimeMillis()}.jpg")
                    appContext.filesDir.listFiles()?.filter { it.name.startsWith("user_avatar_") }?.forEach { it.delete() }
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(target).use { out -> input.copyTo(out, 64 * 1024) }
                    } ?: error("Unable to open image")
                    target.absolutePath
                }
            }
            res.onSuccess { path ->
                updateSettings { it.copy(customAvatarUri = path) }
                statusMessage = "Profile picture updated!"
            }.onFailure { err ->
                statusMessage = "Could not set profile picture: ${err.message}"
            }
        }
    }

    fun resetCustomAvatar() {
        runCatching {
            appContext.filesDir.listFiles()?.filter { it.name.startsWith("user_avatar_") }?.forEach { it.delete() }
        }
        updateSettings { it.copy(customAvatarUri = null) }
        statusMessage = "Profile picture reset to default"
    }

    // ---- Single-File Custom Theme Import / Export ----

    fun importThemeUri(uri: Uri) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                        ?: error("Unable to read selected theme file")
                    val parsed = QinThemeSerializer.parse(raw).getOrThrow()
                    raw to parsed
                }
            }
            res.onSuccess { (raw, parsed) ->
                updateSettings { it.copy(customThemeJson = raw, uiLook = QinLook.CUSTOM) }
                statusMessage = "Loaded custom theme: ${parsed.name}"
            }.onFailure { err ->
                statusMessage = "Invalid theme JSON: ${err.message}"
            }
        }
    }

    fun exportThemeToUri(uri: Uri, currentColors: QinColors) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val text = QinThemeSerializer.export(currentColors.themeName.ifBlank { "QinAi Custom Theme" }, currentColors)
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(text.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open destination file")
                }
            }
            statusMessage = res.fold(
                onSuccess = { "Exported single-file theme (.json)!" },
                onFailure = { "Export failed: ${it.message}" },
            )
        }
    }

    // ---- Companion Mode (VTuber 3D AI Server) ----

    fun toggleCompanionServer() {
        if (companionServerRunning) {
            scope.launch(Dispatchers.IO) { companionServer.stop() }
            companionServerRunning = false
            statusMessage = "Companion 3D server stopped"
        } else {
            scope.launch {
                val port = settings.companionPort
                val res = withContext(Dispatchers.IO) { companionServer.start(port) }
                res.onSuccess { p ->
                    val ip = withContext(Dispatchers.IO) { companionServer.getLocalIpAddress() }
                    companionLanUrl = "http://$ip:$p"
                    companionServerRunning = true
                    companionServer.updateReaction(
                        character = activeCharacter.name,
                        dere = activeDere()?.name.orEmpty(),
                        showSubtitles = settings.companionSubtitles,
                    )
                    statusMessage = "Companion OBS Server live on port $p"
                }.onFailure { err ->
                    companionServerRunning = false
                    statusMessage = "Failed to start server: ${err.message}"
                }
            }
        }
    }

    fun triggerCompanionEmotion(emotion: String, motion: String = "bounce", subtitle: String? = null) {
        companionEmotion = emotion
        companionServer.updateReaction(
            emotion = emotion,
            motion = motion,
            subtitle = subtitle,
            character = activeCharacter.name,
            dere = activeDere()?.name.orEmpty(),
            showSubtitles = settings.companionSubtitles,
        )
    }

    fun importCompanionModelUri(uri: Uri) {
        scope.launch {
            statusMessage = "Importing 3D avatar model…"
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = resolveDisplayName(uri) ?: "avatar_${System.currentTimeMillis()}.vrm"
                    val target = File(companionDir, fileName)
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(target).use { out -> input.copyTo(out, 256 * 1024) }
                    } ?: error("Unable to read 3D model file")
                    target
                }
            }
            res.onSuccess { file ->
                companionServer.modelFile = file
                companionModelName = file.name
                updateSettings { it.copy(companionModelPath = file.absolutePath) }
                companionServer.updateReaction(
                    character = activeCharacter.name,
                    emotion = "happy",
                    motion = "wave",
                )
                statusMessage = "Loaded 3D model: ${file.name}"
            }.onFailure { err ->
                statusMessage = "3D model import failed: ${err.message}"
            }
        }
    }

    fun clearCompanionModel() {
        companionServer.modelFile = null
        companionModelName = null
        updateSettings { it.copy(companionModelPath = null) }
        companionServer.updateReaction()
        statusMessage = "Switched back to built-in pixel companion"
    }

    // ---- GitHub API Key & Dedicated OTA Page ----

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

    fun checkForUpdates(navigateToPage: Boolean = true) {
        if (navigateToPage) {
            selectedTab = 6
            otaDismissedToPill = false
        }
        scope.launch {
            OtaUpdater.checkForUpdate(
                repo = settings.otaRepo,
                token = settings.githubToken.takeIf { it.isNotBlank() },
            )
            prefs.otaLastCheckedMs = System.currentTimeMillis()
            if (!navigateToPage && OtaUpdater.state.value is OtaState.Available) {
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

    // ---- Chat Generation (Local JNI, Cloud API Key, or Local Server + Companion Tool Calling) ----

    fun sendMessage(isCompactScreen: Boolean) {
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

        val companionActive = companionServerRunning && settings.companionToolCalling
        if (companionActive) {
            companionServer.updateReaction(emotion = "thinking", motion = "idle", speaking = true)
        }

        val systemPrompt = buildSystemPrompt(isCompactScreen, includeCompanionTool = companionActive)
        val historySnapshot = messages.dropLast(1).toList()
        val maxTok = if (isCompactScreen) 384 else if (chatMode == ChatMode.ROLEPLAY) 512 else 1536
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
                val (cleanAnswer, reaction) = if (companionActive) {
                    CompanionToolParser.extract(parser.answer)
                } else {
                    parser.answer to null
                }
                if (reaction != null) {
                    companionEmotion = reaction.emotion
                    companionServer.updateReaction(
                        emotion = reaction.emotion,
                        motion = reaction.motion,
                        intensity = reaction.intensity,
                        subtitle = cleanAnswer.takeLast(240),
                        character = activeCharacter.name,
                        dere = activeDere()?.name.orEmpty(),
                        speaking = true,
                        showSubtitles = settings.companionSubtitles,
                    )
                } else if (companionActive && cleanAnswer.isNotBlank()) {
                    companionServer.updateReaction(
                        subtitle = cleanAnswer.takeLast(240),
                        speaking = true,
                        showSubtitles = settings.companionSubtitles,
                    )
                }

                if (assistantIdx < messages.size && messages[assistantIdx].id == assistantId) {
                    messages[assistantIdx] = messages[assistantIdx].copy(
                        thinking = parser.thinking,
                        answer = cleanAnswer,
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
                EngineBackend.CLOUD_API -> engine.generateViaCloudApi(
                    baseUrl = settings.cloudBaseUrl,
                    apiKey = settings.cloudApiKey,
                    modelId = settings.cloudModelId,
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
            val (finalClean, finalReaction) = if (companionActive) {
                CompanionToolParser.extract(parser.answer)
            } else {
                parser.answer to null
            }

            if (companionActive) {
                companionServer.updateReaction(
                    emotion = finalReaction?.emotion ?: companionEmotion,
                    motion = finalReaction?.motion ?: "idle",
                    subtitle = finalClean.take(260),
                    speaking = false,
                    showSubtitles = settings.companionSubtitles,
                )
            }

            val tokSec = result.getOrElse { err ->
                if (finalClean.isBlank() && assistantIdx < messages.size) {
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
                val resolvedAnswer = when {
                    finalClean.isNotBlank() -> finalClean
                    cur.answer.isNotBlank() -> cur.answer
                    parser.thinking.isNotBlank() -> {
                        val tail = parser.thinking.lines().map { it.trim() }.lastOrNull { it.length > 12 }.orEmpty()
                        if (tail.isNotBlank()) {
                            "$tail\n\n*(Reached token limit while thinking — switch Think OFF for instant replies or ask me to continue.)*"
                        } else {
                            "*(Finished thinking without final output — switch Think OFF for faster replies or ask me to continue.)*"
                        }
                    }
                    else -> cur.answer
                }
                messages[assistantIdx] = cur.copy(
                    thinking = parser.thinking,
                    answer = resolvedAnswer,
                    isStreaming = false,
                    isThinkingPhase = false,
                    tokensPerSec = tokSec,
                )
            }
            isGenerating = false
            saveCurrentSession()
            ramSnapshot = DeviceMonitor.readRamSnapshot()
        }
    }

    fun stopGeneration() {
        engine.stop()
        generationJob?.cancel()
        isGenerating = false
    }

    private fun buildSystemPrompt(isCompactScreen: Boolean, includeCompanionTool: Boolean): String {
        val base = when (chatMode) {
            ChatMode.CODING -> BuiltInData.codingSystemPrompt
            ChatMode.ROLEPLAY -> {
                val c = activeCharacter
                val dere = activeDere()
                val dereBlock = if (dere != null) "\nDere Archetype (${dere.name}): ${dere.promptInstruction}" else ""
                if (thinkingEnabled) {
                    "You are a master roleplay actor. Briefly plan character subtext inside <think>...</think> (2-3 sentences), then reply strictly in character with natural dialogue and *actions*.\n\nGame: ${c.game}\nCharacter: ${c.persona}$dereBlock"
                } else {
                    "You are an immersive roleplay partner. Stay strictly in character, weave natural dialogue with vivid *actions and sensory details*, and never break the fourth wall.\n\nGame: ${c.game}\nCharacter: ${c.persona}$dereBlock"
                }
            }
        }
        val userName = settings.userName.trim().ifBlank { "Traveler" }
        return buildString {
            append(base)
            append("\n\nUser Name: The user's name is \"$userName\". Always address them naturally as $userName (never call them \"Traveler\" unless their name is Traveler).")
            if (isCompactScreen) append(BuiltInData.compactScreenSuffix)
            if (includeCompanionTool) append(CompanionToolParser.toolSystemPrompt)
        }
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

    fun loadLocalModel(model: LocalModelFile, isCompactScreen: Boolean, silent: Boolean = false) {
        if (isLoadingModel) return
        isLoadingModel = true
        if (!silent) statusMessage = "Loading ${model.name}…"
        scope.launch {
            if (rootAvailable && settings.rootDropCacheOnLoad) {
                DeviceMonitor.flushCleanCaches()
            }
            val ctx = if (isCompactScreen) settings.compactContextSize else settings.contextSize
            val res = engine.loadModel(
                modelPath = model.path,
                contextSize = ctx,
                threads = settings.threads,
                useQ8Kv = settings.useQ8KvCache,
                useFlashAttn = settings.useFlashAttention,
            )
            res.onSuccess {
                loadedModelName = model.name
                prefs.lastLoadedModelPath = model.path
                if (rootAvailable && settings.rootPerfCorePinning) {
                    DeviceMonitor.pinToPerformanceCores()
                }
                if (rootAvailable && settings.rootSafeOomAdj) {
                    DeviceMonitor.applyGentleOomScore()
                }
                statusMessage = if (silent) {
                    "Restored ${model.name.removeSuffix(".gguf")}"
                } else {
                    "Loaded ${model.name.removeSuffix(".gguf")} (ctx=$ctx)"
                }
            }.onFailure { err ->
                loadedModelName = null
                if (!silent) statusMessage = err.message ?: "Failed to load model"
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
            prefs.lastLoadedModelPath = ""
            statusMessage = "Model unloaded — RAM released"
            ramSnapshot = DeviceMonitor.readRamSnapshot()
        }
    }

    fun deleteLocalModel(model: LocalModelFile) {
        if (engine.loadedModelPath == model.path) unloadModel()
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
            statusMessage = "Requesting root (su)…"
            val beforeRam = DeviceMonitor.readRamSnapshot().availableMb
            val hasRoot = DeviceMonitor.checkRootAvailable()
            rootAvailable = hasRoot
            if (!hasRoot) {
                statusMessage = "Root (su) denied — grant QinAi in Magisk / KernelSU / APatch"
                return@launch
            }
            // If user tapped Apply without toggling any switch, apply safe defaults (cache flush + OOM adj)
            val anySelected = settings.rootDropCacheOnLoad || settings.rootPerfCorePinning || settings.rootSafeOomAdj
            val drop = if (anySelected) settings.rootDropCacheOnLoad else true
            val pin = if (anySelected) settings.rootPerfCorePinning else true
            val oom = if (anySelected) settings.rootSafeOomAdj else true

            val res = DeviceMonitor.applyRootTuningBatch(
                dropCaches = drop,
                pinPerfCores = pin,
                safeOomAdj = oom,
            )
            ramSnapshot = DeviceMonitor.readRamSnapshot()
            val freed = (ramSnapshot.availableMb - beforeRam).coerceAtLeast(0L)
            statusMessage = res.fold(
                onSuccess = { notes ->
                    val ramNote = if (freed > 0L) " (+${freed} MB free)" else ""
                    if (notes.isEmpty()) "Root active$ramNote" else "${notes.joinToString(" · ")}$ramNote"
                },
                onFailure = { err -> err.message ?: "Root tuning failed" },
            )
        }
    }

    fun shutdown() {
        stopGeneration()
        companionServer.stop()
    }

    private fun resolveDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
