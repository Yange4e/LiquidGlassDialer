@file:OptIn(ExperimentalFoundationApi::class)

package com.liquidglass.dialer.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Базовая поверхность: плоская карточка без обводки.
 * Выделяется только тоном подложки и лёгкой тенью (в светлой теме).
 *
 * tint   — заливка (по умолчанию цвет карточки темы)
 * accent — лёгкий цветной оттенок поверх заливки (SIM-кнопки и т.п.)
 * backdrop — оставлен для совместимости, не используется.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    backdrop: Boolean = true,
    tint: Color? = null,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val c = AppTheme.colors
    val clickMod = if (onClick != null || onLongClick != null)
        Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    else Modifier
    Box(
        modifier = modifier
            .then(
                if (c.isDark) Modifier
                else Modifier.shadow(
                    elevation = 2.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.10f),
                    spotColor = Color.Black.copy(alpha = 0.10f)
                )
            )
            .clip(shape)
            .background(tint ?: c.card)
            .then(if (accent != null) Modifier.background(accent.copy(alpha = 0.16f)) else Modifier)
            .then(clickMod)
    ) {
        content()
    }
}

/**
 * Размытый «фон за стеклом»: берёт слой с контентом под капсулой (backdropLayer),
 * смещает его на позицию капсулы, размывает (API 31+) и кладёт сверху матовую подложку navFill.
 * На API < 31 остаётся только полупрозрачная матовая подложка.
 */
@Composable
fun Modifier.liquidBackdrop(layer: GraphicsLayer): Modifier {
    val c = AppTheme.colors
    val blurLayer = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .drawBehind {
            if (Build.VERSION.SDK_INT >= 31) {
                blurLayer.record {
                    translate(-origin.x, -origin.y) { drawLayer(layer) }
                }
                blurLayer.renderEffect = BlurEffect(40f, 40f, TileMode.Clamp)
                drawLayer(blurLayer)
            }
            drawRect(c.navFill)
        }
}

class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun NavTabsRow(tabs: List<NavTab>, tint: Color, onSelect: ((Int) -> Unit)?, modifier: Modifier) {
    Row(modifier) {
        tabs.forEachIndexed { i, t ->
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (onSelect != null) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(i) } else Modifier
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Icon(t.icon, contentDescription = t.label, tint = tint, modifier = Modifier.size(22.dp))
                Text(t.label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** AGSL: выпуклая линза + лёгкая хроматическая аберрация у краёв (Android 13+). */
@RequiresApi(33)
private object LensShader {
    private const val SRC = """
        uniform shader content;
        uniform float2 size;
        half4 main(float2 fragCoord) {
            float2 c = size * 0.5;
            float2 d = fragCoord - c;
            float2 n = d / c;
            float e = dot(n, n);
            float s = 1.0 - 0.10 * e;
            half4 r = content.eval(c + d * (s - 0.012 * e));
            half4 g = content.eval(c + d * s);
            half4 b = content.eval(c + d * (s + 0.012 * e));
            return half4(r.r, g.g, b.b, max(max(r.a, g.a), b.a));
        }
    """

    fun effect(w: Float, h: Float): RenderEffect {
        val shader = RuntimeShader(SRC)
        shader.setFloatUniform("size", w, h)
        return android.graphics.RenderEffect
            .createRuntimeShaderEffect(shader, "content")
            .asComposeRenderEffect()
    }
}

/**
 * Нижняя навигационная капсула в стиле iOS 26.
 *
 * position     — дробная позиция линзы (page + offset), читается в layout/draw-фазе
 * onDragDelta  — перетаскивание пальцем по капсуле, в «страницах» (дробное)
 * onDragEnd    — палец отпущен: привязать к ближайшей вкладке
 */
@Composable
fun LiquidGlassNavBar(
    tabs: List<NavTab>,
    position: () -> Float,
    backdropLayer: GraphicsLayer,
    onSelect: (Int) -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AppTheme.colors
    val n = tabs.size
    val lensFill = if (c.isDark) Color(0xFF48484A) else Color(0xFFFFFFFF)
    val hiTop = if (c.isDark) Color.White.copy(alpha = 0.55f) else Color.White
    val hiBottom = if (c.isDark) Color.White.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.10f)

    BoxWithConstraints(
        modifier = modifier
            .height(64.dp)
            .clip(CircleShape)
            .liquidBackdrop(backdropLayer)
            .pointerInput(n) {
                val usable = size.width - 10.dp.toPx()
                detectHorizontalDragGestures(
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                ) { change, dx ->
                    change.consume()
                    onDragDelta(dx / (usable / n))
                }
            }
    ) {
        val innerW = maxWidth - 10.dp
        val tabW = innerW / n
        val tabWpx = with(LocalDensity.current) { tabW.toPx() }
        val innerWpx = with(LocalDensity.current) { innerW.toPx() }
        val maxPos = (n - 1).toFloat()

        Box(Modifier.fillMaxSize().padding(5.dp)) {
            // неактивные вкладки — монохромные
            NavTabsRow(tabs, c.secondary, onSelect, Modifier.fillMaxSize())

            // линза
            Box(
                Modifier
                    .offset { IntOffset((position().coerceIn(0f, maxPos) * tabWpx).roundToInt(), 0) }
                    .width(tabW)
                    .fillMaxHeight()
                    .graphicsLayer {
                        clip = true
                        shape = CircleShape
                        if (Build.VERSION.SDK_INT >= 33 && size.width > 0f && size.height > 0f) {
                            renderEffect = LensShader.effect(size.width, size.height)
                        }
                    }
                    .drawWithContent {
                        val r = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(color = lensFill, cornerRadius = r)
                        drawContent()
                        // мягкие внутренние блики сверху и снизу (без жёсткой обводки)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(hiTop, Color.Transparent, Color.Transparent, hiBottom)
                            ),
                            cornerRadius = r,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        // лёгкая хроматическая кромка слева/справа
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0x334F8BFF), Color.Transparent,
                                    Color.Transparent, Color(0x33FF5A5F)
                                )
                            ),
                            cornerRadius = r,
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }
            ) {
                // копия вкладок внутри линзы: увеличена 1.12x и окрашена в акцент
                Box(
                    Modifier
                        .wrapContentWidth(Alignment.Start, unbounded = true)
                        .width(innerW)
                        .fillMaxHeight()
                        .offset { IntOffset(-(position().coerceIn(0f, maxPos) * tabWpx).roundToInt(), 0) }
                        .graphicsLayer {
                            scaleX = 1.12f
                            scaleY = 1.12f
                            transformOrigin = TransformOrigin(
                                ((position().coerceIn(0f, maxPos) + 0.5f) * tabWpx) / innerWpx,
                                0.5f
                            )
                        }
                ) {
                    NavTabsRow(tabs, c.accent, null, Modifier.fillMaxSize())
                }
            }
        }
    }
}
