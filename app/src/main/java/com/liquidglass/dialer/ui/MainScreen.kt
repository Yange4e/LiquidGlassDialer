package com.liquidglass.dialer.ui

import android.content.ContentUris
import android.content.ContentValues
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liquidglass.dialer.DialerViewModel
import com.liquidglass.dialer.data.Contact
import com.liquidglass.dialer.data.SimAccount
import com.liquidglass.dialer.data.SimUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    vm: DialerViewModel,
    isDefault: Boolean,
    onRequestDefault: () -> Unit,
    initialDial: String?,
    onDialConsumed: () -> Unit
) {
    val ctx = LocalContext.current
    val colors = AppTheme.colors
    val contacts by vm.contacts.collectAsState()
    val calls by vm.calls.collectAsState()
    val sims by vm.sims.collectAsState()

    val pager = rememberPagerState(initialPage = 0) { 3 }
    val scope = rememberCoroutineScope()
    val backdropLayer = rememberGraphicsLayer()
    var dialOpen by rememberSaveable { mutableStateOf(false) }
    var dialText by rememberSaveable { mutableStateOf("") }
    var card by remember { mutableStateOf<Contact?>(null) }

    val tabs = remember {
        listOf(
            NavTab("Вызовы", Icons.Filled.Call),
            NavTab("Контакты", Icons.Filled.Person),
            NavTab("Избранное", Icons.Filled.Star)
        )
    }

    LaunchedEffect(initialDial) {
        if (initialDial != null) {
            dialText = initialDial
            dialOpen = true
            onDialConsumed()
        }
    }

    val liveCard = card?.let { c ->
        if (c.isReal) contacts.firstOrNull { it.id == c.id } ?: c else c
    }

    val doCall: (String, SimAccount?) -> Unit = { n, s -> SimUtils.placeCall(ctx, n, s) }

    val toggleStar: (Contact) -> Unit = { c ->
        if (c.isReal) {
            try {
                val values = ContentValues().apply {
                    put(ContactsContract.Contacts.STARRED, if (c.starred) 0 else 1)
                }
                ctx.contentResolver.update(
                    ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, c.id),
                    values, null, null
                )
                vm.refresh()
            } catch (e: Exception) {
                Toast.makeText(ctx, "Не удалось изменить избранное", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(enabled = card != null) { card = null }
    BackHandler(enabled = dialOpen && card == null) { dialOpen = false }

    Box(Modifier.fillMaxSize()) {
        // Всё, что под капсулой, записывается в слой — из него строится размытие за стеклом
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    backdropLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(backdropLayer)
                }
        ) {
            AppBackground()
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 2
            ) { page ->
                when (page) {
                    0 -> CallsTab(
                        calls = calls,
                        contacts = contacts,
                        sims = sims,
                        isDefault = isDefault,
                        onRequestDefault = onRequestDefault,
                        onCall = doCall,
                        onOpenCard = { card = it }
                    )
                    1 -> ContactsTab(contacts = contacts, onOpenCard = { card = it })
                    else -> FavoritesTab(
                        contacts = contacts,
                        sims = sims,
                        onCall = doCall,
                        onOpenCard = { card = it }
                    )
                }
            }
        }

        // Нижняя панель: ближе к системной полосе жестов (минимальный отступ 6.dp)
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassNavBar(
                tabs = tabs,
                position = { pager.currentPage + pager.currentPageOffsetFraction },
                backdropLayer = backdropLayer,
                onSelect = { scope.launch { pager.animateScrollToPage(it) } },
                onDragDelta = { frac ->
                    val page = (pager.layoutInfo.pageSize + pager.layoutInfo.pageSpacing).toFloat()
                    pager.dispatchRawDelta(frac * page)
                },
                onDragEnd = {
                    val target = (pager.currentPage + pager.currentPageOffsetFraction)
                        .roundToInt().coerceIn(0, 2)
                    scope.launch { pager.animateScrollToPage(target) }
                },
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .liquidBackdrop(backdropLayer)
                    .clickable { dialOpen = true },
                contentAlignment = Alignment.Center
            ) {
                DialpadIcon(colors.accent, Modifier.size(26.dp))
            }
        }

        // затемнение под шторкой
        AnimatedVisibility(visible = dialOpen, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { dialOpen = false }
            )
        }
        AnimatedVisibility(
            visible = dialOpen,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            DialpadSheet(
                number = dialText,
                onNumberChange = { dialText = it },
                contacts = contacts,
                sims = sims,
                onCall = { n, s ->
                    if (n.isNotBlank()) {
                        doCall(n, s)
                        dialOpen = false
                        dialText = ""
                    }
                },
                onClose = { dialOpen = false }
            )
        }

        // карточка контакта
        AnimatedVisibility(
            visible = liveCard != null,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut()
        ) {
            if (liveCard != null) {
                ContactCardScreen(
                    contact = liveCard,
                    sims = sims,
                    onBack = { card = null },
                    onCall = doCall,
                    onToggleStar = toggleStar
                )
            }
        }
    }
}

@Composable
private fun DialpadIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 12f
        val step = size.minDimension / 3f
        for (row in 0..2) for (col in 0..2) {
            drawCircle(
                color = color,
                radius = r,
                center = Offset(step * (col + 0.5f), step * (row + 0.5f))
            )
        }
    }
}
