package com.liquidglass.dialer.ui

import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.Contact
import com.liquidglass.dialer.data.SimAccount

@Composable
fun ContactCardScreen(
    contact: Contact,
    sims: List<SimAccount>,
    onBack: () -> Unit,
    onCall: (String, SimAccount?) -> Unit,
    onToggleStar: (Contact) -> Unit
) {
    val ctx = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        AppBackground()
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = AppTheme.colors.text)
                }
                Spacer(Modifier.weight(1f))
                if (contact.isReal) {
                    GlassIconButton(onClick = {
                        val uri = ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey)
                        try { ctx.startActivity(Intent(Intent.ACTION_EDIT).setDataAndType(uri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)) } catch (e: Exception) { }
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Изменить", tint = AppTheme.colors.text)
                    }
                    Spacer(Modifier.padding(horizontal = 5.dp))
                    GlassIconButton(onClick = { onToggleStar(contact) }) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "Избранное",
                            tint = if (contact.starred) Color(0xFFFFD60A) else AppTheme.colors.secondary
                        )
                    }
                } else {
                    GlassIconButton(onClick = {
                        val i = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                            type = ContactsContract.RawContacts.CONTENT_TYPE
                            putExtra(ContactsContract.Intents.Insert.PHONE, contact.numbers.firstOrNull() ?: "")
                        }
                        try { ctx.startActivity(i) } catch (e: Exception) { }
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = "Добавить в контакты", tint = AppTheme.colors.text)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Avatar(contact.photoUri, contact.name, 120.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                contact.name,
                color = AppTheme.colors.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            contact.numbers.forEach { n ->
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    shape = RoundedCornerShape(24.dp),
                    backdrop = false
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(n, color = AppTheme.colors.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SimCallButtons(n, sims, onCall)
                            Spacer(Modifier.weight(1f))
                            GlassIconButton(onClick = {
                                try { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$n"))) } catch (e: Exception) { }
                            }) {
                                Text("✉", color = AppTheme.colors.text, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
