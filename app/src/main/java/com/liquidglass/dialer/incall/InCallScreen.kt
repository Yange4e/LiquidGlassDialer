@file:Suppress("DEPRECATION")

package com.liquidglass.dialer.incall

import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.Repos
import com.liquidglass.dialer.ui.AppTheme
import com.liquidglass.dialer.ui.Avatar
import com.liquidglass.dialer.ui.CallGreen
import com.liquidglass.dialer.ui.EndRed
import com.liquidglass.dialer.ui.Fmt
import com.liquidglass.dialer.ui.LiquidGlassSurface
import com.liquidglass.dialer.ui.AppBackground
import com.liquidglass.dialer.ui.NeonSim1
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun InCallScreen(onFinish: () -> Unit) {
    val ctx = LocalContext.current
    val calls by CallManager.calls.collectAsState()
    val audio by CallManager.audio.collectAsState()
    val info = CallManager.primary(calls)
    val other = if (info == null) null else calls.firstOrNull { it.call !== info.call }

    var showPad by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }
    LaunchedEffect(calls.isEmpty()) {
        if (calls.isEmpty()) {
            delay(700)
            onFinish()
        }
    }

    val number = info?.number ?: ""
    val lookup by produceState<Pair<String?, String?>>(null to null, number) {
        value = withContext(Dispatchers.IO) { Repos.lookupByNumber(ctx, number) }
    }
    val name = lookup.first ?: info?.displayName ?: number.ifBlank { "Неизвестный номер" }

    val connectTime = info?.connectTime ?: 0L
    val status = when (info?.state) {
        Call.STATE_RINGING -> "Входящий вызов"
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "Вызов…"
        Call.STATE_ACTIVE -> if (connectTime > 0) Fmt.timer(now - connectTime) else "Разговор"
        Call.STATE_HOLDING -> "На удержании"
        Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED -> "Вызов завершён"
        else -> ""
    }

    val muted = audio?.isMuted == true
    val speaker = audio?.route == CallAudioState.ROUTE_SPEAKER
    val holding = info?.state == Call.STATE_HOLDING
    val ringing = info?.state == Call.STATE_RINGING

    Box(Modifier.fillMaxSize()) {
        AppBackground()
        if (info != null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (other != null) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        backdrop = false,
                        onClick = { CallManager.swap() }
                    ) {
                        Text(
                            "Ещё вызов: ${other.displayName ?: other.number.ifBlank { "Неизвестный" }}  ⇄",
                            color = AppTheme.colors.text,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Text(status, color = AppTheme.colors.secondary, fontSize = 18.sp)
                Spacer(Modifier.height(24.dp))
                Avatar(lookup.second, name, if (showPad) 80.dp else 132.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    name,
                    color = AppTheme.colors.text,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (name != number && number.isNotBlank()) {
                    Text(number, color = AppTheme.colors.secondary, fontSize = 18.sp)
                }

                Spacer(Modifier.weight(1f))

                if (showPad) {
                    Text(
                        typed,
                        color = AppTheme.colors.text,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 1,
                        modifier = Modifier.height(40.dp)
                    )
                    val rows = listOf(
                        listOf('1', '2', '3'), listOf('4', '5', '6'),
                        listOf('7', '8', '9'), listOf('*', '0', '#')
                    )
                    rows.forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { ch ->
                                LiquidGlassSurface(
                                    modifier = Modifier.size(64.dp),
                                    shape = CircleShape,
                                    backdrop = false,
                                    onClick = {
                                        typed += ch
                                        CallManager.dtmf(info, ch)
                                    }
                                ) {
                                    Text(
                                        ch.toString(), color = AppTheme.colors.text, fontSize = 26.sp,
                                        fontWeight = FontWeight.Light,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassSurface(
                        shape = CircleShape,
                        backdrop = false,
                        onClick = { showPad = false }
                    ) {
                        Text(
                            "Скрыть клавиатуру",
                            color = AppTheme.colors.text,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CtrlButton("Микрофон", if (muted) "🔇" else "🎙", active = muted) {
                            CallManager.setMuted(!muted)
                        }
                        CtrlButton("Динамик", "🔊", active = speaker) {
                            CallManager.setSpeaker(!speaker)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CtrlButton("Клавиатура", "⌨", active = false) { showPad = true }
                        CtrlButton("Удержание", "⏸", active = holding, enabled = info.canHold && !ringing) {
                            CallManager.toggleHold(info)
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))

                if (ringing) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        RoundCallButton(EndRed, "Сбросить", 135f) { CallManager.reject(info) }
                        RoundCallButton(CallGreen, "Принять", 0f) { CallManager.answer(info) }
                    }
                } else {
                    RoundCallButton(EndRed, "Завершить", 135f) { CallManager.hangup(info) }
                }
            }
        }
    }
}

@Composable
private fun CtrlButton(
    label: String,
    glyph: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LiquidGlassSurface(
            modifier = Modifier.size(78.dp),
            shape = CircleShape,
            backdrop = false,
            tint = if (active) AppTheme.colors.accent else AppTheme.colors.fill,
            accent = null,
            onClick = if (enabled) onClick else null
        ) {
            Text(
                glyph,
                fontSize = 28.sp,
                color = AppTheme.colors.text.copy(alpha = if (enabled) 1f else 0.35f),
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = AppTheme.colors.text.copy(alpha = if (enabled) 0.85f else 0.35f), fontSize = 13.sp)
    }
}

@Composable
private fun RoundCallButton(color: Color, label: String, rotation: Float, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LiquidGlassSurface(
            modifier = Modifier.size(78.dp),
            shape = CircleShape,
            backdrop = false,
            tint = color,
            onClick = onClick
        ) {
            Icon(
                Icons.Filled.Call,
                contentDescription = label,
                tint = Color(0xFFFFFFFF),
                modifier = Modifier.align(Alignment.Center).size(34.dp).rotate(rotation)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = AppTheme.colors.secondary, fontSize = 13.sp)
    }
}
