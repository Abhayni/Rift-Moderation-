package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.MusicPlayerConfig
import com.example.core.model.ObsidianLauncherState
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.theme.toComposeColor
import java.util.Locale
import kotlin.math.sin

@Composable
fun MusicPlayerScreen(
    state: ObsidianLauncherState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onLoadLocalAudio: (android.net.Uri) -> Unit,
    onUpdateConfig: ((MusicPlayerConfig) -> MusicPlayerConfig) -> Unit,
    onBack: () -> Unit
) {
    val cfg = state.musicPlayer
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()
    var showVolumeSlider by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onLoadLocalAudio(uri)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "visualizer")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF08090B),
                        a.backgroundColorHex.toComposeColor(),
                        Color(0xFF000000)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("music_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = primaryText)
                }
                Text(
                    text = if (cfg.compactMiniMode) "Mini Player" else "Obsidian Audio",
                    style = MaterialTheme.typography.labelLarge,
                    color = secondaryText,
                    modifier = Modifier.clickable { onUpdateConfig { it.copy(compactMiniMode = !it.compactMiniMode) } }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showVolumeSlider = !showVolumeSlider }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "System Volume",
                            tint = if (showVolumeSlider) accent else secondaryText
                        )
                    }
                    IconButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier.testTag("music_pick_audio_btn")
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = "Load Audio File", tint = accent)
                    }
                }
            }

            // Dark Moon Artwork matching reference image #9
            if (!cfg.compactMiniMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(cfg.albumArtRadiusDp.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(cfg.albumArtRadiusDp.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wall_moon_peaks),
                        contentDescription = "Track Artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Track Info & Load Audio CTA when no track loaded
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = mediaState.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (mediaState.hasTrack) mediaState.artist else if (mediaState.isAudioActiveOnDevice) "External device audio playing" else "Select a local audio file to play",
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!mediaState.hasTrack) {
                    Spacer(Modifier.height(8.dp))
                    ObsidianActionPill(
                        label = "Load Audio Track",
                        icon = Icons.Rounded.AudioFile,
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier.testTag("music_load_cta")
                    )
                }
            }

            // Progress Bar + Timestamps matching reference image #9
            Column(modifier = Modifier.fillMaxWidth()) {
                val fraction = if (mediaState.durationMs > 0L) (mediaState.positionMs.toFloat() / mediaState.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                Slider(
                    value = fraction,
                    onValueChange = onSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = primaryText,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMs(mediaState.positionMs), style = MaterialTheme.typography.labelSmall, color = secondaryText)
                    Text(formatMs(mediaState.durationMs), style = MaterialTheme.typography.labelSmall, color = secondaryText)
                }
            }

            // Transport Controls matching reference image #9
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevTrack, modifier = Modifier.size(52.dp).testTag("music_prev_btn")) {
                    Icon(Icons.Rounded.FastRewind, contentDescription = "Previous", tint = primaryText, modifier = Modifier.size(30.dp))
                }
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF101113))
                        .border(1.2.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("music_play_pause_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mediaState.isPlaying || mediaState.isAudioActiveOnDevice) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = primaryText,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onNextTrack, modifier = Modifier.size(52.dp).testTag("music_next_btn")) {
                    Icon(Icons.Rounded.FastForward, contentDescription = "Next", tint = primaryText, modifier = Modifier.size(30.dp))
                }
            }

            // Monochrome Waveform Visualizer matching reference image #9
            if (cfg.showVisualizer) {
                val activePlayback = mediaState.isPlaying || mediaState.isAudioActiveOnDevice
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val count = cfg.visualizerBarCount.coerceIn(16, 40)
                    val gap = size.width / count.toFloat()
                    val centerY = size.height / 2f
                    for (i in 0 until count) {
                        val normDist = 1f - kotlin.math.abs((i - count / 2f) / (count / 2f))
                        val amp = if (activePlayback) {
                            (0.22f + 0.72f * kotlin.math.abs(sin(wavePhase + i * 0.45f))) * (0.35f + 0.65f * normDist)
                        } else {
                            0.14f + 0.24f * normDist
                        }
                        val barH = (size.height * amp).coerceAtLeast(6f)
                        val x = i * gap + gap / 2f
                        drawLine(
                            color = primaryText.copy(alpha = if (activePlayback) 0.88f else 0.42f),
                            start = Offset(x, centerY - barH / 2f),
                            end = Offset(x, centerY + barH / 2f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Optional System Media Volume Slider + Clean 4-Icon Row matching reference image #9
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showVolumeSlider) {
                    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadiusOverride = 50f, contentPadding = 10.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "System Volume", tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Slider(
                                value = telemetry.mediaVolumePercent,
                                onValueChange = onSetVolume,
                                modifier = Modifier.weight(1f).height(24.dp),
                                colors = SliderDefaults.colors(thumbColor = primaryText, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.14f))
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (mediaState.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (mediaState.isFavorite) accent else secondaryText
                        )
                    }
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (mediaState.shuffleEnabled) accent else secondaryText
                        )
                    }
                    IconButton(onClick = onToggleRepeat) {
                        Icon(
                            Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (mediaState.repeatEnabled) accent else secondaryText
                        )
                    }
                    IconButton(onClick = { onUpdateConfig { it.copy(showVisualizer = !it.showVisualizer) } }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Toggle Visualizer",
                            tint = if (cfg.showVisualizer) accent else secondaryText
                        )
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
