package com.liquidglass.dialer.data

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone

object Repos {

    fun normalize(n: String): String {
        val d = n.filter { it.isDigit() }
        return if (d.length > 10) d.takeLast(10) else d
    }

    private class Tmp(
        val id: Long,
        val key: String?,
        val name: String,
        val numbers: MutableList<String>,
        val photo: String?,
        val starred: Boolean
    )

    fun loadContacts(ctx: Context): List<Contact> {
        if (!Perms.has(ctx, Manifest.permission.READ_CONTACTS)) return emptyList()
        val map = LinkedHashMap<Long, Tmp>()
        try {
            val projection = arrayOf(
                Phone.CONTACT_ID,
                Phone.LOOKUP_KEY,
                Phone.DISPLAY_NAME_PRIMARY,
                Phone.NUMBER,
                Phone.PHOTO_THUMBNAIL_URI,
                Phone.STARRED
            )
            ctx.contentResolver.query(Phone.CONTENT_URI, projection, null, null, null)?.use { c ->
                val iId = c.getColumnIndexOrThrow(Phone.CONTACT_ID)
                val iKey = c.getColumnIndexOrThrow(Phone.LOOKUP_KEY)
                val iName = c.getColumnIndexOrThrow(Phone.DISPLAY_NAME_PRIMARY)
                val iNum = c.getColumnIndexOrThrow(Phone.NUMBER)
                val iPhoto = c.getColumnIndexOrThrow(Phone.PHOTO_THUMBNAIL_URI)
                val iStar = c.getColumnIndexOrThrow(Phone.STARRED)
                while (c.moveToNext()) {
                    val id = c.getLong(iId)
                    val num = c.getString(iNum) ?: continue
                    val entry = map.getOrPut(id) {
                        Tmp(
                            id,
                            c.getString(iKey),
                            c.getString(iName) ?: num,
                            mutableListOf(),
                            c.getString(iPhoto),
                            c.getInt(iStar) == 1
                        )
                    }
                    val n = normalize(num)
                    if (entry.numbers.none { normalize(it) == n }) entry.numbers.add(num)
                }
            }
        } catch (e: Exception) {
            // нет доступа — вернём то, что успели прочитать
        }
        return map.values
            .map { Contact(it.id, it.key, it.name, it.numbers.toList(), it.photo, it.starred) }
            .sortedWith(compareBy<Contact>({ Alphabet.rank(it.name) }, { it.name.lowercase() }))
    }

    fun loadCalls(ctx: Context, contacts: List<Contact>): List<CallLogEntry> {
        if (!Perms.has(ctx, Manifest.permission.READ_CALL_LOG)) return emptyList()
        val byNumber = HashMap<String, Contact>()
        for (c in contacts) for (n in c.numbers) {
            val k = normalize(n)
            if (k.isNotEmpty()) byNumber[k] = c
        }
        val out = ArrayList<CallLogEntry>()
        try {
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION,
                CallLog.Calls.PHONE_ACCOUNT_ID
            )
            val args = Bundle().apply {
                putInt(ContentResolver.QUERY_ARG_LIMIT, 600)
                putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(CallLog.Calls.DATE))
                putInt(
                    ContentResolver.QUERY_ARG_SORT_DIRECTION,
                    ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                )
            }
            ctx.contentResolver.query(CallLog.Calls.CONTENT_URI, projection, args, null)?.use { c ->
                val iId = c.getColumnIndexOrThrow(CallLog.Calls._ID)
                val iNum = c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val iName = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val iType = c.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val iDate = c.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val iDur = c.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                val iAcc = c.getColumnIndexOrThrow(CallLog.Calls.PHONE_ACCOUNT_ID)
                while (c.moveToNext()) {
                    val number = c.getString(iNum) ?: ""
                    val contact = byNumber[normalize(number)]
                    val cached = c.getString(iName)
                    out.add(
                        CallLogEntry(
                            id = c.getLong(iId),
                            number = number,
                            name = cached?.takeIf { it.isNotBlank() } ?: contact?.name,
                            type = c.getInt(iType),
                            date = c.getLong(iDate),
                            duration = c.getLong(iDur),
                            accountId = c.getString(iAcc),
                            photoUri = contact?.photoUri,
                            contactId = contact?.id
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // игнорируем
        }
        return out
    }

    /** Возвращает (имя, uri фото) контакта по номеру либо (null, null). */
    fun lookupByNumber(ctx: Context, number: String): Pair<String?, String?> {
        if (number.isBlank() || !Perms.has(ctx, Manifest.permission.READ_CONTACTS)) return null to null
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            ctx.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.PhoneLookup.DISPLAY_NAME,
                    ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
                ),
                null, null, null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) to c.getString(1) else null to null
            } ?: (null to null)
        } catch (e: Exception) {
            null to null
        }
    }
}
