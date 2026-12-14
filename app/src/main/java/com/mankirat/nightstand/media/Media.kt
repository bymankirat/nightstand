package com.mankirat.nightstand.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.browse.MediaBrowser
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
    val duration: Long = 0L,
    val position: Long = 0L,
    val positionAt: Long = 0L,
    val speed: Float = 1f,
    val connected: Boolean = false,
) {
    /** Where the song is right now, in milliseconds. */
    fun positionNow(): Long {
        if (!playing || positionAt == 0L) return position
        val p = position + ((android.os.SystemClock.elapsedRealtime() - positionAt) * speed).toLong()
        return if (duration > 0) p.coerceIn(0L, duration) else p
    }
}

/**
 * Shows and controls whatever your music app is playing.
 * Two ways in: (1) with "song info" access, every playing app is visible; (2) without it,
 * Nightstand connects straight to your chosen music app's player (MediaBrowser), which most
 * music apps allow with no permission at all.
 */
class MediaHub(private val ctx: Context) {
    val state = MutableStateFlow(MediaState())
    var preferred: String = ""
        set(value) {
            val changed = field != value
            field = value
            if (changed && started) refresh()
        }

    private val msm = ctx.getSystemService(MediaSessionManager::class.java)!!
    private val comp = ComponentName(ctx, MediaListener::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var ctrl: MediaController? = null
    private var listening = false
    private var started = false
    private var browser: MediaBrowser? = null
    private var browserPkg: String? = null

    private val cb = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(s: PlaybackState?) = publish()
        override fun onMetadataChanged(m: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = refresh()
    }
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { refresh() }

    fun hasAccess(): Boolean = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun start() {
        started = true
        if (hasAccess() && !listening) {
            try {
                msm.addOnActiveSessionsChangedListener(sessions, comp, main)
                listening = true
            } catch (e: SecurityException) {
            }
        }
        refresh()
    }

    fun stop() {
        started = false
        if (listening) {
            try { msm.removeOnActiveSessionsChangedListener(sessions) } catch (e: Exception) { }
            listening = false
        }
        setCtrl(null)
        browser?.let { try { it.disconnect() } catch (e: Exception) { } }
        browser = null
        browserPkg = null
    }

    private fun setCtrl(c: MediaController?) {
        if (c?.sessionToken == ctrl?.sessionToken) return
        ctrl?.unregisterCallback(cb)
        ctrl = c
        c?.registerCallback(cb, main)
        publish()
    }

    fun refresh() {
        val list: List<MediaController> = if (hasAccess()) {
            try { msm.getActiveSessions(comp) } catch (e: SecurityException) { emptyList() }
        } else emptyList()
        fun playing(c: MediaController) = c.playbackState?.state == PlaybackState.STATE_PLAYING
        val pick = list.firstOrNull { playing(it) && it.packageName == preferred }
            ?: list.firstOrNull { playing(it) }
            ?: list.firstOrNull { it.packageName == preferred }
            ?: list.firstOrNull()
        if (pick != null) {
            setCtrl(pick)
        } else if (preferred.isNotBlank()) {
            connectBrowser(preferred)
        } else {
            setCtrl(null)
        }
        publish()
    }

    /** Connects to the music app's own player service. Needs no permission. */
    private fun connectBrowser(pkg: String) {
        if (browserPkg == pkg && browser != null) return
        browser?.let { try { it.disconnect() } catch (e: Exception) { } }
        browser = null
        browserPkg = pkg
        val svc = try {
            ctx.packageManager.queryIntentServices(Intent("android.media.browse.MediaBrowserService").setPackage(pkg), 0)
                .firstOrNull()?.serviceInfo
        } catch (e: Exception) {
            null
        } ?: return
        val b = MediaBrowser(ctx, ComponentName(svc.packageName, svc.name), object : MediaBrowser.ConnectionCallback() {
            override fun onConnected() {
                val token = browser?.sessionToken ?: return
                setCtrl(MediaController(ctx, token))
            }
            override fun onConnectionSuspended() = setCtrl(null)
            override fun onConnectionFailed() {
                browser = null
            }
        }, null)
        browser = b
        try { b.connect() } catch (e: Exception) { browser = null }
    }

    private fun publish() {
        val c = ctrl
        val md = c?.metadata
        state.value = MediaState(
            access = hasAccess() || c != null,
            title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
            artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
            art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            playing = c?.playbackState?.state == PlaybackState.STATE_PLAYING,
            pkg = c?.packageName,
            duration = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            position = c?.playbackState?.position ?: 0L,
            positionAt = c?.playbackState?.lastPositionUpdateTime ?: 0L,
            speed = c?.playbackState?.playbackSpeed ?: 1f,
            connected = c != null,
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
        main.postDelayed({ publish() }, 400)
    }

    fun seekTo(ms: Long) {
        ctrl?.transportControls?.seekTo(ms)
        main.postDelayed({ publish() }, 300)
    }

    fun next() {
        val c = ctrl
        if (c != null) c.transportControls.skipToNext() else key(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun prev() {
        val c = ctrl
        if (c != null) c.transportControls.skipToPrevious() else key(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    /** Last resort: sends the button press to whichever app played last. */
    private fun key(code: Int) {
        val am = ctx.getSystemService(AudioManager::class.java)!!
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
