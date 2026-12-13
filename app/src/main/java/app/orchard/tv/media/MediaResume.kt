package app.orchard.tv.media

import android.content.ComponentName
import android.content.Context
import android.app.PendingIntent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Media sessions are the public Android bridge used by players to expose the currently playing
 * item. We only create a tile when a session explicitly identifies itself as video (or supplies
 * video dimensions), and it provides both a title and artwork.
 */
data class MediaResumeItem(
    val key: String,
    val packageName: String,
    val title: String,
    val token: MediaSession.Token,
    val artwork: Bitmap,
    val durationMs: Long,
    val sessionActivity: PendingIntent?,
)

object MediaResume {
    private const val VIDEO_TYPE = "android.media.metadata.MEDIA_TYPE"
    private const val VIDEO_WIDTH = "android.media.metadata.VIDEO_WIDTH"
    private const val VIDEO_HEIGHT = "android.media.metadata.VIDEO_HEIGHT"
    private const val KEEP_MS = 12L * 60L * 60L * 1000L

    private val lastSeen = HashMap<String, Long>()
    private val lastPosition = HashMap<String, Long>()
    private val controllers = HashMap<String, MediaController>()

    var items by mutableStateOf<List<MediaResumeItem>>(emptyList())
        private set

    /** Safe to call when notification-listener access has not been granted. */
    fun refresh(context: Context, listener: ComponentName) {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return
        val active = runCatching { manager.getActiveSessions(listener) }.getOrNull() ?: return
        val now = SystemClock.elapsedRealtime()
        val previous = items.associateBy { it.key }
        val found = LinkedHashMap<String, MediaResumeItem>()

        for (controller in active) {
            val metadata = controller.metadata ?: continue
            val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: continue
            val isVideo = metadata.getString(VIDEO_TYPE).equals("video", ignoreCase = true) ||
                metadata.getLong(VIDEO_WIDTH) > 0L || metadata.getLong(VIDEO_HEIGHT) > 0L
            if (!isVideo) continue

            val packageName = controller.packageName ?: continue
            val mediaId = metadata.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)?.takeIf { it.isNotBlank() } ?: title
            val key = "media:$packageName:$mediaId"
            val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
            val state = controller.playbackState
            val position = state?.position ?: 0L
            val completed = duration > 0L &&
                position >= (duration - 1_000L).coerceAtLeast(0L) &&
                state != null &&
                state.state != PlaybackState.STATE_PLAYING &&
                state.state != PlaybackState.STATE_BUFFERING
            if (completed) {
                lastSeen.remove(key)
                lastPosition.remove(key)
                controllers.remove(key)
                continue
            }

            val old = previous[key]
            val rawArtwork = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                ?: continue
            val artwork = old?.takeIf { it.token == controller.sessionToken }?.artwork
                ?: Bitmap.createScaledBitmap(rawArtwork, minOf(rawArtwork.width, 720),
                    (rawArtwork.height.toFloat() * minOf(rawArtwork.width, 720) / rawArtwork.width).toInt().coerceAtLeast(1), true)
            found[key] = MediaResumeItem(key, packageName, title, controller.sessionToken, artwork, duration, controller.sessionActivity)
            lastSeen[key] = now
            lastPosition[key] = position.coerceAtLeast(0L)
            controllers[key] = controller
        }

        // A paused player can temporarily drop out of the active-session list. Keep its last
        // known tile for a while; never interpret a vanished session as a watched video.
        for (item in items) {
            if (item.key in found) continue
            val last = lastPosition[item.key] ?: 0L
            val finishedBeforeSessionClosed = item.durationMs > 0L &&
                last >= (item.durationMs - 1_000L).coerceAtLeast(0L)
            if (finishedBeforeSessionClosed) {
                lastSeen.remove(item.key)
                lastPosition.remove(item.key)
                controllers.remove(item.key)
            } else if (now - (lastSeen[item.key] ?: now) < KEEP_MS) {
                found[item.key] = item
            } else {
                lastSeen.remove(item.key)
                lastPosition.remove(item.key)
                controllers.remove(item.key)
            }
        }
        items = found.values.toList()
    }

    /**
     * Open the exact player screen when its session provides a session activity. Returning false
     * lets the launcher fall back to the app's normal launch intent.
     */
    fun open(item: MediaResumeItem): Boolean {
        val opened = runCatching {
            item.sessionActivity?.send()
            item.sessionActivity != null
        }.getOrDefault(false)
        if (opened) resume(item)
        return opened
    }

    /** Ask the originating player to continue its existing session. */
    fun resume(item: MediaResumeItem) {
        runCatching { controllers[item.key]?.transportControls?.play() }
    }
}
