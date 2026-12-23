package com.qing.localai.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService

/**
 * Lightweight NotificationListenerService enabling QinAi to read active system MediaSessions
 * (Spotify, YouTube Music, YouTube, Apple Music, local players) for Discord-style "Listening to..." cards.
 */
class QinMediaListenerService : NotificationListenerService()

data class NowPlayingInfo(
    val title: String,
    val artist: String,
    val appName: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val artwork: Bitmap? = null,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    fun formattedPosition(): String = formatTime(positionMs)
    fun formattedDuration(): String = formatTime(durationMs)

    companion object {
        private fun formatTime(ms: Long): String {
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val h = totalSec / 3600
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
        }
    }
}

object NowPlayingMonitor {
    fun hasNotificationAccess(context: Context): Boolean = runCatching {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        enabled.contains(context.packageName, ignoreCase = true)
    }.getOrDefault(false)

    fun openNotificationAccessSettings(context: Context) {
        val opened = runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!opened) {
            runCatching {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }

    fun readNowPlaying(context: Context): NowPlayingInfo? {
        if (!hasNotificationAccess(context)) return null
        return runCatching {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                ?: return null
            val component = ComponentName(context, QinMediaListenerService::class.java)
            val controllers: List<MediaController> = manager.getActiveSessions(component)
            if (controllers.isEmpty()) return null

            // Prefer actively playing controller, otherwise first controller with metadata
            val picked = controllers.firstOrNull { c ->
                c.playbackState?.state == PlaybackState.STATE_PLAYING &&
                    !c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
            } ?: controllers.firstOrNull { c ->
                !c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
            } ?: return null

            val meta = picked.metadata ?: return null
            val title = meta.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
            if (title.isBlank()) return null

            val artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()
                ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim()
                ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim()
                ?: ""

            val duration = meta.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
            val pb = picked.playbackState
            val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
            val basePos = pb?.position?.coerceAtLeast(0L) ?: 0L
            val livePos = if (isPlaying && pb != null && pb.lastPositionUpdateTime > 0L) {
                val delta = (SystemClock.elapsedRealtime() - pb.lastPositionUpdateTime).coerceAtLeast(0L)
                (basePos + (delta * pb.playbackSpeed).toLong()).coerceIn(0L, duration.coerceAtLeast(basePos))
            } else {
                basePos
            }

            val rawArt = runCatching {
                meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            }.getOrNull()
            val art = rawArt?.let { bmp ->
                runCatching {
                    if (bmp.config == Bitmap.Config.HARDWARE) bmp.copy(Bitmap.Config.ARGB_8888, false) else bmp
                }.getOrNull()
            }

            val appName = resolveAppLabel(context, picked.packageName)

            NowPlayingInfo(
                title = title,
                artist = artist.ifBlank { appName },
                appName = appName,
                isPlaying = isPlaying,
                positionMs = livePos,
                durationMs = duration,
                artwork = art,
            )
        }.getOrNull()
    }

    private fun getActiveController(context: Context): MediaController? = runCatching {
        if (!hasNotificationAccess(context)) return null
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
        val component = ComponentName(context, QinMediaListenerService::class.java)
        val controllers = manager.getActiveSessions(component)
        controllers.firstOrNull { c ->
            c.playbackState?.state == PlaybackState.STATE_PLAYING &&
                !c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
        } ?: controllers.firstOrNull { c ->
            !c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
        }
    }.getOrNull()

    fun togglePlayPause(context: Context): Boolean = runCatching {
        val c = getActiveController(context) ?: return false
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) c.transportControls.pause() else c.transportControls.play()
        true
    }.getOrDefault(false)

    fun skipNext(context: Context): Boolean = runCatching {
        val c = getActiveController(context) ?: return false
        c.transportControls.skipToNext()
        true
    }.getOrDefault(false)

    fun skipPrevious(context: Context): Boolean = runCatching {
        val c = getActiveController(context) ?: return false
        c.transportControls.skipToPrevious()
        true
    }.getOrDefault(false)

    fun triggerCustomOrMediaKey(context: Context, actionHint: String): Boolean = runCatching {
        val c = getActiveController(context) ?: return false
        val custom = c.playbackState?.customActions?.firstOrNull { act ->
            act.action.contains(actionHint, ignoreCase = true) ||
                act.name.toString().contains(actionHint, ignoreCase = true)
        }
        if (custom != null) {
            c.transportControls.sendCustomAction(custom, null)
            true
        } else {
            false
        }
    }.getOrDefault(false)

    private fun resolveAppLabel(context: Context, packageName: String?): String {
        if (packageName.isNullOrBlank()) return "Music"
        return when {
            packageName.contains("spotify", true) -> "Spotify"
            packageName.contains("youtube.music", true) -> "YouTube Music"
            packageName.contains("youtube", true) -> "YouTube"
            packageName.contains("apple.android.music", true) -> "Apple Music"
            packageName.contains("soundcloud", true) -> "SoundCloud"
            else -> runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            }.getOrElse { packageName.substringAfterLast('.') }
        }
    }
}
