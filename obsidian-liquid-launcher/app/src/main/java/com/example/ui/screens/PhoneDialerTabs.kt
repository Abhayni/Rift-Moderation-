package com.example.ui.screens

import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.ObsidianLauncherState
import com.example.telecom.CallRecordType
import com.example.telecom.DeviceCallLogEntry
import com.example.telecom.DeviceContactItem
import com.example.telecom.PhoneContactsRepository
import com.example.telecom.SimAccountOption
import com.example.telecom.VoicemailEntry
import com.example.ui.components.DialpadKeyButton
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.PhoneContactAvatar
import com.example.ui.components.PhoneDesignTokens
import com.example.ui.components.PhoneFilterChip
import com.example.ui.components.titaniumGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RecentsFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    INCOMING("Incoming"),
    OUTGOING("Outgoing")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhoneKeypadView(
    state: ObsidianLauncherState,
    dialInput: String,
    onDialInputChange: (String) -> Unit,
    contacts: List<DeviceContactItem>,
    recents: List<DeviceCallLogEntry>,
    simAccounts: List<SimAccountOption>,
    selectedSimIndex: Int,
    onSelectSimIndex: (Int) -> Unit,
    isLight: Boolean,
    reducedMotion: Boolean,
    onPlaceCall: (String) -> Unit,
    onCallVoicemail: () -> Unit,
    onAddNumber: (String) -> Unit
) {
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary
    val haptic = LocalHapticFeedback.current

    val toneGen = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 55) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { toneGen?.release() } }
    }

    fun playDigitTone(digit: String) {
        val tone = when (digit) {
            "0" -> ToneGenerator.TONE_DTMF_0
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "*" -> ToneGenerator.TONE_DTMF_S
            "#" -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        runCatching { toneGen?.startTone(tone, 90) }
    }

    val t9Matches = remember(contacts, dialInput) {
        if (dialInput.length < 2) emptyList()
        else contacts.filter { PhoneContactsRepository.matchesT9(it, dialInput) }.take(3)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 90.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val compactHeight = maxHeight < 520.dp
        val keySize = if (compactHeight) 60.dp else 72.dp
        val rowGap = if (compactHeight) 8.dp else 12.dp

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Smart T9 contact match suggestions
            if (t9Matches.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    t9Matches.forEach { match ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .titaniumGlass(RoundedCornerShape(14.dp), isLightSurface = isLight, transparency = 0.72f)
                                .clickable { onDialInputChange(match.primaryPhone) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                PhoneContactAvatar(match.name, match.photoUri, sizeDp = 28.dp, accent = accent, isLight = isLight)
                                Spacer(Modifier.width(10.dp))
                                Text(match.name, style = MaterialTheme.typography.labelLarge, color = primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                PhoneContactsRepository.formatNumberForDisplay(match.primaryPhone),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
            }

            // Formatted Number Display + Add to Contacts
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (dialInput.isEmpty()) "Enter number" else PhoneContactsRepository.formatNumberForDisplay(dialInput),
                    fontSize = when {
                        dialInput.isEmpty() -> 24.sp
                        dialInput.length > 12 -> 24.sp
                        else -> 34.sp
                    },
                    fontWeight = FontWeight.Light,
                    color = if (dialInput.isEmpty()) secondaryText else primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("dialpad_number_display")
                )
                AnimatedVisibility(visible = dialInput.isNotBlank()) {
                    TextButton(
                        onClick = { onAddNumber(dialInput) },
                        modifier = Modifier.testTag("dialpad_add_number_btn")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Contacts", color = accent, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Dual-SIM Selector Pill (only shown when >= 2 calling accounts detected)
            if (simAccounts.size >= 2) {
                val activeSim = simAccounts.getOrNull(selectedSimIndex.coerceIn(0, simAccounts.lastIndex))
                Row(
                    modifier = Modifier
                        .titaniumGlass(RoundedCornerShape(50), isLightSurface = isLight, transparency = 0.66f)
                        .clickable { onSelectSimIndex((selectedSimIndex + 1) % simAccounts.size) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("dialpad_sim_selector"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.SimCard, contentDescription = "Switch SIM", tint = accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = "SIM ${activeSim?.slotNumber ?: 1}: ${activeSim?.label ?: "Carrier"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryText
                    )
                }
            }

            // 4x3 Numeric Keypad
            val dialRows = listOf(
                listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
                listOf("*" to "", "0" to "+", "#" to "")
            )
            Column(
                modifier = Modifier.fillMaxWidth().testTag("phone_dialpad_grid"),
                verticalArrangement = Arrangement.spacedBy(rowGap)
            ) {
                dialRows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { (digit, letters) ->
                            DialpadKeyButton(
                                digit = digit,
                                letters = letters,
                                isLight = isLight,
                                reducedMotion = reducedMotion,
                                state = state,
                                sizeDp = keySize,
                                onClick = {
                                    playDigitTone(digit)
                                    onDialInputChange(dialInput + digit)
                                },
                                onLongClick = when (digit) {
                                    "0" -> { { onDialInputChange("$dialInput+") } }
                                    "1" -> onCallVoicemail
                                    else -> null
                                },
                                modifier = Modifier.testTag("dialpad_key_$digit")
                            )
                        }
                    }
                }
            }

            // Bottom Call & Backspace Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.size(54.dp))
                Box(
                    modifier = Modifier
                        .size(if (compactHeight) 62.dp else 68.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (dialInput.isNotBlank()) {
                                onPlaceCall(dialInput)
                            } else if (recents.isNotEmpty()) {
                                onDialInputChange(recents.first().number)
                            }
                        }
                        .testTag("dialpad_call_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Color.Black, modifier = Modifier.size(28.dp))
                }
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = {
                                if (dialInput.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDialInputChange(dialInput.dropLast(1))
                                }
                            },
                            onLongClick = {
                                if (dialInput.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDialInputChange("")
                                }
                            }
                        )
                        .testTag("dialpad_backspace_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete digit (long-press clears)",
                        tint = if (dialInput.isEmpty()) secondaryText.copy(alpha = 0.4f) else primaryText
                    )
                }
            }
        }
    }
}

@Composable
fun PhoneContactsView(
    contacts: List<DeviceContactItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    hasContactsPerm: Boolean,
    isLight: Boolean,
    onRequestPerms: () -> Unit,
    onCall: (String) -> Unit,
    onOpenDetails: (DeviceContactItem) -> Unit
) {
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary

    if (!hasContactsPerm) {
        PhonePermissionEmptyView(
            title = "Contacts Access Required",
            message = "Grant Contacts permission to view your address book, photos, and favorites.",
            isLight = isLight,
            onGrant = onRequestPerms
        )
        return
    }

    val filtered = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.phoneNumbers.any { n -> n.contains(searchQuery) }
        }
    }
    val grouped = remember(filtered) {
        PhoneContactsRepository.groupContactsAlphabetically(filtered)
    }

    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = secondaryText) },
            placeholder = { Text("Search ${contacts.size} contacts", color = secondaryText) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .testTag("phone_contacts_search"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = primaryText,
                unfocusedTextColor = primaryText,
                focusedBorderColor = accent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
            )
        )

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 96.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (searchQuery.isBlank()) "No contacts found on this device." else "No matches for \"$searchQuery\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                grouped.forEach { (letter, groupContacts) ->
                    item(key = "hdr_$letter") {
                        Text(
                            text = letter,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            color = accent,
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(groupContacts, key = { it.id }) { contact ->
                        PhoneContactRow(
                            contact = contact,
                            isLight = isLight,
                            onCall = { onCall(contact.primaryPhone) },
                            onDetails = { onOpenDetails(contact) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneContactRow(
    contact: DeviceContactItem,
    isLight: Boolean,
    onCall: () -> Unit,
    onDetails: () -> Unit
) {
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .titaniumGlass(RoundedCornerShape(18.dp), isLightSurface = isLight, transparency = 0.68f, borderAlpha = 0.14f)
            .clickable(onClick = onDetails)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PhoneContactAvatar(contact.name, contact.photoUri, sizeDp = 42.dp, accent = accent, isLight = isLight)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (contact.starred) {
                    Icon(Icons.Rounded.Star, contentDescription = "Favorite", tint = accent, modifier = Modifier.size(14.dp))
                }
            }
            Text(
                text = PhoneContactsRepository.formatNumberForDisplay(contact.primaryPhone),
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onCall, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Call, contentDescription = "Call ${contact.name}", tint = PhoneDesignTokens.CallEmerald)
        }
    }
}

@Composable
fun PhoneRecentsView(
    recents: List<DeviceCallLogEntry>,
    simAccounts: List<SimAccountOption>,
    hasCallLogPerm: Boolean,
    isLight: Boolean,
    onRequestPerms: () -> Unit,
    onCall: (String) -> Unit,
    onSelectEntry: (DeviceCallLogEntry) -> Unit
) {
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary

    if (!hasCallLogPerm) {
        PhonePermissionEmptyView(
            title = "Call History Permission Required",
            message = "Grant Call Log permission to view missed, incoming, and outgoing calls.",
            isLight = isLight,
            onGrant = onRequestPerms
        )
        return
    }

    var filter by remember { mutableStateOf(RecentsFilter.ALL) }
    val filtered = remember(recents, filter) {
        when (filter) {
            RecentsFilter.ALL -> recents
            RecentsFilter.MISSED -> recents.filter { it.type == CallRecordType.MISSED || it.type == CallRecordType.BLOCKED }
            RecentsFilter.INCOMING -> recents.filter { it.type == CallRecordType.INCOMING }
            RecentsFilter.OUTGOING -> recents.filter { it.type == CallRecordType.OUTGOING }
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RecentsFilter.entries.forEach { option ->
                PhoneFilterChip(
                    label = option.label,
                    selected = filter == option,
                    onClick = { filter = option },
                    isLight = isLight,
                    modifier = Modifier.testTag("recents_filter_${option.name}")
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 96.dp), contentAlignment = Alignment.Center) {
                Text("No ${filter.label.lowercase()} call entries", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { "${it.id}_${it.timestampMs}" }) { entry ->
                    val timeStr = remember(entry.timestampMs) {
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(entry.timestampMs))
                    }
                    val durationStr = remember(entry.durationSec) {
                        if (entry.durationSec > 0L) PhoneContactsRepository.formatDuration(entry.durationSec) else null
                    }
                    val simLabel = remember(entry.simAccountId, simAccounts) {
                        entry.simAccountId?.let { id ->
                            simAccounts.firstOrNull { it.id == id }?.let { "SIM ${it.slotNumber}" }
                        }
                    }
                    val icon = when (entry.type) {
                        CallRecordType.INCOMING -> Icons.Rounded.CallReceived
                        CallRecordType.OUTGOING -> Icons.Rounded.CallMade
                        CallRecordType.MISSED, CallRecordType.BLOCKED -> Icons.Rounded.CallMissed
                        CallRecordType.VOICEMAIL -> Icons.Rounded.Voicemail
                    }
                    val nameColor = if (entry.type == CallRecordType.MISSED) PhoneDesignTokens.EndCrimson else primaryText

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .titaniumGlass(RoundedCornerShape(18.dp), isLightSurface = isLight, transparency = 0.68f, borderAlpha = 0.14f)
                            .clickable { onSelectEntry(entry) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhoneContactAvatar(entry.displayName, entry.photoUri, sizeDp = 40.dp, accent = accent, isLight = isLight)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = nameColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(icon, contentDescription = entry.type.displayName, tint = if (entry.type == CallRecordType.MISSED) PhoneDesignTokens.EndCrimson else accent, modifier = Modifier.size(14.dp))
                                val meta = buildString {
                                    append(entry.type.displayName)
                                    if (durationStr != null) append(" · $durationStr")
                                    append(" · $timeStr")
                                    if (simLabel != null) append(" · $simLabel")
                                }
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { onCall(entry.number) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call back", tint = PhoneDesignTokens.CallEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneVoicemailView(
    voicemails: List<VoicemailEntry>,
    isDefaultDialer: Boolean,
    isLight: Boolean,
    onCallVoicemail: () -> Unit,
    onCallNumber: (String) -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary

    var playingId by remember { mutableStateOf<Long?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    LaunchedEffect(playingId) {
        while (playingId != null) {
            val mp = mediaPlayer
            if (mp != null && mp.isPlaying && mp.duration > 0) {
                progress = (mp.currentPosition.toFloat() / mp.duration.toFloat()).coerceIn(0f, 1f)
            }
            delay(250L)
        }
        progress = 0f
    }

    fun toggleVoicemailAudio(entry: VoicemailEntry) {
        if (playingId == entry.id) {
            runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
            mediaPlayer = null
            playingId = null
            return
        }
        val uriStr = entry.audioUri
        if (!entry.hasAudio || uriStr.isNullOrBlank()) {
            onEmitMessage("Audio unavailable locally — tap Call Voicemail to listen via carrier.")
            return
        }
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriStr))
                setOnCompletionListener {
                    playingId = null
                    progress = 0f
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            playingId = entry.id
        }.onFailure {
            playingId = null
            onEmitMessage("Unable to play voicemail audio on this carrier")
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .titaniumGlass(RoundedCornerShape(22.dp), isLightSurface = isLight, transparency = 0.72f)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Carrier Voicemail Inbox", style = MaterialTheme.typography.titleMedium, color = primaryText)
                    Text(
                        if (isDefaultDialer) "Visual Voicemail enabled when supported by your carrier"
                        else "Set Obsidian Phone as Default Dialer for Visual Voicemail sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )
                }
                Spacer(Modifier.width(10.dp))
                ObsidianActionPill(
                    label = "Call",
                    icon = Icons.Rounded.Call,
                    filledAccent = true,
                    onClick = onCallVoicemail,
                    modifier = Modifier.testTag("voicemail_call_btn")
                )
            }
        }

        if (voicemails.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 96.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Voicemail, contentDescription = null, tint = accent, modifier = Modifier.size(40.dp))
                    Text("No visual voicemails synced", style = MaterialTheme.typography.titleMedium, color = primaryText)
                    Text(
                        "Tap Call above to dial your carrier voicemail inbox directly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(voicemails, key = { it.id }) { vmEntry ->
                    val isPlaying = playingId == vmEntry.id
                    val dateStr = remember(vmEntry.timestampMs) {
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(vmEntry.timestampMs))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .titaniumGlass(RoundedCornerShape(18.dp), isLightSurface = isLight, transparency = 0.70f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vmEntry.displayName, style = MaterialTheme.typography.titleMedium, color = primaryText)
                                Text(
                                    "$dateStr · ${PhoneContactsRepository.formatDuration(vmEntry.durationSec)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryText
                                )
                            }
                            Row {
                                IconButton(onClick = { toggleVoicemailAudio(vmEntry) }) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause voicemail" else "Play voicemail",
                                        tint = if (vmEntry.hasAudio) accent else secondaryText
                                    )
                                }
                                IconButton(onClick = { onCallNumber(vmEntry.number) }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call back", tint = PhoneDesignTokens.CallEmerald)
                                }
                            }
                        }
                        if (isPlaying) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                                color = accent,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                        if (!vmEntry.transcription.isNullOrBlank()) {
                            Text(vmEntry.transcription, style = MaterialTheme.typography.bodySmall, color = secondaryText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhonePermissionEmptyView(
    title: String,
    message: String,
    isLight: Boolean,
    onGrant: () -> Unit
) {
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary
    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 96.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .titaniumGlass(RoundedCornerShape(24.dp), isLightSurface = isLight, transparency = 0.72f)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = primaryText)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
            Spacer(Modifier.height(4.dp))
            ObsidianActionPill(label = "Grant Permission", filledAccent = true, onClick = onGrant)
        }
    }
}
