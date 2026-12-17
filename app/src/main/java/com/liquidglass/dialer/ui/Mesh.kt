package com.liquidglass.dialer.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Общее время анимации mesh-градиента (0..2π), циклично. */
val LocalMeshTime = staticCompositionLocalOf<State<Float>> { mutableStateOf(0f) }

private class Blob(
    val color: Color,
    val kx: Int,
    val ky: Int,
    val px: Float,
    val py: Float,
    val radius: Float
)

fun DrawScope.drawAdaptiveMesh(t: Float, w: Float, h: Float, dark: Boolean) {
    // Чистейший OLED черный в темной теме (без серой дымки), белый в светлой
    val bgColor = if (dark) Color.Black else Color.White
    drawRect(bgColor, size = Size(w, h))

    if (!dark) {
        val blobColor = Color.Black
        val blobs = listOf(
            Blob(blobColor, 1, 3, 0.0f, 1.2f, 0.65f),
            Blob(blobColor, 3, 1, 1.5f, 0.8f, 0.70f),
            Blob(blobColor, 2, 2, 3.0f, 2.5f, 0.55f)
        )

        val base = max(w, h)
        for (b in blobs) {
            val cx = w * (0.5f + 0.42f * sin(t * b.kx + b.px))
            val cy = h * (0.5f + 0.42f * cos(t * b.ky + b.py))
            val r = base * b.radius
            val c = Offset(cx, cy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(b.color.copy(alpha = 0.06f), b.color.copy(alpha = 0f)),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )
        }
    }
}

fun DrawScope.drawMesh(t: Float, w: Float, h: Float) {
    drawAdaptiveMesh(t, w, h, false)
}

@Composable
fun MeshTimeProvider(content: @Composable () -> Unit) {
    val transition = rememberInfiniteTransition(label = "mesh")
    val t = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing)),
        label = "meshT"
    )
    CompositionLocalProvider(LocalMeshTime provides t, content = content)
}

@Composable
fun MeshBackground(modifier: Modifier = Modifier) {
    val time = LocalMeshTime.current
    val dark = isSystemInDarkTheme()
    Canvas(modifier.fillMaxSize()) {
        drawAdaptiveMesh(time.value, size.width, size.height, dark)
    }
}
