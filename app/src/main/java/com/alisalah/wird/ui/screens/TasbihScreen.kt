package com.alisalah.wird.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.wird.ui.components.HapticHelper
import com.alisalah.wird.ui.components.SectionHeading
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.DhikrFontFamily
import com.alisalah.wird.ui.theme.LocalWirdExtraColors
import java.time.LocalDate

@Composable
fun TasbihScreen(viewModel: WirdViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val presets by viewModel.tasbihPresets.collectAsState()
    val todayLogs by viewModel.todayTasbihLogs.collectAsState()
    val history by viewModel.tasbihHistory.collectAsState()
    val extras = LocalWirdExtraColors.current

    var selectedPresetId by remember { mutableLongStateOf(-1L) }
    val activePreset = remember(presets, selectedPresetId) {
        presets.firstOrNull { it.id == selectedPresetId } ?: presets.firstOrNull()
    }

    var sequentialMode by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newPhrase by remember { mutableStateOf("") }
    var newTarget by remember { mutableStateOf("33") }
    var goalInput by remember(settings.tasbihDailyGoal) { mutableStateOf(settings.tasbihDailyGoal.toString()) }

    val activeTodayCount = activePreset?.let { todayLogs[it.id]?.count ?: 0 } ?: 0
    val target = activePreset?.targetCount?.coerceAtLeast(1) ?: 33
    val cycleCount = activeTodayCount % target
    val roundsCompleted = activeTodayCount / target
    val ringProgress = if (activeTodayCount > 0 && cycleCount == 0) 1f else cycleCount.toFloat() / target.toFloat()

    val todayTotal = todayLogs.values.sumOf { it.count }
    val allTimeTotal = presets.sumOf { it.totalAllTime }
    val goalFraction = (todayTotal.toFloat() / settings.tasbihDailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("المسبحة الإلكترونية", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "تسبيح هادئ مع حفظ الأهداف والسجل اليومي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { viewModel.setHapticEnabled(!settings.hapticEnabled) }) {
                        Icon(
                            Icons.Rounded.Vibration,
                            contentDescription = "الاهتزاز",
                            tint = if (settings.hapticEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showGoalDialog = true }) {
                        Icon(Icons.Rounded.Flag, contentDescription = "الهدف اليومي")
                    }
                }
            }
        }

        // Preset selector row + Sequential post-prayer toggle
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(presets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = activePreset?.id == preset.id,
                            onClick = { selectedPresetId = preset.id },
                            label = { Text(preset.title) }
                        )
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extras.subtleBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAddDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إضافة", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                FilterChip(
                    selected = sequentialMode,
                    onClick = { sequentialMode = !sequentialMode },
                    label = { Text("الانتقال التلقائي لتسبيح دبر الصلاة (٣٣ · ٣٣ · ٣٤)") }
                )
            }
        }

        // Main Serene Touch Counter Card
        if (activePreset != null) {
            item {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                val primaryColor = MaterialTheme.colorScheme.primary
                val accentColor = extras.goldAccent

                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = activePreset.phrase,
                            fontFamily = DhikrFontFamily,
                            fontSize = 25.sp,
                            lineHeight = 40.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        // Large touchable circular counter
                        Box(
                            modifier = Modifier
                                .size(228.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    HapticHelper.tick(context, settings.hapticEnabled)
                                    viewModel.incrementTasbih(activePreset) {
                                        HapticHelper.success(context, settings.hapticEnabled)
                                        if (sequentialMode && presets.size >= 3) {
                                            val curIdx = presets.indexOfFirst { it.id == activePreset.id }
                                            if (curIdx in 0..1) {
                                                selectedPresetId = presets[curIdx + 1].id
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(204.dp)) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (ringProgress >= 1f) accentColor else primaryColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * ringProgress,
                                    useCenter = false,
                                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = ArabicFormatters.toArabicDigits(activeTodayCount),
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "الهدف: ${ArabicFormatters.toArabicDigits(target)} · دورات: ${ArabicFormatters.toArabicDigits(roundsCompleted)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "اضغط للتسبيح",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الإجمالي الكلي: ${ArabicFormatters.toArabicDigits(activePreset.totalAllTime)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row {
                                if (!activePreset.isDefault) {
                                    IconButton(onClick = { viewModel.deleteTasbihPreset(activePreset.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف التسبيحة",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = { viewModel.resetTodayTasbihForPreset(activePreset.id) }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصفير اليوم")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Goal & Lifetime Stats Card
        item {
            WirdCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("هدف التسبيح اليومي", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${ArabicFormatters.toArabicDigits(todayTotal)} من ${ArabicFormatters.toArabicDigits(settings.tasbihDailyGoal)} تسبيحة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("إجمالي كل الأوقات", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                ArabicFormatters.toArabicDigits(allTimeTotal),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { goalFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        // 7-Day Achievement Bar Chart
        item {
            SectionHeading(title = "سجل الإنجاز اليومي (آخر ٧ أيام)")
        }

        item {
            val historyMap = remember(history) { history.associate { it.dateKey to it.total } }
            val last7 = remember(historyMap) {
                val today = LocalDate.now()
                (6 downTo 0).map { offset ->
                    val d = today.minusDays(offset.toLong())
                    val key = ArabicFormatters.todayDateKey(d)
                    ArabicFormatters.dayNameAr(d.dayOfWeek).take(5) to (historyMap[key] ?: 0)
                }
            }
            val maxVal = (last7.maxOfOrNull { it.second } ?: 1).coerceAtLeast(settings.tasbihDailyGoal).coerceAtLeast(1)
            val barPrimary = MaterialTheme.colorScheme.primary
            val barTrack = MaterialTheme.colorScheme.surfaceVariant

            WirdCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val slot = size.width / last7.size
                        val barW = slot * 0.44f
                        last7.forEachIndexed { idx, (_, count) ->
                            val left = idx * slot + (slot - barW) / 2f
                            drawRoundRect(
                                color = barTrack,
                                topLeft = Offset(left, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            val h = (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * size.height
                            if (h > 2f) {
                                drawRoundRect(
                                    color = barPrimary,
                                    topLeft = Offset(left, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        last7.forEach { (dayLabel, count) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    ArabicFormatters.toArabicDigits(count),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة تسبيحة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("العنوان المختصر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPhrase,
                        onValueChange = { newPhrase = it },
                        label = { Text("صيغة الذكر") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newTarget,
                        onValueChange = { newTarget = it.filter(Char::isDigit) },
                        label = { Text("عدد التكرار المستهدف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addTasbihPreset(newTitle, newPhrase, newTarget.toIntOrNull() ?: 33)
                        newTitle = ""
                        newPhrase = ""
                        newTarget = "33"
                        showAddDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("تعديل هدف التسبيح اليومي") },
            text = {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it.filter(Char::isDigit) },
                    label = { Text("عدد التسبيحات اليومي") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setTasbihDailyGoal(goalInput.toIntOrNull() ?: 100)
                        showGoalDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
