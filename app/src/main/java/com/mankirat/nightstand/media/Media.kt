package com.mankirat.nightstand.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Needed only so Android lets Nightstand see which music app is playing (MediaSession).
 * It does not read, store or send your notifications.
 */
class MediaListener : NotificationListenerService()

data class MediaState(
    val access: Boolean = false,
    val title: String? = null,
    val artist: String? = null,
    val art: Bitmap? = null,
    val playing: Boolean = false,
    val pkg: String? = null,
)

/** Shows and controls whatever your music app is playing, through Android's media sessions. */
class MediaHub(private val ctx: Context) {
    val state = MutableStateFlow(MediaState())
    var preferred: String = ""

    private val msm = ctx.getSystemService(MediaSessionManager::class.java)!!
    private val comp = ComponentName(ctx, MediaListener::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var ctrl: MediaController? = null
    private var listening = false

    private val cb = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(s: PlaybackState?) = publish()
        override fun onMetadataChanged(m: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = refresh()
    }
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { refresh() }

    fun hasAccess(): Boolean = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun start() {
        if (!hasAccess()) {
            state.value = MediaState(access = false)
            return
        }
        if (!listening) {
            try {
                msm.addOnActiveSessionsChangedListener(sessions, comp, main)
                listening = true
            } catch (e: SecurityException) {
            }
        }
        refresh()
    }

    fun stop() {
        if (listening) {
            try { msm.removeOnActiveSessionsChangedListener(sessions) } catch (e: Exception) { }
            listening = false
        }
        ctrl?.unregisterCallback(cb)
        ctrl = null
    }

    fun refresh() {
        val list: List<MediaController> = try { msm.getActiveSessions(comp) } catch (e: SecurityException) { emptyList() }
        fun playing(c: MediaController) = c.playbackState?.state == PlaybackState.STATE_PLAYING
        val pick = list.firstOrNull { playing(it) && it.packageName == preferred }
            ?: list.firstOrNull { playing(it) }
            ?: list.firstOrNull { it.packageName == preferred }
            ?: list.firstOrNull()
        if (pick?.sessionToken != ctrl?.sessionToken) {
            ctrl?.unregisterCallback(cb)
            ctrl = pick
            pick?.registerCallback(cb, main)
        }
        publish()
    }

    private fun publish() {
        val c = ctrl
        val md = c?.metadata
        state.value = MediaState(
            access = hasAccess(),
            title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
            artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
            art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            playing = c?.playbackState?.state == PlaybackState.STATE_PLAYING,
            pkg = c?.packageName,
        )
    }

    fun playPause() {
        val c = ctrl
        if (c == null) {
            key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        } else if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
    }

    fun next() {
        val c = ctrl
        if (c != null) c.transportControls.skipToNext() else key(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun prev() {
        val c = ctrl
        if (c != null) c.transportControls.skipToPrevious() else key(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    /** Works even without access: sends the button press to the last music app used. */
    private fun key(code: Int) {
        val am = ctx.getSystemService(AudioManager::class.java)!!
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
