package com.liquidglass.dialer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.Contact
import com.liquidglass.dialer.data.SimAccount
import com.liquidglass.dialer.data.T9

private val keyRows = listOf(
    listOf("1" to "", "2" to "АБВГ ABC", "3" to "ДЕЁЖЗ DEF"),
    listOf("4" to "ИЙКЛ GHI", "5" to "МНОП JKL", "6" to "РСТУ MNO"),
    listOf("7" to "ФХЦЧ PQRS", "8" to "ШЩЪЫ TUV", "9" to "ЬЭЮЯ WXYZ"),
    listOf("*" to "", "0" to "+", "#" to "")
)

@Composable
fun DialpadSheet(
    number: String,
    onNumberChange: (String) -> Unit,
    contacts: List<Contact>,
    sims: List<SimAccount>,
    onCall: (String, SimAccount?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val digits = remember(number) { number.filter { it.isDigit() } }
    val matches = remember(digits, contacts) {
        if (digits.isEmpty()) emptyList()
        else contacts.filter { T9.matchesDigits(it.name, it.numbers, digits) }.take(8)
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 6.dp),
        shape = RoundedCornerShape(40.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ручка: свайп вниз закрывает шторку
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total > 80f) onClose() }
                        ) { _, dy -> total += dy }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(AppTheme.colors.secondary.copy(alpha = 0.4f))
                )
            }

            // отображение номера + стирание
            Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                Text(
                    number,
                    color = AppTheme.colors.text,
                    fontSize = if (number.length > 13) 26.sp else 36.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 48.dp)
                )
                if (number.isNotEmpty()) {
                    LiquidGlassSurface(
                        modifier = Modifier.align(Alignment.CenterEnd).size(44.dp),
                        shape = CircleShape,
                        backdrop = false,
                        tint = AppTheme.colors.fill,
                        onClick = { onNumberChange(number.dropLast(1)) },
                        onLongClick = { onNumberChange("") }
                    ) {
                        Text("⌫", color = AppTheme.colors.text, fontSize = 20.sp, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }

            // T9-подсказки
            LazyRow(
                Modifier.fillMaxWidth().height(46.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(matches) { c ->
                    LiquidGlassSurface(
                        shape = CircleShape,
                        backdrop = false,
                        tint = AppTheme.colors.fill,
                        onClick = { onNumberChange(c.numbers.first()) }
                    ) {
                        Text(
                            "${c.name} · ${c.numbers.first()}",
                            color = AppTheme.colors.text,
                            fontSize = 13.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // клавиатура
            val plus: () -> Unit = { onNumberChange(number + "+") }
            keyRows.forEach { row ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { (k, sub) ->
                        DialKey(
                            main = k,
                            sub = sub,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNumberChange(number + k)
                            },
                            onLongClick = if (k == "0") plus else null
                        )
                    }
                }
            }

            // две кнопки вызова
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (i in 1..2) {
                    val sim = sims.getOrNull(i - 1)
                    SimButton(
                        index = i,
                        enabled = number.isNotEmpty() && (sims.isEmpty() || sim != null),
                        onClick = { onCall(number, sim) },
                        modifier = Modifier.weight(1f),
                        height = 58.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun DialKey(main: String, sub: String, onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    LiquidGlassSurface(
        modifier = Modifier.size(66.dp),
        shape = CircleShape,
        backdrop = false,
        tint = AppTheme.colors.fill,
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(main, color = AppTheme.colors.text, fontSize = 26.sp, fontWeight = FontWeight.Light)
            if (sub.isNotEmpty()) {
                Text(
                    sub,
                    color = AppTheme.colors.secondary,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    maxLines = 1
                )
            }
        }
    }
}
