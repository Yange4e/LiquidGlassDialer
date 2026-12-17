package com.liquidglass.dialer.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.widget.Toast

object SimUtils {

    @SuppressLint("MissingPermission")
    fun getSims(ctx: Context): List<SimAccount> {
        if (!Perms.has(ctx, Manifest.permission.READ_PHONE_STATE)) return emptyList()
        return try {
            val tm = ctx.getSystemService(TelecomManager::class.java)
            val tele = ctx.getSystemService(TelephonyManager::class.java)
            val sm = ctx.getSystemService(SubscriptionManager::class.java)

            var handles = tm.callCapablePhoneAccounts.filter { h ->
                tm.getPhoneAccount(h)?.hasCapabilities(PhoneAccount.CAPABILITY_SIM_SUBSCRIPTION) == true
            }
            if (handles.isEmpty()) handles = tm.callCapablePhoneAccounts

            val raw = handles.mapIndexed { i, h ->
                val subId = if (Build.VERSION.SDK_INT >= 30) {
                    try { tele.getSubscriptionId(h) } catch (e: Exception) { -1 }
                } else -1
                val slot = if (subId >= 0) {
                    (try { sm.getActiveSubscriptionInfo(subId)?.simSlotIndex } catch (e: Exception) { null }) ?: i
                } else i
                Triple(h, subId, slot)
            }.sortedBy { it.third }

            raw.mapIndexed { idx, t ->
                SimAccount(
                    handle = t.first,
                    index = idx + 1,
                    subId = t.second,
                    label = tm.getPhoneAccount(t.first)?.label?.toString() ?: "SIM ${idx + 1}"
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun placeCall(ctx: Context, number: String, sim: SimAccount?) {
        val n = number.trim()
        if (n.isEmpty()) return
        if (!Perms.has(ctx, Manifest.permission.CALL_PHONE)) {
            Toast.makeText(ctx, "Нет разрешения на звонки", Toast.LENGTH_SHORT).show()
            return
        }
        val tm = ctx.getSystemService(TelecomManager::class.java)
        val extras = Bundle()
        if (sim != null) extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, sim.handle)
        try {
            tm.placeCall(Uri.fromParts("tel", n, null), extras)
        } catch (e: SecurityException) {
            Toast.makeText(ctx, "Не удалось начать вызов", Toast.LENGTH_SHORT).show()
        }
    }
}
