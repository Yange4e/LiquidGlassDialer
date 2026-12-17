package com.liquidglass.dialer.data

import android.provider.CallLog
import android.telecom.PhoneAccountHandle

data class Contact(
    val id: Long,
    val lookupKey: String?,
    val name: String,
    val numbers: List<String>,
    val photoUri: String?,
    val starred: Boolean
) {
    val isReal: Boolean get() = id >= 0

    companion object {
        fun unknown(number: String, name: String? = null, photo: String? = null) =
            Contact(-1, null, name ?: number, listOf(number), photo, false)
    }
}

data class CallLogEntry(
    val id: Long,
    val number: String,
    val name: String?,
    val type: Int,
    val date: Long,
    val duration: Long,
    val accountId: String?,
    val photoUri: String?,
    val contactId: Long?
) {
    val isMissed: Boolean
        get() = type == CallLog.Calls.MISSED_TYPE || type == CallLog.Calls.REJECTED_TYPE || type == CallLog.Calls.BLOCKED_TYPE
}

data class CallGroup(val entries: List<CallLogEntry>) {
    val first: CallLogEntry get() = entries.first()
    val count: Int get() = entries.size
}

data class SimAccount(
    val handle: PhoneAccountHandle,
    val index: Int,
    val subId: Int,
    val label: String
) {
    val title: String get() = "SIM $index"

    fun matches(accountId: String?): Boolean =
        accountId != null && (handle.id == accountId || (subId >= 0 && subId.toString() == accountId))
}
