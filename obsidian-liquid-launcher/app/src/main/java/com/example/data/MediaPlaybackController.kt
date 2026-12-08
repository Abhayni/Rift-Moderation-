package com.example.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import com.example.notifications.NotificationMirrorHub
import com.example.notifications.ObsidianNotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MediaTrackState(
    val hasTrack: Boolean = false,
    val title: String = "No Media Active",
    val artist: String = "Load audio track or use system media",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val sourceUri: String? = null,
    val shuffleEnabled: Boolean = false,
    val repeatEnabled: Boolean = false,
    val isFavorite: Boolean = false,
    val isAudioActiveOnDevice: Boolean = false,
    val albumArt: Bitmap? = null,
    val sourceAppLabel: String? = null,
    val outputDeviceLabel: String = "Phone Speaker",
    val isExternalSession: Boolean = false
)

class MediaPlaybackController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent = ComponentName(context, ObsidianNotificationListenerService::class.java)

    private var mediaPlayer: MediaPlayer? = null
    private var activeExternalController: MediaController? = null
    private var tickerJob: Job? = null

    private val _trackState = MutableStateFlow(
        MediaTrackState(
            isAudioActiveOnDevice = audioManager.isMusicActive,
            outputDeviceLabel = resolveOutputDeviceLabel()
        )
    )
    val trackState: StateFlow<MediaTrackState> = _trackState.asStateFlow()

    fun refreshDeviceAudioActive() {
        syncSystemMediaSessions()
    }

    fun syncSystemMediaSessions() {
        val outputLabel = resolveOutputDeviceLabel()
        val localPlayer = mediaPlayer
        if (localPlayer != null && _trackState.value.hasTrack && !_trackState.value.isExternalSession) {
            _trackState.update {
                it.copy(
                    isAudioActiveOnDevice = audioManager.isMusicActive || localPlayer.isPlaying,
                    outputDeviceLabel = outputLabel
                )
            }
            return
        }

        val sessionMgr = mediaSessionManager
        if (NotificationMirrorHub.isListenerEnabled(context) && sessionMgr != null) {
            val controllers = runCatching {
                sessionMgr.getActiveSessions(listenerComponent)
            }.getOrDefault(emptyList())

            val chosen = controllers.firstOrNull { c ->
                c.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull { c ->
                c.metadata != null
            }

            if (chosen != null) {
                activeExternalController = chosen
                val meta = chosen.metadata
                val pState = chosen.playbackState
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?: resolvePackageLabel(chosen.packageName)
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: resolvePackageLabel(chosen.packageName)
                val dur = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
                val isPlaying = pState?.state == PlaybackState.STATE_PLAYING
                val pos = estimatePlaybackPosition(pState, dur)
                val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                val safeArt = rawArt?.let { downscaleArtIfNeeded(it) }

                _trackState.update { cur ->
                    cur.copy(
                        hasTrack = true,
                        title = title,
                        artist = artist,
                        isPlaying = isPlaying,
                        positionMs = pos,
                        durationMs = dur,
                        isAudioActiveOnDevice = isPlaying || audioManager.isMusicActive,
                        albumArt = safeArt ?: cur.albumArt,
                        sourceAppLabel = resolvePackageLabel(chosen.packageName),
                        outputDeviceLabel = outputLabel,
                        isExternalSession = true
                    )
                }
                return
            }
        }

        activeExternalController = null
        _trackState.update { cur ->
            if (cur.isExternalSession) {
                MediaTrackState(
                    isAudioActiveOnDevice = audioManager.isMusicActive,
                    outputDeviceLabel = outputLabel
                )
            } else {
                cur.copy(
                    isAudioActiveOnDevice = audioManager.isMusicActive,
                    outputDeviceLabel = outputLabel
                )
            }
        }
    }

    private fun estimatePlaybackPosition(state: PlaybackState?, durationMs: Long): Long {
        if (state == null) return 0L
        var pos = state.position.coerceAtLeast(0L)
        if (state.state == PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime > 0L) {
            val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
            if (elapsed > 0L) {
                pos += (elapsed * state.playbackSpeed).toLong()
            }
        }
        return if (durationMs > 0L) pos.coerceIn(0L, durationMs) else pos
    }

    private fun downscaleArtIfNeeded(bmp: Bitmap): Bitmap {
        val maxDim = 256
        if (bmp.width <= maxDim && bmp.height <= maxDim) return bmp
        val scale = maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat()
        val w = (bmp.width * scale).toInt().coerceAtLeast(1)
        val h = (bmp.height * scale).toInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(bmp, w, h, true) }.getOrDefault(bmp)
    }

    private fun resolvePackageLabel(pkg: String): String {
        return runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
    }

    fun resolveOutputDeviceLabel(): String {
        return runCatching {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val bt = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
            if (bt != null) return@runCatching bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
            val wired = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
            if (wired != null) return@runCatching "Wired Audio"
            "Phone Speaker"
        }.getOrDefault("Phone Speaker")
    }

    fun loadLocalAudioUri(uri: Uri) {
        releasePlayer()
        activeExternalController = null
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?: uri.lastPathSegment?.substringAfterLast("/") ?: "Local Audio"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: "Device Audio"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, uri)
                prepare()
                setOnCompletionListener {
                    if (_trackState.value.repeatEnabled) {
                        seekTo(0)
                        start()
                    } else {
                        _trackState.update { it.copy(isPlaying = false, positionMs = 0L) }
                    }
                }
            }
            mediaPlayer = player
            _trackState.update {
                it.copy(
                    hasTrack = true,
                    title = title,
                    artist = artist,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = player.duration.toLong().coerceAtLeast(duration),
                    sourceUri = uri.toString(),
                    isAudioActiveOnDevice = audioManager.isMusicActive,
                    albumArt = null,
                    sourceAppLabel = "Local Audio",
                    outputDeviceLabel = resolveOutputDeviceLabel(),
                    isExternalSession = false
                )
            }
            togglePlayPause()
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer
        if (player != null) {
            if (player.isPlaying) {
                player.pause()
                tickerJob?.cancel()
                _trackState.update { it.copy(isPlaying = false, positionMs = player.currentPosition.toLong()) }
            } else {
                player.start()
                startTicker()
                _trackState.update { it.copy(isPlaying = true) }
            }
            return
        }

        val ext = activeExternalController
        if (ext != null) {
            runCatching {
                if (_trackState.value.isPlaying) {
                    ext.transportControls.pause()
                    _trackState.update { it.copy(isPlaying = false) }
                } else {
                    ext.transportControls.play()
                    _trackState.update { it.copy(isPlaying = true) }
                }
            }
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            syncSystemMediaSessions()
        }
    }

    fun nextTrack() {
        val player = mediaPlayer
        if (player != null && _trackState.value.hasTrack && !_trackState.value.isExternalSession) {
            player.seekTo(0)
            _trackState.update { it.copy(positionMs = 0L) }
            return
        }
        val ext = activeExternalController
        if (ext != null) {
            runCatching { ext.transportControls.skipToNext() }
            syncSystemMediaSessions()
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun previousTrack() {
        val player = mediaPlayer
        if (player != null && _trackState.value.hasTrack && !_trackState.value.isExternalSession) {
            player.seekTo(0)
            _trackState.update { it.copy(positionMs = 0L) }
            return
        }
        val ext = activeExternalController
        if (ext != null) {
            runCatching { ext.transportControls.skipToPrevious() }
            syncSystemMediaSessions()
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun seekTo(fraction: Float) {
        val player = mediaPlayer
        if (player != null) {
            val dur = player.duration.coerceAtLeast(1)
            val target = (fraction.coerceIn(0f, 1f) * dur).toInt()
            player.seekTo(target)
            _trackState.update { it.copy(positionMs = target.toLong()) }
            return
        }
        val ext = activeExternalController
        val dur = _trackState.value.durationMs
        if (ext != null && dur > 0L) {
            val target = (fraction.coerceIn(0f, 1f) * dur).toLong()
            runCatching { ext.transportControls.seekTo(target) }
            _trackState.update { it.copy(positionMs = target) }
        }
    }

    fun toggleShuffle() {
        _trackState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun toggleRepeat() {
        _trackState.update { it.copy(repeatEnabled = !it.repeatEnabled) }
    }

    fun toggleFavorite() {
        _trackState.update { it.copy(isFavorite = !it.isFavorite) }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _trackState.update {
                        it.copy(
                            positionMs = player.currentPosition.toLong(),
                            durationMs = player.duration.toLong().coerceAtLeast(1L),
                            isAudioActiveOnDevice = true
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun sendMediaKey(keyCode: Int) {
        runCatching {
            val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
        }
    }

    fun releasePlayer() {
        tickerJob?.cancel()
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }
}
