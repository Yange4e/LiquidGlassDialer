package com.liquidglass.dialer.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.Contact
import com.liquidglass.dialer.data.SimAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PhotoCache {
    val cache = LruCache<String, Bitmap>(80)
}

@Composable
fun Avatar(photoUri: String?, name: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(
        initialValue = photoUri?.let { PhotoCache.cache.get(it)?.asImageBitmap() },
        key1 = photoUri
    ) {
        if (photoUri == null) {
            value = null
            return@produceState
        }
        val cached = PhotoCache.cache.get(photoUri)
        if (cached != null) {
            value = cached.asImageBitmap()
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            try {
                ctx.contentResolver.openInputStream(Uri.parse(photoUri))?.use { BitmapFactory.decodeStream(it) }
                    ?.also { PhotoCache.cache.put(photoUri, it) }
                    ?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    val letter = name.firstOrNull { it.isLetter() }?.uppercase()
    LiquidGlassSurface(modifier = modifier.size(size), shape = CircleShape, backdrop = false, tint = AppTheme.colors.fill) {
        val b = bmp
        if (b != null) {
            Image(
                bitmap = b,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (letter != null) {
            Text(
                letter,
                modifier = Modifier.align(Alignment.Center),
                color = AppTheme.colors.text,
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.Medium
            )
        } else {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = AppTheme.colors.secondary,
                modifier = Modifier.align(Alignment.Center).size(size * 0.5f)
            )
        }
    }
}

@Composable
fun GlassIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    LiquidGlassSurface(
        modifier = modifier.size(44.dp),
        shape = CircleShape,
        backdrop = false,
        onClick = onClick
    ) {
        Box(Modifier.align(Alignment.Center)) { content() }
    }
}

@Composable
fun GlassSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(modifier = modifier.fillMaxWidth().height(48.dp), shape = CircleShape) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = AppTheme.colors.secondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = AppTheme.colors.text, fontSize = 16.sp),
                cursorBrush = SolidColor(AppTheme.colors.text),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder,
                                color = AppTheme.colors.secondary,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
            )
            if (value.isNotEmpty()) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = null,
                    tint = AppTheme.colors.secondary,
                    modifier = Modifier.size(20.dp).clickable { onValueChange("") }
                )
            }
        }
    }
}

@Composable
fun SimButton(
    index: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    horizontalPadding: Dp = 18.dp
) {
    val neon = if (index == 1) NeonSim1 else NeonSim2
    LiquidGlassSurface(
        modifier = modifier.height(height).alpha(if (enabled) 1f else 0.35f),
        shape = CircleShape,
        backdrop = false,
        accent = neon,
        onClick = if (enabled) onClick else null
    ) {
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Call,
                contentDescription = null,
                tint = neon,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("SIM $index", color = AppTheme.colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun SimCallButtons(
    number: String,
    sims: List<SimAccount>,
    onCall: (String, SimAccount?) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
        for (i in 1..2) {
            val sim = sims.getOrNull(i - 1)
            SimButton(
                i,
                enabled = sims.isEmpty() || sim != null,
                onClick = { onCall(number, sim) },
                height = if (compact) 38.dp else 44.dp,
                horizontalPadding = if (compact) 10.dp else 18.dp
            )
        }
    }
}

@Composable
fun ContactRow(c: Contact, onClick: () -> Unit) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
        shape = RoundedCornerShape(20.dp),
        backdrop = false,
        onClick = onClick
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.photoUri, c.name, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    c.name, color = AppTheme.colors.text, fontSize = 17.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium
                )
                Text(
                    c.numbers.firstOrNull() ?: "", color = AppTheme.colors.secondary,
                    fontSize = 13.sp, maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        color = AppTheme.colors.secondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, top = 14.dp, bottom = 4.dp)
    )
}
