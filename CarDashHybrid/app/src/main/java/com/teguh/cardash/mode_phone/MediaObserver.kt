package com.teguh.cardash.mode_phone

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.util.Base64
import com.teguh.cardash.core.model.MediaPacket
import java.io.ByteArrayOutputStream

class MediaObserver(
    private val context: Context,
    private val onMediaChanged: (MediaPacket) -> Unit
) {
    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var lastArtKey: String = ""
    private var lastArtB64: String? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitCurrent()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            emitCurrent()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        bindController(list?.firstOrNull())
    }

    fun start() {
        try {
            val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager = mgr
            val component = ComponentName(context, DashNotifListener::class.java)
            mgr.addOnActiveSessionsChangedListener(sessionsListener, component)
            bindController(mgr.getActiveSessions(component).firstOrNull())
        } catch (_: SecurityException) {
            // Notification access not yet granted
        }
    }

    fun stop() {
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {
        }
        activeController = null
    }

    fun executeCommand(action: String) {
        val controls = activeController?.transportControls ?: return
        when (action) {
            "prev" -> controls.skipToPrevious()
            "next" -> controls.skipToNext()
            "toggle_play" -> {
                val isPlaying = activeController?.playbackState?.state == PlaybackState.STATE_PLAYING
                if (isPlaying) controls.pause() else controls.play()
            }
        }
    }

    private fun bindController(controller: MediaController?) {
        if (controller == activeController) return
        activeController?.unregisterCallback(controllerCallback)
        activeController = controller
        activeController?.registerCallback(controllerCallback)
        emitCurrent()
    }

    fun emitCurrent() {
        val c = activeController ?: return
        val meta = c.metadata
        val state = c.playbackState

        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = state?.position ?: 0L
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING

        val artKey = "$title|$artist"
        if (artKey != lastArtKey || lastArtB64 == null) {
            if (artKey != lastArtKey) {
                lastArtKey = artKey
                lastArtB64 = null
            }
            val bmp = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            if (bmp != null) {
                lastArtB64 = encodeThumbnail(bmp)
            }
        }

        if (title.isNotBlank() || artist.isNotBlank()) {
            onMediaChanged(
                MediaPacket(
                    title = title,
                    artist = artist,
                    durationMs = duration,
                    positionMs = position,
                    isPlaying = isPlaying,
                    albumArtB64 = lastArtB64
                )
            )
        }
    }

    private fun encodeThumbnail(source: Bitmap): String? {
        return try {
            val maxSize = 240
            val ratio = source.height.toFloat() / source.width.coerceAtLeast(1)
            val w = maxSize
            val h = (maxSize * ratio).toInt().coerceAtLeast(120)
            val scaled = Bitmap.createScaledBitmap(source, w, h, true)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}
