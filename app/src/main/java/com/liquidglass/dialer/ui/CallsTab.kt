package com.liquidglass.dialer.ui

import android.provider.CallLog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.CallGroup
import com.liquidglass.dialer.data.CallLogEntry
import com.liquidglass.dialer.data.Contact
import com.liquidglass.dialer.data.SimAccount
import com.liquidglass.dialer.data.T9

fun groupCalls(list: List<CallLogEntry>): List<CallGroup> {
    val out = ArrayList<MutableList<CallLogEntry>>()
    for (e in list) {
        val last = out.lastOrNull()
        if (last != null &&
            last.first().number == e.number &&
            last.first().type == e.type &&
            Fmt.sameDay(last.first().date, e.date)
        ) last.add(e) else out.add(mutableListOf(e))
    }
    return out.map { CallGroup(it) }
}

@Composable
fun CallsTab(
    calls: List<CallLogEntry>,
    contacts: List<Contact>,
    sims: List<SimAccount>,
    isDefault: Boolean,
    onRequestDefault: () -> Unit,
    onCall: (String, SimAccount?) -> Unit,
    onOpenCard: (Contact) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

    val filtered = remember(calls, query) {
        if (query.isBlank()) calls
        else calls.filter { e ->
            e.name?.contains(query, ignoreCase = true) == true ||
                e.number.contains(query) ||
                (query.all { it.isDigit() } && e.name != null && T9.encode(e.name).contains(query))
        }
    }
    val matchedContacts = remember(contacts, query) {
        if (query.isBlank()) emptyList()
        else contacts.filter { T9.matchesQuery(it.name, it.numbers, query) }.take(5)
    }
    val rows = remember(filtered) {
        val out = ArrayList<Any>()
        var lastHeader = ""
        for (g in groupCalls(filtered)) {
            val h = Fmt.dayHeader(g.first.date)
            if (h != lastHeader) {
                out.add(h)
                lastHeader = h
            }
            out.add(g)
        }
        out
    }
    val byId = remember(contacts) { contacts.associateBy { it.id } }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = top + 8.dp, bottom = 112.dp + bottom)
    ) {
        item {
            Text(
                "Вызовы",
                color = AppTheme.colors.text,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
        item {
            GlassSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Поиск по вызовам и контактам",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        if (!isDefault) {
            item { DefaultBanner(onRequestDefault) }
        }
        if (matchedContacts.isNotEmpty()) {
            item { SectionLabel("Контакты") }
            items(matchedContacts) { c -> ContactRow(c, onClick = { onOpenCard(c) }) }
        }
        if (rows.isEmpty()) {
            item {
                Text(
                    if (query.isBlank()) "История вызовов пуста" else "Ничего не найдено",
                    color = AppTheme.colors.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                )
            }
        }
        items(rows) { row ->
            when (row) {
                is String -> SectionLabel(row)
                is CallGroup -> CallRow(
                    group = row,
                    sims = sims,
                    onCall = onCall,
                    onInfo = {
                        val e = row.first
                        val c = e.contactId?.let { byId[it] }
                            ?: Contact.unknown(e.number, e.name, e.photoUri)
                        onOpenCard(c)
                    }
                )
                else -> {}
            }
        }
    }
}

@Composable
private fun DefaultBanner(onClick: () -> Unit) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp),
        backdrop = false,
        accent = NeonSim1,
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Сделать «Телефон» приложением по умолчанию",
                color = AppTheme.colors.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp
            )
            Text(
                "Нужно для приёма вызовов и экрана звонка. Нажмите, чтобы включить.",
                color = AppTheme.colors.secondary, fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun CallRow(
    group: CallGroup,
    sims: List<SimAccount>,
    onCall: (String, SimAccount?) -> Unit,
    onInfo: () -> Unit
) {
    val e = group.first
    val missed = e.isMissed
    val sim = sims.firstOrNull { it.matches(e.accountId) }
    val shownName = e.name ?: e.number.ifBlank { "Скрытый номер" }
    val title = if (group.count > 1) "$shownName (${group.count})" else shownName
    val (glyph, label) = when (e.type) {
        CallLog.Calls.INCOMING_TYPE -> "↙" to "Входящий"
        CallLog.Calls.OUTGOING_TYPE -> "↗" to "Исходящий"
        CallLog.Calls.MISSED_TYPE -> "↙" to "Пропущенный"
        CallLog.Calls.REJECTED_TYPE -> "✕" to "Отклонённый"
        CallLog.Calls.BLOCKED_TYPE -> "⛔" to "Заблокирован"
        CallLog.Calls.VOICEMAIL_TYPE -> "✉" to "Голосовая почта"
        else -> "↙" to "Вызов"
    }
    val typeColor = if (missed) MissedRed else AppTheme.colors.secondary

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
        shape = RoundedCornerShape(22.dp),
        backdrop = false,
        onClick = { if (e.number.isNotBlank()) onCall(e.number, sim) }
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(e.photoUri, e.name ?: "", 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = if (missed) MissedRed else AppTheme.colors.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$glyph $label", color = typeColor, fontSize = 13.sp, maxLines = 1)
                    if (sim != null) {
                        Text(
                            "  •  ${sim.title}",
                            color = if (sim.index == 1) NeonSim1 else NeonSim2,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Fmt.time(e.date), color = AppTheme.colors.secondary, fontSize = 13.sp)
                val d = Fmt.duration(e.duration)
                if (d.isNotEmpty()) {
                    Text(d, color = AppTheme.colors.secondary, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.Info,
                contentDescription = "Информация",
                tint = AppTheme.colors.secondary,
                modifier = Modifier.size(24.dp).clickable { onInfo() }
            )
        }
    }
}
