package com.example.telecom

import android.Manifest
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.VoicemailContract
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class LabeledPhoneNumber(
    val number: String,
    val typeLabel: String
)

data class DeviceContactItem(
    val id: Long,
    val name: String,
    val primaryPhone: String,
    val phoneNumbers: List<String>,
    val starred: Boolean,
    val lookupUri: String?,
    val photoUri: String? = null,
    val labeledNumbers: List<LabeledPhoneNumber> = emptyList(),
    val email: String? = null
)

enum class CallRecordType(val displayName: String) {
    INCOMING("Incoming"),
    OUTGOING("Outgoing"),
    MISSED("Missed"),
    BLOCKED("Blocked"),
    VOICEMAIL("Voicemail")
}

data class DeviceCallLogEntry(
    val id: Long,
    val displayName: String,
    val number: String,
    val type: CallRecordType,
    val timestampMs: Long,
    val durationSec: Long,
    val photoUri: String? = null,
    val simAccountId: String? = null
)

data class SimAccountOption(
    val id: String,
    val label: String,
    val slotNumber: Int,
    val handle: PhoneAccountHandle
)

data class VoicemailEntry(
    val id: Long,
    val number: String,
    val displayName: String,
    val timestampMs: Long,
    val durationSec: Long,
    val hasAudio: Boolean,
    val audioUri: String?,
    val transcription: String?
)

class PhoneContactsRepository(private val context: Context) {

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasWriteContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasCallLogPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    fun hasCallPhonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun hasPhoneStatePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

    fun isDefaultDialer(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            rm?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            val tm = context.getSystemService(TelecomManager::class.java)
            tm?.defaultDialerPackage == context.packageName
        }
    }

    fun createRequestDefaultDialerIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else null
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }

    suspend fun loadSimAccounts(): List<SimAccountOption> = withContext(Dispatchers.IO) {
        if (!hasPhoneStatePermission() && !isDefaultDialer()) return@withContext emptyList()
        val tm = context.getSystemService(TelecomManager::class.java) ?: return@withContext emptyList()
        runCatching {
            tm.callCapablePhoneAccounts.mapIndexed { idx, handle ->
                val account = tm.getPhoneAccount(handle)
                val label = account?.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${idx + 1}"
                SimAccountOption(
                    id = handle.id.orEmpty(),
                    label = label,
                    slotNumber = idx + 1,
                    handle = handle
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun loadContacts(): List<DeviceContactItem> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission()) return@withContext emptyList()
        val groupedNums = linkedMapOf<Long, MutableList<String>>()
        val groupedLabeled = linkedMapOf<Long, MutableList<LabeledPhoneNumber>>()
        val names = mutableMapOf<Long, String>()
        val starredMap = mutableMapOf<Long, Boolean>()
        val lookupUris = mutableMapOf<Long, String>()
        val photoUris = mutableMapOf<Long, String>()
        val emails = mutableMapOf<Long, String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
                val starIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                val lookIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                while (cursor.moveToNext()) {
                    val cid = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)?.takeIf { it.isNotBlank() } ?: "Unnamed"
                    val rawNum = (if (numIdx >= 0) cursor.getString(numIdx) else null)?.trim().orEmpty()
                    if (rawNum.isBlank()) continue
                    val list = groupedNums.getOrPut(cid) { mutableListOf() }
                    val labeledList = groupedLabeled.getOrPut(cid) { mutableListOf() }
                    val typeVal = if (typeIdx >= 0) cursor.getInt(typeIdx) else ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    val customLabel = if (labelIdx >= 0) cursor.getString(labelIdx) else null
                    val typeText = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        typeVal,
                        customLabel
                    ).toString()
                    if (rawNum !in list) {
                        list.add(rawNum)
                        labeledList.add(LabeledPhoneNumber(number = rawNum, typeLabel = typeText))
                    }
                    names[cid] = name
                    if (starIdx >= 0) starredMap[cid] = cursor.getInt(starIdx) == 1
                    if (lookIdx >= 0) {
                        val key = cursor.getString(lookIdx)
                        if (!key.isNullOrBlank()) {
                            lookupUris[cid] = ContactsContract.Contacts.getLookupUri(cid, key).toString()
                        }
                    }
                    if (photoIdx >= 0) {
                        val p = cursor.getString(photoIdx)
                        if (!p.isNullOrBlank()) photoUris[cid] = p
                    }
                }
            }
        }

        // Load primary email for contacts when available
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.CONTACT_ID, ContactsContract.CommonDataKinds.Email.ADDRESS),
                null,
                null,
                null
            )?.use { c ->
                val cidIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                val addrIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (c.moveToNext()) {
                    val cid = if (cidIdx >= 0) c.getLong(cidIdx) else continue
                    val addr = if (addrIdx >= 0) c.getString(addrIdx) else null
                    if (!addr.isNullOrBlank() && cid !in emails) {
                        emails[cid] = addr
                    }
                }
            }
        }

        groupedNums.entries.map { (cid, nums) ->
            DeviceContactItem(
                id = cid,
                name = names[cid] ?: nums.first(),
                primaryPhone = nums.first(),
                phoneNumbers = nums,
                starred = starredMap[cid] == true,
                lookupUri = lookupUris[cid],
                photoUri = photoUris[cid],
                labeledNumbers = groupedLabeled[cid] ?: nums.map { LabeledPhoneNumber(it, "Phone") },
                email = emails[cid]
            )
        }
    }

    suspend fun toggleFavorite(contactId: Long, targetStarred: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!hasWriteContactsPermission()) return@withContext false
        runCatching {
            val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
            val values = ContentValues().apply {
                put(ContactsContract.Contacts.STARRED, if (targetStarred) 1 else 0)
            }
            context.contentResolver.update(uri, values, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun loadRecentCalls(limit: Int = 120): List<DeviceCallLogEntry> = withContext(Dispatchers.IO) {
        if (!hasCallLogPermission()) return@withContext emptyList()
        val results = mutableListOf<DeviceCallLogEntry>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.CACHED_PHOTO_URI,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
                val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
                val photoIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_PHOTO_URI)
                val acctIdx = cursor.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
                while (cursor.moveToNext() && results.size < limit) {
                    val number = (if (numIdx >= 0) cursor.getString(numIdx) else null).orEmpty().ifBlank { "Private Number" }
                    val cachedName = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)?.takeIf { it.isNotBlank() } ?: number
                    val typeInt = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
                    val type = when (typeInt) {
                        CallLog.Calls.INCOMING_TYPE -> CallRecordType.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> CallRecordType.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallRecordType.MISSED
                        CallLog.Calls.BLOCKED_TYPE, CallLog.Calls.REJECTED_TYPE -> CallRecordType.BLOCKED
                        CallLog.Calls.VOICEMAIL_TYPE -> CallRecordType.VOICEMAIL
                        else -> CallRecordType.INCOMING
                    }
                    results.add(
                        DeviceCallLogEntry(
                            id = if (idIdx >= 0) cursor.getLong(idIdx) else results.size.toLong(),
                            displayName = cachedName,
                            number = number,
                            type = type,
                            timestampMs = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L,
                            durationSec = if (durIdx >= 0) cursor.getLong(durIdx) else 0L,
                            photoUri = if (photoIdx >= 0) cursor.getString(photoIdx) else null,
                            simAccountId = if (acctIdx >= 0) cursor.getString(acctIdx) else null
                        )
                    )
                }
            }
        }
        results
    }

    suspend fun loadVoicemails(recents: List<DeviceCallLogEntry> = emptyList()): List<VoicemailEntry> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<VoicemailEntry>()
        if (isDefaultDialer()) {
            runCatching {
                val projection = arrayOf(
                    VoicemailContract.Voicemails._ID,
                    VoicemailContract.Voicemails.NUMBER,
                    VoicemailContract.Voicemails.DATE,
                    VoicemailContract.Voicemails.DURATION,
                    VoicemailContract.Voicemails.HAS_CONTENT,
                    VoicemailContract.Voicemails.TRANSCRIPTION
                )
                context.contentResolver.query(
                    VoicemailContract.Voicemails.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${VoicemailContract.Voicemails.DATE} DESC"
                )?.use { c ->
                    val idIdx = c.getColumnIndex(VoicemailContract.Voicemails._ID)
                    val numIdx = c.getColumnIndex(VoicemailContract.Voicemails.NUMBER)
                    val dateIdx = c.getColumnIndex(VoicemailContract.Voicemails.DATE)
                    val durIdx = c.getColumnIndex(VoicemailContract.Voicemails.DURATION)
                    val contentIdx = c.getColumnIndex(VoicemailContract.Voicemails.HAS_CONTENT)
                    val transIdx = c.getColumnIndex(VoicemailContract.Voicemails.TRANSCRIPTION)
                    while (c.moveToNext()) {
                        val id = if (idIdx >= 0) c.getLong(idIdx) else continue
                        val num = (if (numIdx >= 0) c.getString(numIdx) else null).orEmpty().ifBlank { "Carrier Voicemail" }
                        val hasAudio = if (contentIdx >= 0) c.getInt(contentIdx) == 1 else false
                        val audioUri = if (hasAudio) {
                            ContentUris.withAppendedId(VoicemailContract.Voicemails.CONTENT_URI, id).toString()
                        } else null
                        entries.add(
                            VoicemailEntry(
                                id = id,
                                number = num,
                                displayName = num,
                                timestampMs = if (dateIdx >= 0) c.getLong(dateIdx) else 0L,
                                durationSec = if (durIdx >= 0) c.getLong(durIdx) else 0L,
                                hasAudio = hasAudio,
                                audioUri = audioUri,
                                transcription = if (transIdx >= 0) c.getString(transIdx) else null
                            )
                        )
                    }
                }
            }
        }
        // Fallback: surface call log VOICEMAIL_TYPE entries if visual voicemail DB has none
        if (entries.isEmpty()) {
            recents.filter { it.type == CallRecordType.VOICEMAIL }.forEach { call ->
                entries.add(
                    VoicemailEntry(
                        id = call.id,
                        number = call.number,
                        displayName = call.displayName,
                        timestampMs = call.timestampMs,
                        durationSec = call.durationSec,
                        hasAudio = false,
                        audioUri = null,
                        transcription = null
                    )
                )
            }
        }
        entries
    }

    fun placeCall(rawNumber: String, simHandle: PhoneAccountHandle? = null): Result<String> {
        val cleaned = rawNumber.trim()
        if (cleaned.isBlank()) return Result.failure(IllegalArgumentException("Enter a phone number"))
        val uri = Uri.fromParts("tel", cleaned, null)
        return runCatching {
            val tm = context.getSystemService(TelecomManager::class.java)
            if (isDefaultDialer() && hasCallPhonePermission() && tm != null) {
                val extras = Bundle().apply {
                    if (simHandle != null) {
                        putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, simHandle)
                    }
                }
                tm.placeCall(uri, extras)
                "Placing call via Obsidian Dialer"
            } else if (hasCallPhonePermission()) {
                val callIntent = Intent(Intent.ACTION_CALL, uri).apply {
                    if (simHandle != null) {
                        putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, simHandle)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(callIntent)
                "Placing call"
            } else {
                val dialIntent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(dialIntent)
                "Opening system dialer"
            }
        }
    }

    fun openCreateContact(prefillNumber: String = "") {
        runCatching {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                if (prefillNumber.isNotBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, prefillNumber)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openEditContact(contact: DeviceContactItem) {
        val uri = contact.lookupUri ?: return
        runCatching {
            val intent = Intent(Intent.ACTION_EDIT).apply {
                setDataAndType(Uri.parse(uri), ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                putExtra("finishActivityOnSaveCompleted", true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openContactCard(contact: DeviceContactItem) {
        val uri = contact.lookupUri ?: return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openSms(number: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun callVoicemail(simHandle: PhoneAccountHandle? = null): Result<String> {
        val tm = context.getSystemService(TelecomManager::class.java)
        val vmNum = runCatching {
            if (hasCallPhonePermission() || hasPhoneStatePermission()) {
                tm?.getVoiceMailNumber(simHandle)
            } else null
        }.getOrNull()
        return if (!vmNum.isNullOrBlank()) {
            placeCall(vmNum, simHandle)
        } else {
            runCatching {
                val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("voicemail", "", null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                "Opening carrier voicemail"
            }
        }
    }

    companion object {
        fun formatNumberForDisplay(raw: String): String {
            if (raw.isBlank()) return ""
            return PhoneNumberUtils.formatNumber(raw, Locale.getDefault().country) ?: raw
        }

        fun formatDuration(durationSec: Long): String {
            if (durationSec <= 0L) return "0s"
            val hours = durationSec / 3600L
            val mins = (durationSec % 3600L) / 60L
            val secs = durationSec % 60L
            return when {
                hours > 0 -> String.format(Locale.US, "%dh %dm", hours, mins)
                mins > 0 -> String.format(Locale.US, "%dm %02ds", mins, secs)
                else -> "${secs}s"
            }
        }

        fun groupContactsAlphabetically(contacts: List<DeviceContactItem>): Map<String, List<DeviceContactItem>> {
            return contacts.groupBy { contact ->
                val ch = contact.name.trim().firstOrNull()?.uppercaseChar()
                if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
            }.toSortedMap(compareBy<String> { if (it == "#") "ZZZ" else it })
        }

        fun matchesT9(contact: DeviceContactItem, digitsQuery: String): Boolean {
            if (digitsQuery.isBlank()) return false
            val cleanQuery = digitsQuery.filter { it.isDigit() }
            if (cleanQuery.isEmpty()) return false
            if (contact.phoneNumbers.any { it.filter { c -> c.isDigit() }.contains(cleanQuery) }) return true
            val t9Name = contact.name.lowercase(Locale.US).mapNotNull { ch ->
                when (ch) {
                    in 'a'..'c' -> '2'
                    in 'd'..'f' -> '3'
                    in 'g'..'i' -> '4'
                    in 'j'..'l' -> '5'
                    in 'm'..'o' -> '6'
                    in 'p'..'s' -> '7'
                    in 't'..'v' -> '8'
                    in 'w'..'z' -> '9'
                    in '0'..'9' -> ch
                    else -> null
                }
            }.joinToString("")
            return t9Name.contains(cleanQuery)
        }
    }
}
