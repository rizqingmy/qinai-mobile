package com.qing.localai.data

import android.content.Context
import android.content.SharedPreferences
import com.qing.localai.model.EngineBackend
import com.qing.localai.model.QingSettings
import com.qing.localai.ui.theme.PixelSkyMode
import com.qing.localai.ui.theme.QinLook
import com.qing.localai.ui.theme.ThemeMode

class PrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("qinai_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): QingSettings {
        val lookName = prefs.getString(KEY_LOOK, QinLook.COLOROS_GLASS.name) ?: QinLook.COLOROS_GLASS.name
        val skyModeName = prefs.getString(KEY_PIXEL_SKY_MODE, PixelSkyMode.AUTO_LIVE.name) ?: PixelSkyMode.AUTO_LIVE.name
        val themeName = prefs.getString(KEY_THEME, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val backendName = prefs.getString(KEY_BACKEND, EngineBackend.ON_DEVICE_JNI.name) ?: EngineBackend.ON_DEVICE_JNI.name

        return QingSettings(
            userName = prefs.getString(KEY_USER_NAME, "Traveler")?.takeIf { it.isNotBlank() } ?: "Traveler",
            userStatus = prefs.getString(KEY_USER_STATUS, "Online · Ready to chat") ?: "Online · Ready to chat",
            customAvatarUri = prefs.getString(KEY_AVATAR_URI, null)?.takeIf { it.isNotBlank() },
            settingsGridView = prefs.getBoolean(KEY_SETTINGS_GRID, true),
            remoteServerUrl = prefs.getString(KEY_REMOTE_URL, "") ?: "",
            remoteAuthToken = prefs.getString(KEY_REMOTE_TOKEN, "") ?: "",
            uiLook = runCatching { QinLook.valueOf(lookName) }.getOrDefault(QinLook.COLOROS_GLASS),
            pixelSkyMode = runCatching { PixelSkyMode.valueOf(skyModeName) }.getOrDefault(PixelSkyMode.AUTO_LIVE),
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK),
            amoledDark = prefs.getBoolean(KEY_AMOLED, false),
            powerSavingMode = prefs.getBoolean(KEY_POWER_SAVING, false),
            replyCards = prefs.getBoolean(KEY_REPLY_CARDS, true),
            customSpriteUri = prefs.getString(KEY_SPRITE_URI, null)?.takeIf { it.isNotBlank() },
            customThemeJson = prefs.getString(KEY_CUSTOM_THEME, null)?.takeIf { it.isNotBlank() },
            selectedDereId = prefs.getString(KEY_DERE_ID, "none") ?: "none",
            backend = runCatching { EngineBackend.valueOf(backendName) }.getOrDefault(EngineBackend.ON_DEVICE_JNI),
            serverUrl = prefs.getString(KEY_SERVER_URL, "http://127.0.0.1:8080") ?: "http://127.0.0.1:8080",
            cloudBaseUrl = prefs.getString(KEY_CLOUD_URL, "https://openrouter.ai/api/v1") ?: "https://openrouter.ai/api/v1",
            cloudApiKey = prefs.getString(KEY_CLOUD_KEY, "") ?: "",
            cloudModelId = prefs.getString(KEY_CLOUD_MODEL, "deepseek/deepseek-chat") ?: "deepseek/deepseek-chat",
            contextSize = prefs.getInt(KEY_CTX, 4096),
            compactContextSize = prefs.getInt(KEY_COMPACT_CTX, 2048),
            threads = prefs.getInt(KEY_THREADS, 4).coerceIn(2, 6),
            useQ8KvCache = prefs.getBoolean(KEY_Q8_KV, true),
            useFlashAttention = prefs.getBoolean(KEY_FLASH_ATTN, true),
            rootPerfCorePinning = prefs.getBoolean(KEY_ROOT_PIN, false),
            rootDropCacheOnLoad = prefs.getBoolean(KEY_ROOT_DROP, false),
            rootSafeOomAdj = prefs.getBoolean(KEY_ROOT_OOM, false),
            githubToken = prefs.getString(KEY_GH_TOKEN, "") ?: "",
            otaRepo = prefs.getString(KEY_OTA_REPO, "rizqingmy/qinai-mobile") ?: "rizqingmy/qinai-mobile",
            otaAutoCheck = prefs.getBoolean(KEY_OTA_AUTO, true),
            companionPort = prefs.getInt(KEY_COMP_PORT, 8765),
            companionSubtitles = prefs.getBoolean(KEY_COMP_SUBS, true),
            companionToolCalling = prefs.getBoolean(KEY_COMP_TOOL, true),
            companionModelPath = prefs.getString(KEY_COMP_MODEL, null)?.takeIf { it.isNotBlank() },
        )
    }

    fun saveSettings(s: QingSettings) {
        prefs.edit()
            .putString(KEY_USER_NAME, s.userName)
            .putString(KEY_USER_STATUS, s.userStatus)
            .putString(KEY_AVATAR_URI, s.customAvatarUri ?: "")
            .putBoolean(KEY_SETTINGS_GRID, s.settingsGridView)
            .putString(KEY_REMOTE_URL, s.remoteServerUrl)
            .putString(KEY_REMOTE_TOKEN, s.remoteAuthToken)
            .putString(KEY_LOOK, s.uiLook.name)
            .putString(KEY_PIXEL_SKY_MODE, s.pixelSkyMode.name)
            .putString(KEY_THEME, s.themeMode.name)
            .putBoolean(KEY_AMOLED, s.amoledDark)
            .putBoolean(KEY_POWER_SAVING, s.powerSavingMode)
            .putBoolean(KEY_REPLY_CARDS, s.replyCards)
            .putString(KEY_SPRITE_URI, s.customSpriteUri ?: "")
            .putString(KEY_CUSTOM_THEME, s.customThemeJson ?: "")
            .putString(KEY_DERE_ID, s.selectedDereId)
            .putString(KEY_BACKEND, s.backend.name)
            .putString(KEY_SERVER_URL, s.serverUrl)
            .putString(KEY_CLOUD_URL, s.cloudBaseUrl)
            .putString(KEY_CLOUD_KEY, s.cloudApiKey)
            .putString(KEY_CLOUD_MODEL, s.cloudModelId)
            .putInt(KEY_CTX, s.contextSize)
            .putInt(KEY_COMPACT_CTX, s.compactContextSize)
            .putInt(KEY_THREADS, s.threads)
            .putBoolean(KEY_Q8_KV, s.useQ8KvCache)
            .putBoolean(KEY_FLASH_ATTN, s.useFlashAttention)
            .putBoolean(KEY_ROOT_PIN, s.rootPerfCorePinning)
            .putBoolean(KEY_ROOT_DROP, s.rootDropCacheOnLoad)
            .putBoolean(KEY_ROOT_OOM, s.rootSafeOomAdj)
            .putString(KEY_GH_TOKEN, s.githubToken)
            .putString(KEY_OTA_REPO, s.otaRepo)
            .putBoolean(KEY_OTA_AUTO, s.otaAutoCheck)
            .putInt(KEY_COMP_PORT, s.companionPort)
            .putBoolean(KEY_COMP_SUBS, s.companionSubtitles)
            .putBoolean(KEY_COMP_TOOL, s.companionToolCalling)
            .putString(KEY_COMP_MODEL, s.companionModelPath ?: "")
            .apply()
    }

    var lastLoadedModelPath: String
        get() = prefs.getString(KEY_LAST_MODEL_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_MODEL_PATH, value).apply()

    var githubLogin: String
        get() = prefs.getString(KEY_GH_LOGIN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GH_LOGIN, value).apply()

    var githubName: String
        get() = prefs.getString(KEY_GH_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GH_NAME, value).apply()

    var githubPublicRepos: Int
        get() = prefs.getInt(KEY_GH_REPOS, 0)
        set(value) = prefs.edit().putInt(KEY_GH_REPOS, value).apply()

    var otaLastCheckedMs: Long
        get() = prefs.getLong(KEY_OTA_CHECKED_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_OTA_CHECKED_MS, value).apply()

    fun clearGitHubProfile() {
        prefs.edit()
            .remove(KEY_GH_TOKEN)
            .remove(KEY_GH_LOGIN)
            .remove(KEY_GH_NAME)
            .remove(KEY_GH_REPOS)
            .apply()
    }

    private companion object {
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_STATUS = "user_status"
        const val KEY_AVATAR_URI = "custom_avatar_uri"
        const val KEY_SETTINGS_GRID = "settings_grid_view"
        const val KEY_REMOTE_URL = "remote_server_url"
        const val KEY_REMOTE_TOKEN = "remote_auth_token"
        const val KEY_LOOK = "ui_look"
        const val KEY_PIXEL_SKY_MODE = "pixel_sky_mode"
        const val KEY_LAST_MODEL_PATH = "last_loaded_model_path"
        const val KEY_THEME = "theme_mode"
        const val KEY_AMOLED = "amoled_dark"
        const val KEY_POWER_SAVING = "power_saving"
        const val KEY_REPLY_CARDS = "reply_cards"
        const val KEY_SPRITE_URI = "custom_sprite_uri"
        const val KEY_CUSTOM_THEME = "custom_theme_json"
        const val KEY_DERE_ID = "selected_dere_id"
        const val KEY_BACKEND = "backend"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_CLOUD_URL = "cloud_base_url"
        const val KEY_CLOUD_KEY = "cloud_api_key"
        const val KEY_CLOUD_MODEL = "cloud_model_id"
        const val KEY_CTX = "ctx_size"
        const val KEY_COMPACT_CTX = "cover_ctx_size"
        const val KEY_THREADS = "threads"
        const val KEY_Q8_KV = "q8_kv"
        const val KEY_FLASH_ATTN = "flash_attn"
        const val KEY_ROOT_PIN = "root_pin"
        const val KEY_ROOT_DROP = "root_drop"
        const val KEY_ROOT_OOM = "root_oom"
        const val KEY_GH_TOKEN = "gh_token"
        const val KEY_GH_LOGIN = "gh_login"
        const val KEY_GH_NAME = "gh_name"
        const val KEY_GH_REPOS = "gh_repos"
        const val KEY_OTA_REPO = "ota_repo"
        const val KEY_OTA_AUTO = "ota_auto"
        const val KEY_OTA_CHECKED_MS = "ota_checked_ms"
        const val KEY_COMP_PORT = "comp_port"
        const val KEY_COMP_SUBS = "comp_subs"
        const val KEY_COMP_TOOL = "comp_tool"
        const val KEY_COMP_MODEL = "comp_model"
    }
}
