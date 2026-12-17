@file:Suppress("DEPRECATION")

package com.liquidglass.dialer.incall

import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CallInfo(
    val call: Call,
    val state: Int,
    val number: String,
    val displayName: String?,
    val connectTime: Long,
    val canHold: Boolean
)

object CallManager {
    private val live = ArrayList<Call>()
    private val _calls = MutableStateFlow<List<CallInfo>>(emptyList())
    val calls: StateFlow<List<CallInfo>> = _calls.asStateFlow()

    private val _audio = MutableStateFlow<CallAudioState?>(null)
    val audio: StateFlow<CallAudioState?> = _audio.asStateFlow()

    var service: InCallService? = null
    private val handler = Handler(Looper.getMainLooper())

    fun add(call: Call) {
        if (!live.contains(call)) live.add(call)
        refresh()
    }

    fun remove(call: Call) {
        live.remove(call)
        refresh()
    }

    fun setAudio(state: CallAudioState?) {
        _audio.value = state
    }

    fun refresh() {
        _calls.value = live.map { toInfo(it) }
    }

    private fun toInfo(c: Call): CallInfo {
        val d = c.details
        val raw = d?.handle?.schemeSpecificPart ?: ""
        val name = d?.contactDisplayName?.takeIf { it.isNotBlank() }
            ?: d?.callerDisplayName?.takeIf { it.isNotBlank() }
        return CallInfo(
            call = c,
            state = c.state,
            number = Uri.decode(raw),
            displayName = name,
            connectTime = d?.connectTimeMillis ?: 0L,
            canHold = d?.can(Call.Details.CAPABILITY_HOLD) == true || d?.can(Call.Details.CAPABILITY_SUPPORT_HOLD) == true
        )
    }

    fun primary(list: List<CallInfo>): CallInfo? =
        list.firstOrNull { it.state == Call.STATE_RINGING }
            ?: list.firstOrNull {
                it.state == Call.STATE_ACTIVE || it.state == Call.STATE_DIALING || it.state == Call.STATE_CONNECTING
            }
            ?: list.firstOrNull()

    fun primaryNow(): CallInfo? = primary(_calls.value)

    fun answer(info: CallInfo) = info.call.answer(VideoProfile.STATE_AUDIO_ONLY)

    fun reject(info: CallInfo) = info.call.reject(false, null)

    fun hangup(info: CallInfo) {
        if (info.state == Call.STATE_RINGING) info.call.reject(false, null) else info.call.disconnect()
    }

    fun toggleHold(info: CallInfo) {
        if (info.state == Call.STATE_HOLDING) info.call.unhold() else info.call.hold()
    }

    /** Переключение между двумя вызовами: активный -> на удержание, удерживаемый -> в разговор. */
    fun swap() {
        val list = _calls.value
        list.firstOrNull { it.state == Call.STATE_ACTIVE }?.call?.hold()
        list.firstOrNull { it.state == Call.STATE_HOLDING }?.call?.unhold()
    }

    fun setMuted(muted: Boolean) {
        service?.setMuted(muted)
    }

    fun setSpeaker(on: Boolean) {
        service?.setAudioRoute(if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE)
    }

    fun dtmf(info: CallInfo, digit: Char) {
        info.call.playDtmfTone(digit)
        handler.postDelayed({ info.call.stopDtmfTone() }, 160)
    }
}
