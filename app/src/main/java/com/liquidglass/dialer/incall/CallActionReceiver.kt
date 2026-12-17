package com.liquidglass.dialer.incall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val info = CallManager.primaryNow() ?: return
        when (intent.action) {
            CallNotifier.ACTION_DECLINE -> CallManager.reject(info)
            CallNotifier.ACTION_HANGUP -> CallManager.hangup(info)
        }
    }
}
