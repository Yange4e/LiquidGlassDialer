@file:OptIn(ExperimentalFoundationApi::class)

package com.liquidglass.dialer.ui

import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.Alphabet
import com.liquidglass.dialer.data.Contact
import com.liquidglass.dialer.data.T9
import kotlinx.coroutines.launch

@Composable
fun ContactsTab(contacts: List<Contact>, onOpenCard: (Contact) -> Unit) {
    val ctx = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(contacts, query) {
        if (query.isBlank()) contacts else contacts.filter { T9.matchesQuery(it.name, it.numbers, query) }
    }
    val items = remember(shown) {
        val out = ArrayList<Any>()
        var last: Char? = null
        for (c in shown) {
            val l = Alphabet.letterOf(c.name)
            if (l != last) {
                out.add(l)
                last = l
            }
            out.add(c)
        }
        out
    }
    val present = remember(items) { items.filterIsInstance<Char>().toSet() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(Modifier.fillMaxSize().padding(top = top + 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Контакты",
                color = AppTheme.colors.text,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            GlassIconButton(onClick = {
                val i = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                    type = ContactsContract.RawContacts.CONTENT_TYPE
                }
                try { ctx.startActivity(i) } catch (e: Exception) { /* нет приложения */ }
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Добавить контакт", tint = AppTheme.colors.text)
            }
        }
        GlassSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Поиск контактов",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Row(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(bottom = 112.dp + bottom)
            ) {
                if (items.isEmpty()) {
                    item {
                        Text(
                            "Контакты не найдены",
                            color = AppTheme.colors.secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                        )
                    }
                }
                for (row in items) {
                    if (row is Char) {
                        stickyHeader(key = "h$row") { LetterHeader(row) }
                    } else if (row is Contact) {
                        item(key = "c${row.id}") { ContactRow(row, onClick = { onOpenCard(row) }) }
                    }
                }
            }
            AlphabetBar(
                letters = Alphabet.all,
                present = present,
                modifier = Modifier.width(22.dp).fillMaxHeight().padding(bottom = 104.dp + bottom),
                onPick = { l ->
                    val order = Alphabet.all
                    val start = order.indexOf(l)
                    val target = order.drop(start).firstOrNull { it in present }
                        ?: order.lastOrNull { it in present }
                    if (target != null) {
                        val idx = items.indexOf(target)
                        if (idx >= 0) scope.launch { listState.scrollToItem(idx) }
                    }
                }
            )
        }
    }
}

@Composable
private fun LetterHeader(letter: Char) {
    Box(Modifier.padding(start = 20.dp, top = 6.dp, bottom = 2.dp)) {
        LiquidGlassSurface(shape = CircleShape, backdrop = false) {
            Text(
                letter.toString(),
                color = NeonSim1,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun AlphabetBar(
    letters: List<Char>,
    present: Set<Char>,
    modifier: Modifier = Modifier,
    onPick: (Char) -> Unit
) {
    var height by remember { mutableIntStateOf(1) }
    fun pick(y: Float) {
        val idx = (y / height * letters.size).toInt().coerceIn(0, letters.size - 1)
        onPick(letters[idx])
    }
    Column(
        modifier
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(letters) { detectTapGestures { off -> pick(off.y) } }
            .pointerInput(letters) { detectVerticalDragGestures { change, _ -> pick(change.position.y) } }
    ) {
        for (l in letters) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    l.toString(),
                    fontSize = 8.sp,
                    lineHeight = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (l in present) AppTheme.colors.secondary else AppTheme.colors.secondary.copy(alpha = 0.25f)
                )
            }
        }
    }
}
