package com.liquidglass.dialer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Onboarding(onGrant: () -> Unit, onSettings: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AppBackground()
        LiquidGlassSurface(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(24.dp),
            shape = RoundedCornerShape(36.dp)
        ) {
            Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Телефон", color = AppTheme.colors.text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Для работы нужен доступ к журналу вызовов, контактам и звонкам. " +
                        "Затем приложение предложит назначить его звонилкой по умолчанию.",
                    color = AppTheme.colors.secondary,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = CircleShape,
                    backdrop = false,
                    accent = NeonSim1,
                    onClick = onGrant
                ) {
                    Text(
                        "Разрешить доступ",
                        color = AppTheme.colors.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Spacer(Modifier.height(10.dp))
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = CircleShape,
                    backdrop = false,
                    onClick = onSettings
                ) {
                    Text(
                        "Открыть настройки приложения",
                        color = AppTheme.colors.secondary,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}
