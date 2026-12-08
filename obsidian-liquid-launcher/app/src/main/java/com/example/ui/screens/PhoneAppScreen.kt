package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.ThemeDomain
import com.example.telecom.CallActivity
import com.example.telecom.DeviceCallLogEntry
import com.example.telecom.DeviceContactItem
import com.example.telecom.PhoneContactsRepository
import com.example.telecom.SimAccountOption
import com.example.telecom.TelecomCallSnapshot
import com.example.telecom.VoicemailEntry
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.PhoneContactAvatar
import com.example.ui.components.PhoneDesignTokens
import com.example.ui.components.PhoneFloatingGlassNavBar
import com.example.ui.components.PhoneNavTabItem
import com.example.ui.components.rememberReducedMotion
import com.example.ui.components.titaniumGlass
import com.example.ui.theme.toComposeColor
import kotlinx.coroutines.launch

private enum class PhoneTab(val label: String) {
    FAVORITES("Favorites"),
    RECENTS("Recents"),
    CONTACTS("Contacts"),
    KEYPAD("Keypad"),
    VOICEMAIL("Voicemail")
}

@Composable
fun PhoneAppScreen(
    state: ObsidianLauncherState,
    phoneRepo: PhoneContactsRepository,
    callSnapshot: TelecomCallSnapshot,
    initialDialNumber: String = "",
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val domainAppearance = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.PHONE_UI)
    }
    val bgHex = domainAppearance.backgroundColorHex.toComposeColor()
    val isLight = remember(bgHex) {
        (0.299f * bgHex.red + 0.587f * bgHex.green + 0.114f * bgHex.blue) > 0.55f
    }
    val reducedMotion = rememberReducedMotion(state)
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(initialDialNumber) { mutableStateOf(PhoneTab.KEYPAD) }
    var dialInput by remember(initialDialNumber) { mutableStateOf(initialDialNumber) }
    var contactSearch by remember { mutableStateOf("") }

    var isDefaultDialer by remember { mutableStateOf(phoneRepo.isDefaultDialer()) }
    var hasContactsPerm by remember { mutableStateOf(phoneRepo.hasContactsPermission()) }
    var hasWriteContactsPerm by remember { mutableStateOf(phoneRepo.hasWriteContactsPermission()) }
    var hasCallLogPerm by remember { mutableStateOf(phoneRepo.hasCallLogPermission()) }
    var hasCallPerm by remember { mutableStateOf(phoneRepo.hasCallPhonePermission()) }
    var hasPhoneStatePerm by remember { mutableStateOf(phoneRepo.hasPhoneStatePermission()) }
    var hasPostNotificationsPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var contacts by remember { mutableStateOf<List<DeviceContactItem>>(emptyList()) }
    var recents by remember { mutableStateOf<List<DeviceCallLogEntry>>(emptyList()) }
    var voicemails by remember { mutableStateOf<List<VoicemailEntry>>(emptyList()) }
    var simAccounts by remember { mutableStateOf<List<SimAccountOption>>(emptyList()) }
    var selectedSimIndex by remember { mutableIntStateOf(0) }

    var selectedContact by remember { mutableStateOf<DeviceContactItem?>(null) }
    var selectedRecent by remember { mutableStateOf<DeviceCallLogEntry?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultDialer = phoneRepo.isDefaultDialer()
        reloadNonce++
        onEmitMessage(if (isDefaultDialer) "Obsidian Phone is now your default dialer" else "Default dialer unchanged")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasContactsPerm = phoneRepo.hasContactsPermission()
        hasWriteContactsPerm = phoneRepo.hasWriteContactsPermission()
        hasCallLogPerm = phoneRepo.hasCallLogPermission()
        hasCallPerm = phoneRepo.hasCallPhonePermission()
        hasPhoneStatePerm = phoneRepo.hasPhoneStatePermission()
        hasPostNotificationsPerm =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        reloadNonce++
    }

    fun requestAllPhonePermissions() {
        val permissions = mutableListOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE
        )
        if (isDefaultDialer &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPostNotificationsPerm
        ) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    LaunchedEffect(hasContactsPerm, hasCallLogPerm, hasPhoneStatePerm, isDefaultDialer, reloadNonce) {
        contacts = phoneRepo.loadContacts()
        recents = phoneRepo.loadRecentCalls()
        simAccounts = phoneRepo.loadSimAccounts()
        voicemails = phoneRepo.loadVoicemails(recents)
        // Refresh open contact sheet if needed
        selectedContact?.let { cur ->
            selectedContact = contacts.firstOrNull { it.id == cur.id } ?: cur
        }
    }

    val activeSimHandle = remember(simAccounts, selectedSimIndex) {
        simAccounts.getOrNull(selectedSimIndex.coerceIn(0, (simAccounts.size - 1).coerceAtLeast(0)))?.handle
    }

    fun placeCallWithSelectedSim(number: String) {
        phoneRepo.placeCall(number, activeSimHandle).onFailure {
            onEmitMessage(it.message ?: "Unable to place call")
        }
    }

    val rootBgBrush = Brush.verticalGradient(
        listOf(PhoneDesignTokens.OledElevated, PhoneDesignTokens.OledCanvas, PhoneDesignTokens.OledCanvas)
    )

    val navTabs = remember {
        listOf(
            PhoneNavTabItem(PhoneTab.FAVORITES.name, PhoneTab.FAVORITES.label, Icons.Rounded.Star, "phone_tab_${PhoneTab.FAVORITES.name}"),
            PhoneNavTabItem(PhoneTab.RECENTS.name, PhoneTab.RECENTS.label, Icons.Rounded.History, "phone_tab_${PhoneTab.RECENTS.name}"),
            PhoneNavTabItem(PhoneTab.CONTACTS.name, PhoneTab.CONTACTS.label, Icons.Rounded.Person, "phone_tab_${PhoneTab.CONTACTS.name}"),
            PhoneNavTabItem(PhoneTab.KEYPAD.name, PhoneTab.KEYPAD.label, Icons.Rounded.Dialpad, "phone_tab_${PhoneTab.KEYPAD.name}"),
            PhoneNavTabItem(PhoneTab.VOICEMAIL.name, PhoneTab.VOICEMAIL.label, Icons.Rounded.Voicemail, "phone_tab_${PhoneTab.VOICEMAIL.name}")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Refined OLED Titanium Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("header_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = primaryText)
                    }
                    Column {
                        Text("Phone", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = primaryText)
                        Text(
                            text = if (isDefaultDialer) "Default Dialer · ROLE_DIALER" else "Companion Dialer",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDefaultDialer) accent else secondaryText
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { activeTab = PhoneTab.CONTACTS },
                        modifier = Modifier.size(48.dp).testTag("phone_header_search_btn")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search contacts", tint = primaryText)
                    }
                    IconButton(
                        onClick = { phoneRepo.openCreateContact(dialInput) },
                        modifier = Modifier.size(48.dp).testTag("phone_header_add_contact_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Contact", tint = accent)
                    }
                }
            }

            // Active Telecom Call Return Pill
            if (callSnapshot.hasActiveSession) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                        .titaniumGlass(
                            shape = RoundedCornerShape(18.dp),
                            isLightSurface = false,
                            transparency = 0.88f,
                            tintOverride = Color(0xFF101113)
                        )
                        .clickable { context.startActivity(Intent(context, CallActivity::class.java)) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Ongoing call · ${callSnapshot.primaryCall?.displayName.orEmpty()} (Tap to open)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.Call, contentDescription = "Return to Call", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            // Setup & Permission Banner (only shown when role or required permissions are missing)
            if (!isDefaultDialer || !hasContactsPerm || !hasCallLogPerm || !hasCallPerm ||
                (isDefaultDialer && !hasPostNotificationsPerm)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                        .titaniumGlass(RoundedCornerShape(20.dp), isLightSurface = isLight, transparency = 0.74f)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "System Dialer & Contacts Integration",
                        style = MaterialTheme.typography.titleSmall,
                        color = accent
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isDefaultDialer) {
                            ObsidianActionPill(
                                label = "Set Default Phone",
                                filledAccent = true,
                                onClick = {
                                    val intent = phoneRepo.createRequestDefaultDialerIntent()
                                    if (intent != null) roleLauncher.launch(intent)
                                    else onEmitMessage("RoleManager dialer request unavailable on this device")
                                },
                                modifier = Modifier.weight(1f).testTag("phone_set_default_btn")
                            )
                        }
                        if (!hasContactsPerm || !hasCallLogPerm || !hasCallPerm ||
                            (isDefaultDialer && !hasPostNotificationsPerm)
                        ) {
                            ObsidianActionPill(
                                label = "Grant Permissions",
                                onClick = ::requestAllPhonePermissions,
                                modifier = Modifier.weight(1f).testTag("phone_grant_perms_btn")
                            )
                        }
                    }
                }
            }

            // Animated Tab Content
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "phoneTabTransition"
                ) { tab ->
                    when (tab) {
                        PhoneTab.FAVORITES -> {
                            val favs = remember(contacts) { contacts.filter { it.starred } }
                            if (!hasContactsPerm) {
                                PhonePermissionEmptyView(
                                    title = "Favorites Unavailable",
                                    message = "Grant Contacts permission to access your starred contacts.",
                                    isLight = isLight,
                                    onGrant = ::requestAllPhonePermissions
                                )
                            } else if (favs.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(24.dp).padding(bottom = 96.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.StarBorder, contentDescription = null, tint = accent, modifier = Modifier.size(36.dp))
                                        Text("No favorite contacts yet", style = MaterialTheme.typography.titleMedium, color = primaryText)
                                        Text("Open any contact to add them to Favorites.", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 18.dp),
                                    contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(favs, key = { it.id }) { contact ->
                                        PhoneContactRow(
                                            contact = contact,
                                            isLight = isLight,
                                            onCall = { placeCallWithSelectedSim(contact.primaryPhone) },
                                            onDetails = { selectedContact = contact }
                                        )
                                    }
                                }
                            }
                        }

                        PhoneTab.RECENTS -> PhoneRecentsView(
                            recents = recents,
                            simAccounts = simAccounts,
                            hasCallLogPerm = hasCallLogPerm,
                            isLight = isLight,
                            onRequestPerms = ::requestAllPhonePermissions,
                            onCall = ::placeCallWithSelectedSim,
                            onSelectEntry = { entry -> selectedRecent = entry }
                        )

                        PhoneTab.CONTACTS -> PhoneContactsView(
                            contacts = contacts,
                            searchQuery = contactSearch,
                            onSearchChange = { contactSearch = it },
                            hasContactsPerm = hasContactsPerm,
                            isLight = isLight,
                            onRequestPerms = ::requestAllPhonePermissions,
                            onCall = ::placeCallWithSelectedSim,
                            onOpenDetails = { selectedContact = it }
                        )

                        PhoneTab.KEYPAD -> PhoneKeypadView(
                            state = state,
                            dialInput = dialInput,
                            onDialInputChange = { dialInput = it },
                            contacts = contacts,
                            recents = recents,
                            simAccounts = simAccounts,
                            selectedSimIndex = selectedSimIndex,
                            onSelectSimIndex = { selectedSimIndex = it },
                            isLight = isLight,
                            reducedMotion = reducedMotion,
                            onPlaceCall = ::placeCallWithSelectedSim,
                            onCallVoicemail = {
                                phoneRepo.callVoicemail(activeSimHandle).onFailure {
                                    onEmitMessage(it.message ?: "Voicemail unavailable")
                                }
                            },
                            onAddNumber = { phoneRepo.openCreateContact(it) }
                        )

                        PhoneTab.VOICEMAIL -> PhoneVoicemailView(
                            voicemails = voicemails,
                            isDefaultDialer = isDefaultDialer,
                            isLight = isLight,
                            onCallVoicemail = {
                                phoneRepo.callVoicemail(activeSimHandle).onFailure {
                                    onEmitMessage(it.message ?: "Voicemail unavailable")
                                }
                            },
                            onCallNumber = ::placeCallWithSelectedSim,
                            onEmitMessage = onEmitMessage
                        )
                    }
                }
            }
        }

        // Floating Translucent Titanium Glass Bottom Navigation Bar
        PhoneFloatingGlassNavBar(
            tabs = navTabs,
            selectedId = activeTab.name,
            onSelect = { id ->
                PhoneTab.entries.firstOrNull { it.name == id }?.let { activeTab = it }
            },
            isLight = isLight,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .align(Alignment.BottomCenter)
        )
    }

    // Contact Details & Actions Modal
    selectedContact?.let { contact ->
        AlertDialog(
            onDismissRequest = { selectedContact = null },
            containerColor = Color(0xFF08090B),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        PhoneContactAvatar(contact.name, contact.photoUri, sizeDp = 46.dp, accent = accent, isLight = isLight)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(contact.name, color = primaryText, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            contact.email?.let {
                                Text(it, color = secondaryText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    IconButton(onClick = {
                        if (!hasWriteContactsPerm) {
                            requestAllPhonePermissions()
                        } else {
                            scope.launch {
                                val nextStar = !contact.starred
                                val ok = phoneRepo.toggleFavorite(contact.id, nextStar)
                                if (ok) {
                                    reloadNonce++
                                    onEmitMessage(if (nextStar) "Added to Favorites" else "Removed from Favorites")
                                } else {
                                    onEmitMessage("Unable to update contact favorite status")
                                }
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (contact.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (contact.starred) "Remove Favorite" else "Add to Favorites",
                            tint = if (contact.starred) accent else secondaryText
                        )
                    }
                }
            },
            text = {
                val displayNumbers = contact.labeledNumbers.ifEmpty {
                    contact.phoneNumbers.map { com.example.telecom.LabeledPhoneNumber(it, "Phone") }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    displayNumbers.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.typeLabel, style = MaterialTheme.typography.labelSmall, color = accent)
                                Text(PhoneContactsRepository.formatNumberForDisplay(item.number), style = MaterialTheme.typography.bodyLarge, color = primaryText)
                            }
                            Row {
                                IconButton(onClick = { phoneRepo.openSms(item.number) }) {
                                    Icon(Icons.Rounded.Message, contentDescription = "Message", tint = accent)
                                }
                                IconButton(onClick = {
                                    placeCallWithSelectedSim(item.number)
                                    selectedContact = null
                                }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call", tint = PhoneDesignTokens.CallEmerald)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        phoneRepo.openEditContact(contact)
                        selectedContact = null
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", color = accent)
                    }
                    TextButton(onClick = {
                        phoneRepo.openContactCard(contact)
                        selectedContact = null
                    }) { Text("System Card", color = accent) }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedContact = null }) { Text("Close", color = secondaryText) }
            }
        )
    }

    // Recent Call Entry Quick Action Sheet
    selectedRecent?.let { recent ->
        AlertDialog(
            onDismissRequest = { selectedRecent = null },
            containerColor = Color(0xFF08090B),
            title = { Text(recent.displayName, color = primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(PhoneContactsRepository.formatNumberForDisplay(recent.number), color = accent, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${recent.type.displayName} · Duration ${PhoneContactsRepository.formatDuration(recent.durationSec)}",
                        color = secondaryText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        phoneRepo.openSms(recent.number)
                        selectedRecent = null
                    }) {
                        Icon(Icons.Rounded.Message, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Message", color = accent)
                    }
                    TextButton(onClick = {
                        placeCallWithSelectedSim(recent.number)
                        selectedRecent = null
                    }) { Text("Call Back", color = PhoneDesignTokens.CallEmerald) }
                }
            },
            dismissButton = {
                Row {
                    if (recent.displayName == recent.number && recent.number != "Private Number") {
                        TextButton(onClick = {
                            phoneRepo.openCreateContact(recent.number)
                            selectedRecent = null
                        }) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", color = accent)
                        }
                    }
                    TextButton(onClick = { selectedRecent = null }) { Text("Close", color = secondaryText) }
                }
            }
        )
    }
}
