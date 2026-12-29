package com.alisalah.wird.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alisalah.wird.data.model.PrayerName
import com.alisalah.wird.reminders.ReminderScheduler
import com.alisalah.wird.ui.components.SectionHeading
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.components.WirdTopBar
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.LocalWirdExtraColors

private enum class ReminderSlot { MORNING, EVENING, SLEEP, SALAWAT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: WirdViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val extras = LocalWirdExtraColors.current

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            ReminderScheduler.rescheduleAll(context, settings)
            viewModel.showMessage("تم تفعيل إشعارات التذكير الذكي.")
        }
    }

    val canExact = remember { ReminderScheduler.canScheduleExactAlarms(context) }
    var editingSlot by remember { mutableStateOf<ReminderSlot?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        WirdTopBar(
            title = "التذكير الذكي",
            subtitle = "مواعيد هادئة للأذكار والصلاة على النبي ﷺ والصلوات",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    WirdCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("السماح بالإشعارات", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "لإرسال تذكيرات الأذكار ومواقيت الصلاة في أوقاتها، يرجى منح إذن الإشعارات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تفعيل الإشعارات")
                            }
                        }
                    }
                }
            }

            if (!canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    WirdCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("دقة المنبهات في وقتها", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "تفعيل المنبهات الدقيقة يضمن وصول التنبيه في الدقيقة المحددة تماماً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    }
                                }
                            ) {
                                Text("ضبط")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeading(title = "أذكار اليوم والصلاة على النبي ﷺ")
            }

            item {
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        ReminderToggleRow(
                            icon = Icons.Rounded.WbSunny,
                            title = "أذكار الصباح",
                            timeText = ArabicFormatters.formatHourMinute(settings.morningHour, settings.morningMinute),
                            enabled = settings.morningReminderEnabled,
                            onToggle = { enabled ->
                                viewModel.updateSettings(rescheduleAlarms = true) {
                                    it.copy(morningReminderEnabled = enabled)
                                }
                            },
                            onPickTime = { editingSlot = ReminderSlot.MORNING }
                        )
                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                        ReminderToggleRow(
                            icon = Icons.Rounded.NightsStay,
                            title = "أذكار المساء",
                            timeText = ArabicFormatters.formatHourMinute(settings.eveningHour, settings.eveningMinute),
                            enabled = settings.eveningReminderEnabled,
                            onToggle = { enabled ->
                                viewModel.updateSettings(rescheduleAlarms = true) {
                                    it.copy(eveningReminderEnabled = enabled)
                                }
                            },
                            onPickTime = { editingSlot = ReminderSlot.EVENING }
                        )
                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                        ReminderToggleRow(
                            icon = Icons.Rounded.Bedtime,
                            title = "أذكار النوم",
                            timeText = ArabicFormatters.formatHourMinute(settings.sleepHour, settings.sleepMinute),
                            enabled = settings.sleepReminderEnabled,
                            onToggle = { enabled ->
                                viewModel.updateSettings(rescheduleAlarms = true) {
                                    it.copy(sleepReminderEnabled = enabled)
                                }
                            },
                            onPickTime = { editingSlot = ReminderSlot.SLEEP }
                        )
                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                        ReminderToggleRow(
                            icon = Icons.Rounded.VolunteerActivism,
                            title = "الصلاة على النبي ﷺ",
                            timeText = ArabicFormatters.formatHourMinute(settings.salawatHour, settings.salawatMinute),
                            enabled = settings.salawatReminderEnabled,
                            onToggle = { enabled ->
                                viewModel.updateSettings(rescheduleAlarms = true) {
                                    it.copy(salawatReminderEnabled = enabled)
                                }
                            },
                            onPickTime = { editingSlot = ReminderSlot.SALAWAT }
                        )
                    }
                }
            }

            item {
                SectionHeading(title = "تنبيهات الصلوات الخمس (${settings.cityName})")
            }

            item {
                val prayers = listOf(
                    PrayerName.FAJR to settings.fajrAlertEnabled,
                    PrayerName.DHUHR to settings.dhuhrAlertEnabled,
                    PrayerName.ASR to settings.asrAlertEnabled,
                    PrayerName.MAGHRIB to settings.maghribAlertEnabled,
                    PrayerName.ISHA to settings.ishaAlertEnabled
                )
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        prayers.forEachIndexed { idx, (prayer, enabled) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("تنبيه صلاة ${prayer.arabicName}", style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { viewModel.togglePrayerAlert(prayer, it) }
                                )
                            }
                            if (idx < prayers.lastIndex) {
                                HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }

    editingSlot?.let { slot ->
        val (initH, initM, label) = when (slot) {
            ReminderSlot.MORNING -> Triple(settings.morningHour, settings.morningMinute, "موعد أذكار الصباح")
            ReminderSlot.EVENING -> Triple(settings.eveningHour, settings.eveningMinute, "موعد أذكار المساء")
            ReminderSlot.SLEEP -> Triple(settings.sleepHour, settings.sleepMinute, "موعد أذكار النوم")
            ReminderSlot.SALAWAT -> Triple(settings.salawatHour, settings.salawatMinute, "موعد الصلاة على النبي ﷺ")
        }
        val state = rememberTimePickerState(initialHour = initH, initialMinute = initM, is24Hour = false)
        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = { Text(label) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateSettings(rescheduleAlarms = true) { s ->
                            when (slot) {
                                ReminderSlot.MORNING -> s.copy(morningHour = state.hour, morningMinute = state.minute, morningReminderEnabled = true)
                                ReminderSlot.EVENING -> s.copy(eveningHour = state.hour, eveningMinute = state.minute, eveningReminderEnabled = true)
                                ReminderSlot.SLEEP -> s.copy(sleepHour = state.hour, sleepMinute = state.minute, sleepReminderEnabled = true)
                                ReminderSlot.SALAWAT -> s.copy(salawatHour = state.hour, salawatMinute = state.minute, salawatReminderEnabled = true)
                            }
                        }
                        editingSlot = null
                        viewModel.showMessage("تم تحديث موعد التذكير.")
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingSlot = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ReminderToggleRow(
    icon: ImageVector,
    title: String,
    timeText: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onPickTime)
                .padding(vertical = 2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "$timeText · اضغط للتعديل",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Switch(checked = enabled, onCheckedChange = onToggle)
    }
}
