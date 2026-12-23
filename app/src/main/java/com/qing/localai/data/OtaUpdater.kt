package com.qing.localai.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.qing.localai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface OtaState {
    data object Idle : OtaState
    data object Checking : OtaState
    data class UpToDate(val currentVersion: String) : OtaState
    data class Available(val release: GitHubRelease) : OtaState
    data class Downloading(val release: GitHubRelease, val progress: Float) : OtaState
    data class Installing(val release: GitHubRelease) : OtaState
    data class Failed(val message: String, val release: GitHubRelease? = null) : OtaState
}

/**
 * In-app OTA APK updater modeled after cl0udly-mobile's Updater.kt using GitHub Releases
 * and Android PackageInstaller sessions (supports both public & private repos via PAT).
 */
object OtaUpdater {
    val state = MutableStateFlow<OtaState>(OtaState.Idle)
    val currentVersion: String get() = BuildConfig.VERSION_NAME

    /**
     * Compares version tags such as "v1.2.0" vs "1.1.0", or "1.2.0-beta.2" vs "1.2.0-beta.1".
     * Returns > 0 if [a] is newer than [b], < 0 if older, 0 if equal.
     */
    fun compareVersions(a: String, b: String): Int {
        fun key(v: String): List<Int> {
            val regex = Regex(
                """(\d+)\.(\d+)(?:\.(\d+))?(?:[\s._-]*(alpha|beta|rc)[\s._-]*(\d+)?(?:\.(\d+))?)?""",
                RegexOption.IGNORE_CASE,
            )
            val m = regex.find(v) ?: return listOf(0, 0, 0, 0, 0, 0)
            val stage = when (m.groupValues[4].lowercase()) {
                "alpha" -> 0
                "beta" -> 1
                "rc" -> 2
                else -> 3
            }
            return listOf(
                m.groupValues[1].toInt(),
                m.groupValues[2].toInt(),
                m.groupValues[3].toIntOrNull() ?: 0,
                stage,
                m.groupValues[5].toIntOrNull() ?: 0,
                m.groupValues[6].toIntOrNull() ?: 0,
            )
        }
        val ka = key(a)
        val kb = key(b)
        for (i in ka.indices) {
            if (ka[i] != kb[i]) return ka[i].compareTo(kb[i])
        }
        return 0
    }

    fun canInstallPackages(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(ctx: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${ctx.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    }

    suspend fun checkForUpdate(repo: String, token: String?) {
        if (repo.isBlank()) {
            state.value = OtaState.Failed("Set a GitHub OTA repository (owner/repo) in Settings → GitHub.")
            return
        }
        state.value = OtaState.Checking
        val result = GitHubClient.fetchLatestRelease(repo, token)
        state.value = result.fold(
            onSuccess = { release ->
                when {
                    release == null -> OtaState.UpToDate(currentVersion)
                    compareVersions(release.tag, currentVersion) > 0 -> {
                        if (release.apkUrl.isBlank()) {
                            OtaState.Failed("Release ${release.tag} has no .apk asset attached yet.", release)
                        } else {
                            OtaState.Available(release)
                        }
                    }
                    else -> OtaState.UpToDate(currentVersion)
                }
            },
            onFailure = { err -> OtaState.Failed(err.message ?: "Unable to check GitHub releases.") },
        )
    }

    suspend fun downloadAndInstall(
        ctx: Context,
        release: GitHubRelease,
        token: String?,
    ) {
        val app = ctx.applicationContext
        if (release.apkUrl.isBlank()) {
            state.value = OtaState.Failed("No APK download URL found for ${release.tag}.", release)
            return
        }
        state.value = OtaState.Downloading(release, 0f)
        try {
            val apkFile = File(app.cacheDir, "updates/${release.tag.replace('/', '_')}.apk")
            withContext(Dispatchers.IO) {
                val updatesDir = apkFile.parentFile!!
                updatesDir.mkdirs()
                updatesDir.listFiles()?.filter { it.name != apkFile.name }?.forEach { it.delete() }
                downloadFile(release.apkUrl, apkFile, token, release.isApiAssetUrl) { done, total ->
                    val frac = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    state.value = OtaState.Downloading(release, frac)
                }
                if (release.apkSize > 0L && apkFile.length() != release.apkSize) {
                    apkFile.delete()
                    error("Download incomplete (${apkFile.length()} / ${release.apkSize} bytes). Please retry.")
                }
            }
            state.value = OtaState.Installing(release)
            withContext(Dispatchers.IO) {
                commitInstallerSession(app, apkFile)
            }
        } catch (e: Exception) {
            state.value = OtaState.Failed(e.message ?: "OTA install failed.", release)
        }
    }

    private fun downloadFile(
        urlStr: String,
        target: File,
        token: String?,
        sendAuth: Boolean,
        onProgress: (Long, Long) -> Unit,
    ) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 20000
            readTimeout = 60000
            setRequestProperty("User-Agent", "QinAi-Android")
            if (sendAuth && !token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/octet-stream")
            }
        }
        try {
            val code = conn.responseCode
            if (code in 300..399) {
                val redirectUrl = conn.getHeaderField("Location") ?: error("Empty redirect from GitHub")
                conn.disconnect()
                // Never leak Bearer token to S3/CDN signed download redirects
                downloadFile(redirectUrl, target, token = null, sendAuth = false, onProgress = onProgress)
                return
            }
            if (code !in 200..299) {
                error("Download failed (HTTP $code)")
            }
            val total = conn.contentLengthLong
            var done = 0L
            var lastTick = 0L
            conn.inputStream.use { input ->
                FileOutputStream(target).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - lastTick >= 150L) {
                            lastTick = now
                            onProgress(done, total)
                        }
                    }
                }
            }
            onProgress(done, total)
        } finally {
            conn.disconnect()
        }
    }

    private fun commitInstallerSession(ctx: Context, apk: File) {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("base.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out, 64 * 1024) }
                session.fsync(out)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val pending = PendingIntent.getBroadcast(
                ctx,
                sessionId,
                Intent(ctx, OtaInstallReceiver::class.java).setPackage(ctx.packageName),
                flags,
            )
            session.commit(pending.intentSender)
        }
    }
}

class OtaInstallReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val currentRelease = (OtaUpdater.state.value as? OtaState.Installing)?.release
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmIntent = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                ctx.startActivity(confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> {
                OtaUpdater.state.value = OtaState.UpToDate(OtaUpdater.currentVersion)
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                OtaUpdater.state.value = if (currentRelease != null) OtaState.Available(currentRelease) else OtaState.Idle
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    ?: "Android refused the update package."
                OtaUpdater.state.value = OtaState.Failed(msg, currentRelease)
            }
        }
    }
}
