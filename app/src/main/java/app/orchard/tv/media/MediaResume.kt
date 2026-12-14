package app.orchard.tv.media

import android.content.ComponentName
import android.content.Context
import android.app.PendingIntent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Media sessions are the public Android bridge used by players to expose the currently playing
 * item. We only create a tile when a session explicitly identifies itself as video (or belongs
 * to a known video player such as SmartTube), and it provides both a title and artwork.
 */
data class MediaResumeItem(
    val key: String,
    val packageName: String,
    val title: String,
    val token: MediaSession.Token?,
    val artwork: Bitmap,
    val durationMs: Long,
    val sessionActivity: PendingIntent?,
)

object MediaResume {
    private const val VIDEO_TYPE = "android.media.metadata.MEDIA_TYPE"
    private const val VIDEO_WIDTH = "android.media.metadata.VIDEO_WIDTH"
    private const val VIDEO_HEIGHT = "android.media.metadata.VIDEO_HEIGHT"
    private const val KEEP_MS = 12L * 60L * 60L * 1000L
    private val diskWriter = Executors.newSingleThreadExecutor { task ->
        Thread(task, "MediaResume-Disk").apply { isDaemon = true }
    }
    // SmartTube releases have used more than one application id. A MediaSession from these
    // players is video playback even when the player omits Android's optional MEDIA_TYPE field.
    private val videoPlayerPackages = setOf(
        "com.teamsmart.videomanager.tv",
        "com.liskovsoft.smarttubetv.beta",
    )

    private const val PREFS = "media_resume"
    private val mainHandler = Handler(Looper.getMainLooper())
    private var restored = false
    private var restoring = false
    private var pendingRefresh: Pair<Context, ComponentName>? = null
    // Playback position is checkpointed to disk, not written on every MediaSession poll.
    private var lastPersistAt = 0L
    private const val POSITION_PERSIST_INTERVAL_MS = 30_000L
    private val lastSeen = HashMap<String, Long>()
    private val lastSeenWall = HashMap<String, Long>()
    private val lastPosition = HashMap<String, Long>()
    private val controllers = HashMap<String, MediaController>()

    var items by mutableStateOf<List<MediaResumeItem>>(emptyList())
        private set

    /** Restore cached video tiles without making the Home or notification-listener main thread decode images. */
    fun restore(context: Context) {
        if (restored || restoring) return
        restoring = true
        val app = context.applicationContext
        diskWriter.execute {
            val now = SystemClock.elapsedRealtime()
            val wallNow = System.currentTimeMillis()
            val restoredSeen = HashMap<String, Long>()
            val restoredWall = HashMap<String, Long>()
            val restoredPosition = HashMap<String, Long>()
            val restoredItems = runCatching {
                val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                prefs.getStringSet("keys", emptySet()).orEmpty().mapNotNull { key ->
                    val id = key.hashCode().toString()
                    val savedAt = prefs.getLong("$id.updated", 0L)
                    if (savedAt <= 0L || wallNow - savedAt > KEEP_MS) return@mapNotNull null
                    val artworkFile = File(app.filesDir, "media-resume-$id.jpg")
                    val bitmap = BitmapFactory.decodeFile(artworkFile.absolutePath) ?: return@mapNotNull null
                    val packageName = prefs.getString("$id.package", null) ?: return@mapNotNull null
                    val title = prefs.getString("$id.title", null) ?: return@mapNotNull null
                    val duration = prefs.getLong("$id.duration", 0L)
                    restoredSeen[key] = now
                    restoredWall[key] = savedAt
                    restoredPosition[key] = prefs.getLong("$id.position", 0L)
                    MediaResumeItem(key, packageName, title, null, bitmap, duration, null)
                }
            }.getOrDefault(emptyList())

            mainHandler.post {
                lastSeen.putAll(restoredSeen)
                lastSeenWall.putAll(restoredWall)
                lastPosition.putAll(restoredPosition)
                items = restoredItems
                restored = true
                restoring = false
                pendingRefresh?.let { (pendingContext, listener) ->
                    pendingRefresh = null
                    refresh(pendingContext, listener)
                }
            }
        }
    }

    private fun persist(
        context: Context,
        current: List<MediaResumeItem>,
        positions: Map<String, Long>,
        seenWall: Map<String, Long>,
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previousKeys = prefs.getStringSet("keys", emptySet()).orEmpty().toSet()
        val currentKeys = current.mapTo(LinkedHashSet()) { it.key }
        val editor = prefs.edit().putStringSet("keys", currentKeys)
        val wallNow = System.currentTimeMillis()
        for (item in current) {
            val id = item.key.hashCode().toString()
            val artworkFile = File(context.filesDir, "media-resume-$id.jpg")
            if (!artworkFile.exists()) {
                runCatching {
                    FileOutputStream(artworkFile).use { item.artwork.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                }
            }
            editor.putString("$id.package", item.packageName)
                .putString("$id.title", item.title)
                .putLong("$id.duration", item.durationMs)
                .putLong("$id.position", positions[item.key] ?: 0L)
                .putLong("$id.updated", seenWall[item.key] ?: wallNow)
        }
        // Batch preference removals into the same commit: one disk write instead of one
        // asynchronous SharedPreferences apply per expired video tile.
        (previousKeys - currentKeys).forEach { key ->
            File(context.filesDir, "media-resume-${key.hashCode()}.jpg").delete()
            val id = key.hashCode().toString()
            editor.remove("$id.package").remove("$id.title")
                .remove("$id.duration").remove("$id.position").remove("$id.updated")
        }
        editor.apply()
    }

    /** Safe to call when notification-listener access has not been granted. */
    fun refresh(context: Context, listener: ComponentName) {
        if (!restored) {
            pendingRefresh = context.applicationContext to listener
            restore(context)
            return
        }
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return
        val active = runCatching { manager.getActiveSessions(listener) }.getOrNull() ?: return
        val now = SystemClock.elapsedRealtime()
        val wallNow = System.currentTimeMillis()
        val previous = items.associateBy { it.key }
        val found = LinkedHashMap<String, MediaResumeItem>()

        for (controller in active) {
            val metadata = controller.metadata ?: continue
            val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: continue
            val packageName = controller.packageName ?: continue
            val isVideo = metadata.getString(VIDEO_TYPE).equals("video", ignoreCase = true) ||
                metadata.getLong(VIDEO_WIDTH) > 0L || metadata.getLong(VIDEO_HEIGHT) > 0L ||
                packageName in videoPlayerPackages
            if (!isVideo) continue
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
                lastSeenWall.remove(key)
                lastPosition.remove(key)
                controllers.remove(key)
                continue
            }

            val old = previous[key]
            // A stable session usually republishes the same metadata every poll. Reuse its tile
            // and bitmap instead of decoding/scaling artwork and invalidating Home's app list.
            val unchanged = old != null && old.token == controller.sessionToken &&
                old.title == title && old.durationMs == duration &&
                old.sessionActivity == controller.sessionActivity
            val item = if (unchanged) old!! else {
                val rawArtwork = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                    ?: continue
                val artwork = Bitmap.createScaledBitmap(
                    rawArtwork,
                    minOf(rawArtwork.width, 720),
                    (rawArtwork.height.toFloat() * minOf(rawArtwork.width, 720) / rawArtwork.width).toInt().coerceAtLeast(1),
                    true,
                )
                MediaResumeItem(key, packageName, title, controller.sessionToken, artwork, duration, controller.sessionActivity)
            }
            found[key] = item
            lastSeen[key] = now
            lastSeenWall[key] = wallNow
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
                lastSeenWall.remove(item.key)
                lastPosition.remove(item.key)
                controllers.remove(item.key)
            } else if (now - (lastSeen[item.key] ?: now) < KEEP_MS) {
                found[item.key] = item
            } else {
                lastSeen.remove(item.key)
                lastSeenWall.remove(item.key)
                lastPosition.remove(item.key)
                controllers.remove(item.key)
            }
        }
        val nextItems = found.values.toList()
        val snapshotChanged = nextItems != items
        // Home only needs a new Compose state when a video tile actually changes. Position-only
        // updates stay in the small in-memory checkpoint and do not rearrange/rebuild the ribbon.
        if (snapshotChanged) items = nextItems
        if (snapshotChanged || now - lastPersistAt >= POSITION_PERSIST_INTERVAL_MS) {
            // refresh() runs on the notification listener's main thread. JPEG compression and
            // preference/file writes must not block that looper, especially on slower TV hardware.
            val positionSnapshot = lastPosition.toMap()
            val seenWallSnapshot = lastSeenWall.toMap()
            diskWriter.execute {
                runCatching { persist(context.applicationContext, nextItems, positionSnapshot, seenWallSnapshot) }
            }
            lastPersistAt = now
        }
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
