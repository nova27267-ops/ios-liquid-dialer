package com.liquidglass.dialer.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ContactItem(
    val id: String,
    val name: String,
    val number: String,
    val normalizedNumber: String,
    val t9Key: String,
    val sectionLetter: String
)

data class RecentCallItem(
    val id: String,
    val name: String,
    val number: String,
    val isUnknown: Boolean,
    val type: Int,
    val formattedTime: String,
    val durationLabel: String
)

object PhoneRepository {

    fun formatDisplayNumber(raw: String): String {
        if (raw.length < 4 || raw.contains("*") || raw.contains("#")) return raw
        return PhoneNumberUtils.formatNumber(raw, Locale.getDefault().country.ifBlank { "IN" }) ?: raw
    }

    private fun formatDuration(sec: Long, type: Int): String {
        if (type == CallLog.Calls.MISSED_TYPE) return "Missed"
        if (sec <= 0L) return if (type == CallLog.Calls.OUTGOING_TYPE) "Cancelled" else "Unanswered"
        val m = sec / 60
        val s = sec % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    private fun toT9(name: String): String {
        val sb = StringBuilder(name.length)
        for (ch in name.lowercase(Locale.ROOT)) {
            val digit = when (ch) {
                'a', 'b', 'c' -> '2'
                'd', 'e', 'f' -> '3'
                'g', 'h', 'i' -> '4'
                'j', 'k', 'l' -> '5'
                'm', 'n', 'o' -> '6'
                'p', 'q', 'r', 's' -> '7'
                't', 'u', 'v' -> '8'
                'w', 'x', 'y', 'z' -> '9'
                in '0'..'9' -> ch
                else -> continue
            }
            sb.append(digit)
        }
        return sb.toString()
    }

    suspend fun loadContacts(context: Context): List<ContactItem> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return@withContext emptyList()

        val list = mutableListOf<ContactItem>()
        val seen = HashSet<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIdx)?.trim().orEmpty()
                val rawNum = cursor.getString(numIdx)?.trim().orEmpty()
                val normalized = rawNum.replace(Regex("[^0-9+]"), "")
                if (name.isNotEmpty() && normalized.isNotEmpty() && seen.add("$name:$normalized")) {
                    val first = name.first().uppercaseChar()
                    val letter = if (first in 'A'..'Z') first.toString() else "#"
                    list.add(ContactItem(cursor.getString(idIdx), name, rawNum, normalized, toT9(name), letter))
                }
            }
        }
        list
    }

    suspend fun loadRecentCalls(context: Context, limit: Int = 120): List<RecentCallItem> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) return@withContext emptyList()

        val list = mutableListOf<RecentCallItem>()
        val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val numIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val durIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
            while (cursor.moveToNext() && list.size < limit) {
                val number = cursor.getString(numIdx)?.trim().orEmpty()
                val cached = cursor.getString(nameIdx)?.trim()
                val isUnknown = cached.isNullOrBlank()
                val name = if (isUnknown) number.ifEmpty { "Unknown" } else cached!!
                val type = cursor.getInt(typeIdx)
                val dateMs = cursor.getLong(dateIdx)
                val dur = cursor.getLong(durIdx)
                list.add(
                    RecentCallItem(
                        id = cursor.getString(idIdx),
                        name = name,
                        number = number,
                        isUnknown = isUnknown,
                        type = type,
                        formattedTime = formatter.format(Date(dateMs)),
                        durationLabel = formatDuration(dur, type)
                    )
                )
            }
        }
        list
    }

    fun resolveCallerName(context: Context, phoneNumber: String): String {
        if (phoneNumber.isBlank()) return "Unknown Caller"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return phoneNumber

        return try {
            val uri = android.net.Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                android.net.Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
            } ?: phoneNumber
        } catch (_: Exception) {
            phoneNumber
        }
    }
}
