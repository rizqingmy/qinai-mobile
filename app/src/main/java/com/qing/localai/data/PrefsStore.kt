package com.qing.localai.data

import android.content.Context
import android.content.SharedPreferences
import com.qing.localai.model.EngineBackend
import com.qing.localai.model.QingSettings
import com.qing.localai.ui.theme.QinLook
import com.qing.localai.ui.theme.ThemeMode

class PrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("qinai_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): QingSettings {
        val lookName = prefs.getString(KEY_LOOK, QinLook.PAPER.name) ?: QinLook.PAPER.name
        val themeName = prefs.getString(KEY_THEME, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val backendName = prefs.getString(KEY_BACKEND, EngineBackend.ON_DEVICE_JNI.name) ?: EngineBackend.ON_DEVICE_JNI.name

        return QingSettings(
            uiLook = runCatching { QinLook.valueOf(lookName) }.getOrDefault(QinLook.PAPER),
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK),
            amoledDark = prefs.getBoolean(KEY_AMOLED, false),
            replyCards = prefs.getBoolean(KEY_REPLY_CARDS, true),
            customSpriteUri = prefs.getString(KEY_SPRITE_URI, null)?.takeIf { it.isNotBlank() },
            backend = runCatching { EngineBackend.valueOf(backendName) }.getOrDefault(EngineBackend.ON_DEVICE_JNI),
            serverUrl = prefs.getString(KEY_SERVER_URL, "http://127.0.0.1:8080") ?: "http://127.0.0.1:8080",
            contextSize = prefs.getInt(KEY_CTX, 4096),
            coverContextSize = prefs.getInt(KEY_COVER_CTX, 2048),
            threads = prefs.getInt(KEY_THREADS, 4).coerceIn(2, 6),
            useQ8KvCache = prefs.getBoolean(KEY_Q8_KV, true),
            useFlashAttention = prefs.getBoolean(KEY_FLASH_ATTN, true),
            rootPerfCorePinning = prefs.getBoolean(KEY_ROOT_PIN, false),
            rootDropCacheOnLoad = prefs.getBoolean(KEY_ROOT_DROP, false),
            rootSafeOomAdj = prefs.getBoolean(KEY_ROOT_OOM, false),
            githubToken = prefs.getString(KEY_GH_TOKEN, "") ?: "",
            otaRepo = prefs.getString(KEY_OTA_REPO, "rizqingmy/qinai-mobile") ?: "rizqingmy/qinai-mobile",
            otaAutoCheck = prefs.getBoolean(KEY_OTA_AUTO, true),
        )
    }

    fun saveSettings(s: QingSettings) {
        prefs.edit()
            .putString(KEY_LOOK, s.uiLook.name)
            .putString(KEY_THEME, s.themeMode.name)
            .putBoolean(KEY_AMOLED, s.amoledDark)
            .putBoolean(KEY_REPLY_CARDS, s.replyCards)
            .putString(KEY_SPRITE_URI, s.customSpriteUri ?: "")
            .putString(KEY_BACKEND, s.backend.name)
            .putString(KEY_SERVER_URL, s.serverUrl)
            .putInt(KEY_CTX, s.contextSize)
            .putInt(KEY_COVER_CTX, s.coverContextSize)
            .putInt(KEY_THREADS, s.threads)
            .putBoolean(KEY_Q8_KV, s.useQ8KvCache)
            .putBoolean(KEY_FLASH_ATTN, s.useFlashAttention)
            .putBoolean(KEY_ROOT_PIN, s.rootPerfCorePinning)
            .putBoolean(KEY_ROOT_DROP, s.rootDropCacheOnLoad)
            .putBoolean(KEY_ROOT_OOM, s.rootSafeOomAdj)
            .putString(KEY_GH_TOKEN, s.githubToken)
            .putString(KEY_OTA_REPO, s.otaRepo)
            .putBoolean(KEY_OTA_AUTO, s.otaAutoCheck)
            .apply()
    }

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
        const val KEY_LOOK = "ui_look"
        const val KEY_THEME = "theme_mode"
        const val KEY_AMOLED = "amoled_dark"
        const val KEY_REPLY_CARDS = "reply_cards"
        const val KEY_SPRITE_URI = "custom_sprite_uri"
        const val KEY_BACKEND = "backend"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_CTX = "ctx_size"
        const val KEY_COVER_CTX = "cover_ctx_size"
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
    }
}
