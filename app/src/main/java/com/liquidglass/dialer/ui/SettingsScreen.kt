package com.liquidglass.dialer.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DialogConfig(
    val title: String,
    val options: List<String>,
    val current: String,
    val onSelected: (String) -> Unit
)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("app_settings", Context.MODE_PRIVATE) }

    var powerButtonEnd by remember { mutableStateOf(prefs.getBoolean("power_button_end", false)) }
    var callVibration by remember { mutableStateOf(prefs.getBoolean("call_vibration", true)) }
    var showNumber by remember { mutableStateOf(prefs.getBoolean("show_number", true)) }
    var onlyWithNumber by remember { mutableStateOf(prefs.getBoolean("only_with_number", false)) }

    var mergeLogsOption by remember { mutableStateOf(prefs.getString("merge_logs", "По номеру") ?: "По номеру") }
    var incomingPopupOption by remember { mutableStateOf(prefs.getString("incoming_popup", "Всплывающий входящий вызов") ?: "Всплывающий входящий вызов") }
    var announceCallOption by remember { mutableStateOf(prefs.getString("announce_call", "Никогда") ?: "Никогда") }
    var callRecordOption by remember { mutableStateOf(prefs.getString("call_record", "Не записывать автоматически") ?: "Не записывать автоматически") }
    var autoAnswerOption by remember { mutableStateOf(prefs.getString("auto_answer", "Откл.") ?: "Откл.") }
    var sortOption by remember { mutableStateOf(prefs.getString("sort_by", "Имя") ?: "Имя") }
    var saveLocationOption by remember { mutableStateOf(prefs.getString("save_location", "Телефон") ?: "Телефон") }

    var dialogState by remember { mutableStateOf<String?>(null) }

    val textColor = MaterialTheme.colorScheme.onBackground

    Box(Modifier.fillMaxSize()) {
        MeshBackground()

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = textColor)
                }
                Spacer(Modifier.width(16.dp))
                Text(
                    "Настройки вызовов и контактов",
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { SectionHeader("Настройки вызовов", textColor) }

                item {
                    SettingsSwitchRow(
                        title = "Завершение вызовов нажатием кнопки питания",
                        subtitle = "Когда экран включен во время вызова, можно нажать кнопку питания, чтобы завершить вызов.",
                        checked = powerButtonEnd,
                        onCheckedChange = {
                            powerButtonEnd = it
                            prefs.edit().putBoolean("power_button_end", it).apply()
                        },
                        textColor = textColor
                    )
                }

                item {
                    SettingsSwitchRow(
                        title = "Вибрация при ответе другой стороны на вызов или при завершении вызова",
                        checked = callVibration,
                        onCheckedChange = {
                            callVibration = it
                            prefs.edit().putBoolean("call_vibration", it).apply()
                        },
                        textColor = textColor
                    )
                }

                item {
                    SettingsSwitchRow(
                        title = "Отображать номер при вызове",
                        checked = showNumber,
                        onCheckedChange = {
                            showNumber = it
                            prefs.edit().putBoolean("show_number", it).apply()
                        },
                        textColor = textColor
                    )
                }

                item {
                    SettingsClickRow(
                        title = "Быстрый набор",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Быстрый набор", Toast.LENGTH_SHORT).show() }
                    )
                }

                item {
                    SettingsClickRow(
                        title = "SIM для вызовов по умолч.",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "SIM для вызовов по умолч.", Toast.LENGTH_SHORT).show() }
                    )
                }

                item {
                    SettingsDropdownRow(
                        title = "Объединить журналы вызовов",
                        value = mergeLogsOption,
                        textColor = textColor,
                        onClick = { dialogState = "merge_logs" }
                    )
                }

                item { SectionHeader("Настройки вызова, связанные с оператором", textColor) }

                item {
                    SettingsClickRow(
                        title = "SIM 1",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Настройки SIM 1", Toast.LENGTH_SHORT).show() }
                    )
                }
                item {
                    SettingsClickRow(
                        title = "SIM 2",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Настройки SIM 2", Toast.LENGTH_SHORT).show() }
                    )
                }

                item { SectionHeader("Телефонные вызовы", textColor) }

                item {
                    SettingsClickRow(
                        title = "Блокировка",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Блокировка вызовов", Toast.LENGTH_SHORT).show() }
                    )
                }

                item {
                    SettingsDropdownRow(
                        title = "Отображение входящих вызовов на разблокированном экране",
                        value = incomingPopupOption,
                        textColor = textColor,
                        onClick = { dialogState = "incoming_popup" }
                    )
                }

                item {
                    SettingsClickRow(
                        title = "Отклонить и отправить SMS",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Отклонить и отправить SMS", Toast.LENGTH_SHORT).show() }
                    )
                }

                item {
                    SettingsDropdownRow(
                        title = "Оповещать о входящих вызовах",
                        subtitle = "Автоматическое объявление имени и номера абонента при входящем вызове.",
                        value = announceCallOption,
                        textColor = textColor,
                        onClick = { dialogState = "announce_call" }
                    )
                }

                item {
                    SettingsDropdownRow(
                        title = "Записи вызовов",
                        value = callRecordOption,
                        textColor = textColor,
                        onClick = { dialogState = "call_record" }
                    )
                }

                item {
                    SettingsClickRow(
                        title = "Фон вызова",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Фон вызова", Toast.LENGTH_SHORT).show() }
                    )
                }

                item {
                    SettingsDropdownRow(
                        title = "Автоответ",
                        value = autoAnswerOption,
                        textColor = textColor,
                        onClick = { dialogState = "auto_answer" }
                    )
                }

                item { SectionHeader("Настройки контактов", textColor) }

                item {
                    SettingsSwitchRow(
                        title = "Показывать только контакты с номерами",
                        checked = onlyWithNumber,
                        onCheckedChange = {
                            onlyWithNumber = it
                            prefs.edit().putBoolean("only_with_number", it).apply()
                        },
                        textColor = textColor
                    )
                }

                item {
                    SettingsClickRow(
                        title = "Отображать по учетной записи",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Отображать по учетной записи", Toast.LENGTH_SHORT).show() }
                    )
                }

                item {
                    SettingsDropdownRow(
                        title = "Сортировать по",
                        value = sortOption,
                        textColor = textColor,
                        onClick = { dialogState = "sort_by" }
                    )
                }

                item { SectionHeader("Управление", textColor) }

                item {
                    SettingsClickRow(
                        title = "Импорт/экспорт",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Импорт/экспорт контактов", Toast.LENGTH_SHORT).show() }
                    )
                }
                item {
                    SettingsClickRow(
                        title = "Копировать контакты",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Копировать контакты", Toast.LENGTH_SHORT).show() }
                    )
                }
                item {
                    SettingsDropdownRow(
                        title = "Место сохранения",
                        subtitle = "По умолчанию используется место, где вы в прошлый раз создавали новый контакт.",
                        value = saveLocationOption,
                        textColor = textColor,
                        onClick = { dialogState = "save_location" }
                    )
                }
                item {
                    SettingsClickRow(
                        title = "Объединить повторяющиеся контакты",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Объединение контактов", Toast.LENGTH_SHORT).show() }
                    )
                }
                item {
                    SettingsClickRow(
                        title = "Недавно удаленные",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Недавно удаленные", Toast.LENGTH_SHORT).show() }
                    )
                }

                item { SectionHeader("Другое", textColor) }

                item {
                    SettingsClickRow(
                        title = "Заявление о ПО с открытым исходным кодом",
                        textColor = textColor,
                        onClick = { Toast.makeText(ctx, "Liquid Glass Dialer Open Source", Toast.LENGTH_SHORT).show() }
                    )
                }
            }
        }

        if (dialogState != null) {
            val config = when (dialogState) {
                "merge_logs" -> DialogConfig("Объединить журналы вызовов", listOf("По номеру", "По имени", "Откл."), mergeLogsOption) { v ->
                    mergeLogsOption = v
                    prefs.edit().putString("merge_logs", v).apply()
                }
                "incoming_popup" -> DialogConfig("Входящие вызовы", listOf("Всплывающий входящий вызов", "На весь экран"), incomingPopupOption) { v ->
                    incomingPopupOption = v
                    prefs.edit().putString("incoming_popup", v).apply()
                }
                "announce_call" -> DialogConfig("Оповещать о входящих вызовах", listOf("Никогда", "Всегда", "Только в гарнитуре"), announceCallOption) { v ->
                    announceCallOption = v
                    prefs.edit().putString("announce_call", v).apply()
                }
                "call_record" -> DialogConfig("Записи вызовов", listOf("Не записывать автоматически", "Всегда записывать"), callRecordOption) { v ->
                    callRecordOption = v
                    prefs.edit().putString("call_record", v).apply()
                }
                "auto_answer" -> DialogConfig("Автоответ", listOf("Откл.", "Через 3 сек", "Через 5 сек"), autoAnswerOption) { v ->
                    autoAnswerOption = v
                    prefs.edit().putString("auto_answer", v).apply()
                }
                "sort_by" -> DialogConfig("Сортировать по", listOf("Имя", "Фамилия"), sortOption) { v ->
                    sortOption = v
                    prefs.edit().putString("sort_by", v).apply()
                }
                "save_location" -> DialogConfig("Место сохранения", listOf("Телефон", "SIM 1", "Google аккаунт"), saveLocationOption) { v ->
                    saveLocationOption = v
                    prefs.edit().putString("save_location", v).apply()
                }
                else -> null
            }

            if (config != null) {
                AlertDialog(
                    onDismissRequest = { dialogState = null },
                    title = { Text(config.title) },
                    text = {
                        Column {
                            config.options.forEach { opt ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            config.onSelected(opt)
                                            dialogState = null
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = (opt == config.current), onClick = {
                                        config.onSelected(opt)
                                        dialogState = null
                                    })
                                    Spacer(Modifier.width(12.dp))
                                    Text(opt, fontSize = 16.sp)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { dialogState = null }) {
                            Text("Закрыть")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String, textColor: Color) {
    Text(
        text,
        color = textColor.copy(alpha = 0.6f),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        backdrop = false,
        onClick = { onCheckedChange(!checked) }
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = textColor.copy(alpha = 0.6f), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun SettingsClickRow(
    title: String,
    subtitle: String? = null,
    textColor: Color,
    onClick: () -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        backdrop = false,
        onClick = onClick
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = textColor.copy(alpha = 0.6f), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = textColor.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsDropdownRow(
    title: String,
    subtitle: String? = null,
    value: String,
    textColor: Color,
    onClick: () -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        backdrop = false,
        onClick = onClick
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = textColor.copy(alpha = 0.6f), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value, color = textColor.copy(alpha = 0.7f), fontSize = 14.sp)
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
