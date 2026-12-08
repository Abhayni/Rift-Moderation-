package com.example.telecom

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.telecom.CallAudioState
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.ThemeDomain
import com.example.data.LauncherPreferencesRepository
import com.example.ui.components.PhoneActionCircle
import com.example.ui.components.PhoneContactAvatar
import com.example.ui.components.PhoneDesignTokens
import com.example.ui.components.rememberReducedMotion
import com.example.ui.components.titaniumGlass
import com.example.ui.theme.ObsidianLiquidTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        val prefs = LauncherPreferencesRepository(applicationContext)
        setContent {
            val launcherState by prefs.stateFlow.collectAsStateWithLifecycle(initialValue = ObsidianLauncherState())
            val callSnapshot by CallStateCoordinator.snapshot.collectAsStateWithLifecycle()
            val domainAppearance = remember(launcherState) {
                EcosystemThemeTokens.resolveAppearanceForDomain(launcherState, ThemeDomain.PHONE_UI)
            }
            LaunchedEffect(callSnapshot.hasActiveSession) {
                if (!callSnapshot.hasActiveSession) {
                    delay(350L)
                    if (!CallStateCoordinator.snapshot.value.hasActiveSession) {
                        finish()
                    }
                }
            }
            ObsidianLiquidTheme(
                appearance = domainAppearance,
                themeMode = launcherState.themeMode,
                glassMaterials = launcherState.glassMaterials,
                typographyRoles = launcherState.typographyRoles
            ) {
                InCallScreen(
                    snapshot = callSnapshot,
                    reducedMotion = rememberReducedMotion(launcherState),
                    onAnswer = { CallStateCoordinator.answerPrimary() },
                    onDecline = { msg -> CallStateCoordinator.rejectPrimary(msg) },
                    onDisconnect = { CallStateCoordinator.disconnectPrimary() },
                    onToggleMute = { CallStateCoordinator.toggleMute() },
                    onToggleHold = { CallStateCoordinator.toggleHoldPrimary() },
                    onSwap = { CallStateCoordinator.swapCalls() },
                    onSetAudioRoute = { CallStateCoordinator.setAudioRoute(it) },
                    onAddCall = { CallStateCoordinator.openAddCallDialer(this@CallActivity) },
                    onDtmf = { CallStateCoordinator.playDtmf(it) },
                    onClose = { finish() }
                )
            }
        }
    }
}

@Composable
fun InCallScreen(
    snapshot: TelecomCallSnapshot,
    reducedMotion: Boolean = false,
    onAnswer: () -> Unit,
    onDecline: (String?) -> Unit,
    onDisconnect: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleHold: () -> Unit,
    onSwap: () -> Unit,
    onSetAudioRoute: (Int) -> Unit,
    onAddCall: () -> Unit = {},
    onDtmf: (Char) -> Unit,
    onClose: () -> Unit
) {
    val call = snapshot.primaryCall
    var showKeypad by remember { mutableStateOf(false) }
    var showQuickReplies by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(call?.stage) {
        while (call?.stage == ManagedCallStage.ACTIVE || call?.stage == ManagedCallStage.HOLDING) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val statusText = remember(call, nowMs) {
        if (call == null) "Call Ended"
        else when (call.stage) {
            ManagedCallStage.RINGING -> "Incoming call"
            ManagedCallStage.DIALING -> "Calling…"
            ManagedCallStage.HOLDING -> "On Hold"
            ManagedCallStage.DISCONNECTED -> call.disconnectReason.ifBlank { "Call Ended" }
            ManagedCallStage.ACTIVE -> {
                val start = call.connectTimeMillis.takeIf { it > 0L } ?: nowMs
                val secs = ((nowMs - start) / 1000L).coerceAtLeast(0L)
                String.format(Locale.US, "%02d:%02d", secs / 60L, secs % 60L)
            }
            ManagedCallStage.NONE -> "No Active Call"
        }
    }

    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = PhoneDesignTokens.TextPrimary
    val secondaryText = PhoneDesignTokens.TextSecondary
    val isRingingOrDialing = call?.stage == ManagedCallStage.RINGING || call?.stage == ManagedCallStage.DIALING

    val bgBrush = Brush.radialGradient(
        colors = listOf(
            when (call?.stage) {
                ManagedCallStage.RINGING -> Color.White.copy(alpha = 0.08f)
                ManagedCallStage.DIALING -> Color.White.copy(alpha = 0.055f)
                ManagedCallStage.HOLDING -> Color.White.copy(alpha = 0.035f)
                else -> Color(0xFF08090B)
            },
            PhoneDesignTokens.OledCanvas
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PhoneDesignTokens.OledCanvas)
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Block: Call Waiting + Caller Identity + Subtle Outgoing/Incoming Pulse
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                snapshot.secondaryCall?.let { second ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .titaniumGlass(RoundedCornerShape(18.dp), transparency = 0.78f)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(second.displayName, style = MaterialTheme.typography.titleMedium, color = primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Call Waiting · ${second.stage.name.lowercase()}", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                        TextButton(onClick = onSwap) { Text("Swap", color = accent) }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // SIM Badge if available
                if (!call?.simLabel.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .titaniumGlass(RoundedCornerShape(50), transparency = 0.65f)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.SimCard, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                        Text(call?.simLabel.orEmpty(), style = MaterialTheme.typography.labelSmall, color = primaryText)
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // Caller Avatar with Subtle Concentric Ring Pulse (when ringing or dialing and animations active)
                Box(modifier = Modifier.size(126.dp), contentAlignment = Alignment.Center) {
                    if (isRingingOrDialing && !reducedMotion) {
                        val inf = rememberInfiniteTransition(label = "callRingPulse")
                        val ringScale by inf.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1.28f,
                            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
                            label = "ringScale"
                        )
                        val ringAlpha by inf.animateFloat(
                            initialValue = 0.36f,
                            targetValue = 0f,
                            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
                            label = "ringAlpha"
                        )
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .graphicsLayer { scaleX = ringScale; scaleY = ringScale }
                                .border(1.4.dp, accent.copy(alpha = ringAlpha), CircleShape)
                        )
                    }
                    PhoneContactAvatar(
                        name = call?.displayName ?: "?",
                        photoUri = call?.photoUri,
                        sizeDp = 92.dp,
                        accent = accent
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = call?.displayName ?: "Phone Session",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!call?.number.isNullOrBlank() && call?.number != call?.displayName) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = PhoneContactsRepository.formatNumberForDisplay(call?.number.orEmpty()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (call?.stage == ManagedCallStage.HOLDING) secondaryText else accent
                )
            }

            // Expandable In-Call DTMF Keypad
            AnimatedVisibility(visible = showKeypad && call?.stage != ManagedCallStage.RINGING) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .titaniumGlass(RoundedCornerShape(24.dp), transparency = 0.78f)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rows = listOf(
                        listOf('1', '2', '3'),
                        listOf('4', '5', '6'),
                        listOf('7', '8', '9'),
                        listOf('*', '0', '#')
                    )
                    rows.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { digit ->
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .titaniumGlass(CircleShape, transparency = 0.72f)
                                        .clickable { onDtmf(digit) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(digit.toString(), style = MaterialTheme.typography.titleLarge, color = primaryText)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Controls (Ended / Incoming / Active & Outgoing)
            if (call == null) {
                TextButton(onClick = onClose) {
                    Text("Close", color = accent)
                }
            } else if (call.stage == ManagedCallStage.RINGING) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(visible = showQuickReplies) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .titaniumGlass(RoundedCornerShape(20.dp), transparency = 0.82f)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Can't talk right now.",
                                "I'll call you back soon.",
                                "In a meeting — please message me."
                            ).forEach { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = primaryText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onDecline(msg) }
                                        .padding(vertical = 8.dp, horizontal = 10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PhoneActionCircle(
                            icon = Icons.Rounded.Message,
                            label = "Message",
                            active = showQuickReplies,
                            reducedMotion = reducedMotion,
                            onClick = { showQuickReplies = !showQuickReplies }
                        )
                        PhoneActionCircle(
                            icon = Icons.Rounded.CallEnd,
                            label = "Decline",
                            active = false,
                            reducedMotion = reducedMotion,
                            containerOverride = Color(0xFF101113),
                            onClick = { onDecline(null) }
                        )
                    }

                    SlideToAnswerPill(onSlideComplete = onAnswer)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        PhoneActionCircle(
                            icon = if (snapshot.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            label = if (snapshot.isMuted) "Unmute" else "Mute",
                            active = snapshot.isMuted,
                            reducedMotion = reducedMotion,
                            onClick = onToggleMute
                        )
                        PhoneActionCircle(
                            icon = Icons.Rounded.Dialpad,
                            label = "Keypad",
                            active = showKeypad,
                            reducedMotion = reducedMotion,
                            onClick = { showKeypad = !showKeypad }
                        )
                        val isSpeaker = snapshot.audioRoute == CallAudioState.ROUTE_SPEAKER
                        PhoneActionCircle(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = "Speaker",
                            active = isSpeaker,
                            reducedMotion = reducedMotion,
                            onClick = {
                                onSetAudioRoute(
                                    if (isSpeaker) CallAudioState.ROUTE_EARPIECE else CallAudioState.ROUTE_SPEAKER
                                )
                            }
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        PhoneActionCircle(
                            icon = Icons.Rounded.AddIcCall,
                            label = "Add call",
                            active = false,
                            reducedMotion = reducedMotion,
                            onClick = onAddCall
                        )
                        val holdAvailable = call.canHold || call.stage == ManagedCallStage.HOLDING
                        PhoneActionCircle(
                            icon = Icons.Rounded.Pause,
                            label = if (call.stage == ManagedCallStage.HOLDING) "Resume" else "Hold",
                            active = call.stage == ManagedCallStage.HOLDING,
                            enabled = holdAvailable,
                            reducedMotion = reducedMotion,
                            onClick = onToggleHold
                        )
                        if (snapshot.secondaryCall != null) {
                            PhoneActionCircle(
                                icon = Icons.Rounded.SwapCalls,
                                label = "Swap",
                                active = true,
                                reducedMotion = reducedMotion,
                                onClick = onSwap
                            )
                        } else {
                            val btSupported = (snapshot.supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH) != 0
                            PhoneActionCircle(
                                icon = Icons.Rounded.BluetoothAudio,
                                label = "Bluetooth",
                                active = snapshot.audioRoute == CallAudioState.ROUTE_BLUETOOTH,
                                enabled = btSupported,
                                reducedMotion = reducedMotion,
                                onClick = {
                                    onSetAudioRoute(
                                        if (snapshot.audioRoute == CallAudioState.ROUTE_BLUETOOTH)
                                            CallAudioState.ROUTE_EARPIECE
                                        else CallAudioState.ROUTE_BLUETOOTH
                                    )
                                }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF101113))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable(onClick = onDisconnect)
                            .testTag("incall_end_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.CallEnd,
                            contentDescription = if (call.stage == ManagedCallStage.DIALING) "Cancel Call" else "End Call",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideToAnswerPill(onSlideComplete: () -> Unit) {
    val density = LocalDensity.current
    var dragX by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .titaniumGlass(RoundedCornerShape(34.dp), transparency = 0.78f, borderAlpha = 0.24f)
            .padding(4.dp)
            .testTag("slide_to_answer_pill")
    ) {
        val maxSlidePx = with(density) { (maxWidth - 68.dp).toPx().coerceAtLeast(100f) }
        Text(
            text = "Slide to answer",
            style = MaterialTheme.typography.titleMedium,
            color = PhoneDesignTokens.TextPrimary.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.Center)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(dragX.roundToInt(), 0) }
                .size(60.dp)
                .clip(CircleShape)
                .background(Color.White)
                .pointerInput(maxSlidePx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragX >= maxSlidePx * 0.72f) {
                                onSlideComplete()
                            } else {
                                dragX = 0f
                            }
                        },
                        onDragCancel = { dragX = 0f },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragX = (dragX + amount).coerceIn(0f, maxSlidePx)
                        }
                    )
                }
                .clickable(onClick = onSlideComplete),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.PhoneInTalk, contentDescription = "Answer Call", tint = Color.Black, modifier = Modifier.size(28.dp))
        }
    }
}
