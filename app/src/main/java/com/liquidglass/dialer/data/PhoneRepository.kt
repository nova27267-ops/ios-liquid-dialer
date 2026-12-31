package com.liquidglass.dialer.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ContactItem(
    val id: String,
    val name: String,
    val number: String
)

data class RecentCallItem(
    val id: String,
    val name: String,
    val number: String,
    val type: Int,
    val formattedTime: String,
    val durationSec: Long
)

object PhoneRepository {

    suspend fun loadContacts(context: Context): List<ContactItem> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext emptyList()
        }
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
                    list.add(ContactItem(cursor.getString(idIdx), name, rawNum))
                }
            }
        }
        list
    }

    suspend fun loadRecentCalls(context: Context, limit: Int = 80): List<RecentCallItem> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext emptyList()
        }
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
                val name = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: number.ifEmpty { "Unknown" }
                val dateMs = cursor.getLong(dateIdx)
                list.add(
                    RecentCallItem(
                        id = cursor.getString(idIdx),
                        name = name,
                        number = number,
                        type = cursor.getInt(typeIdx),
                        formattedTime = formatter.format(Date(dateMs)),
                        durationSec = cursor.getLong(durIdx)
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
        ) {
            return phoneNumber
        }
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
