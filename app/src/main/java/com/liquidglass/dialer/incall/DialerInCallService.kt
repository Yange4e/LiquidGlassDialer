@file:Suppress("DEPRECATION")

package com.liquidglass.dialer.incall

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

class DialerInCallService : InCallService() {

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            sync()
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            sync()
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.service = this
        call.registerCallback(callback)
        CallManager.add(call)
        CallManager.setAudio(callAudioState)
        sync()
        if (call.state != Call.STATE_RINGING) openUi()
        // для входящего вызова UI открывает full-screen intent уведомления
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        CallManager.remove(call)
        sync()
        super.onCallRemoved(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        CallManager.setAudio(audioState)
    }

    override fun onDestroy() {
        if (CallManager.service === this) CallManager.service = null
        CallNotifier.cancel(this)
        super.onDestroy()
    }

    private fun sync() {
        CallManager.refresh()
        CallNotifier.update(this, CallManager.primaryNow())
    }

    private fun openUi() {
        try {
            startActivity(
                Intent(this, InCallActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
        } catch (e: Exception) {
            // если система не разрешила — останется уведомление
        }
    }
}
