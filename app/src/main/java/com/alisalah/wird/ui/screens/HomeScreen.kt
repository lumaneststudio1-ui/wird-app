package com.alisalah.wird.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.wird.prayer.PrayerTimeCalculator
import com.alisalah.wird.ui.components.HapticHelper
import com.alisalah.wird.ui.components.SectionHeading
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.DailyHistoryRow
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.DhikrFontFamily
import com.alisalah.wird.ui.theme.LocalWirdExtraColors
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: WirdViewModel,
    onStartCategory: (categoryId: String, initialDhikrId: String?) -> Unit,
    onOpenPrayerTab: () -> Unit,
    onOpenTasbihTab: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val categoryProgress by viewModel.categoryProgressMap.collectAsState()
    val dailyTasks by viewModel.dailyTasks.collectAsState()
    val taskLogs by viewModel.todayTaskLogs.collectAsState()
    val history by viewModel.dailyHistory.collectAsState()
    val prayerTimes by viewModel.todayPrayerTimes.collectAsState()
    val todayTasbih by viewModel.todayTasbihLogs.collectAsState()

    val extras = LocalWirdExtraColors.current
    val (greetingTitle, greetingSub) = remember { ArabicFormatters.timeGreeting() }
    val hijriDate = remember { ArabicFormatters.formatHijriDate() }
    val gregorianDate = remember { ArabicFormatters.formatGregorianDate() }
    val recommendedId = remember { ArabicFormatters.recommendedCategoryId() }
    val recommendedCat = viewModel.adhkarCatalog.categoriesById[recommendedId]
        ?: viewModel.adhkarCatalog.categories.first()
    val recProgress = categoryProgress[recommendedCat.id]
    val nextPrayer = remember(prayerTimes) { PrayerTimeCalculator.nextPrayer(prayerTimes, LocalTime.now()) }

    val completedTaskCount = dailyTasks.count { taskLogs[it.id]?.completed == true }
    val taskCompletionFraction = if (dailyTasks.isEmpty()) 0f else completedTaskCount.toFloat() / dailyTasks.size
    val taskPct = (taskCompletionFraction * 100).toInt()
    val todayTasbihTotal = todayTasbih.values.sumOf { it.count }

    val lastDhikr = viewModel.adhkarCatalog.itemsById[settings.lastDhikrId]
    val lastCat = viewModel.adhkarCatalog.categoriesById[settings.lastCategoryId]

    var showHistorySheet by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var newTaskTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Minimalist Editorial Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "وِرد",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = hijriDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$greetingTitle · $gregorianDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TopIconPill(Icons.Rounded.BookmarkBorder, "مكتبتي", onOpenLibrary)
                    TopIconPill(Icons.Rounded.NotificationsNone, "التذكير", onOpenReminders)
                    TopIconPill(Icons.Rounded.Settings, "الإعدادات", onOpenSettings)
                }
            }
        }

        // 2. Hero 1-Tap Start Card (Single tap opens today's time-appropriate Wird!)
        item {
            val heroShape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(Brush.linearGradient(listOf(extras.heroStart, extras.heroEnd)))
                    .clickable { onStartCategory(recommendedCat.id, null) }
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extras.onHero.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "وردك المقترح الآن",
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.onHero,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (recProgress != null) {
                            Text(
                                text = "${ArabicFormatters.toArabicDigits(recProgress.completedItems)} / ${ArabicFormatters.toArabicDigits(recProgress.totalItems)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = extras.onHero.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Text(
                        text = recommendedCat.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = extras.onHero,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = greetingSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extras.onHero.copy(alpha = 0.82f)
                    )

                    if (recProgress != null && recProgress.totalItems > 0) {
                        LinearProgressIndicator(
                            progress = { recProgress.fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = extras.goldAccent,
                            trackColor = extras.onHero.copy(alpha = 0.18f),
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onStartCategory(recommendedCat.id, null) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extras.onHero,
                                contentColor = extras.heroStart
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (recProgress != null && recProgress.completedItems > 0 && !recProgress.isDone) {
                                    "استكمل الآن"
                                } else {
                                    "ابدأ وردك الآن"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (lastDhikr != null && lastCat != null) {
                            Text(
                                text = "آخر ذكر: ${lastDhikr.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.onHero.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .width(150.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onStartCategory(lastCat.id, lastDhikr.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Verse of Tranquility (Quiet typographic breathing room)
        item {
            WirdCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "﴿ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ ﴾",
                        fontFamily = DhikrFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 36.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "سورة الرعد: ٢٨ · أذكارك، طمأنينتك",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Quick Row: Next Prayer + Today's Tasbih
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WirdCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPrayerTab
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "الصلاة القادمة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${nextPrayer.prayer.arabicName} · ${ArabicFormatters.formatMinutes12h(nextPrayer.targetMinutesOfDay)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ArabicFormatters.formatRemainingDuration(nextPrayer.remainingMinutes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                WirdCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTasbihTab
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "تسبيح اليوم",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${ArabicFormatters.toArabicDigits(todayTasbihTotal)} / ${ArabicFormatters.toArabicDigits(settings.tasbihDailyGoal)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val tFrac = (todayTasbihTotal.toFloat() / settings.tasbihDailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { tFrac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // 5. Daily Wird Checklist («وردي اليوم» + completion percentage + history)
        item {
            SectionHeading(
                title = "وردي اليوم (${ArabicFormatters.toArabicDigits(taskPct)}٪)",
                actionLabel = "سجل الأيام",
                onAction = { showHistorySheet = true }
            )
        }

        item {
            WirdCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "أنجزت ${ArabicFormatters.toArabicDigits(completedTaskCount)} من ${ArabicFormatters.toArabicDigits(dailyTasks.size)} مهام إيمانية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showAddTaskDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "مهمة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { taskCompletionFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )

                    Spacer(Modifier.height(12.dp))

                    dailyTasks.forEachIndexed { idx, task ->
                        val isDone = taskLogs[task.id]?.completed == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticHelper.tick(context, settings.hapticEnabled)
                                    viewModel.toggleDailyTask(task.id)
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            if (task.linkedCategoryId != null) {
                                Text(
                                    text = "افتح",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onStartCategory(task.linkedCategoryId, null) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            } else if (!task.isDefault) {
                                IconButton(
                                    onClick = { viewModel.deleteDailyTask(task.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "حذف",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (idx < dailyTasks.lastIndex) {
                            HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        // 6. Quick Utility Strip (Direct entry to Library & Smart Reminders)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WirdCard(modifier = Modifier.weight(1f), onClick = onOpenLibrary) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text("مكتبتي", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "المفضلة والقوائم",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                WirdCard(modifier = Modifier.weight(1f), onClick = onOpenReminders) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.NotificationsNone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text("التذكير الذكي", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "الأذكار والصلاة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            DailyHistorySheetContent(history = history)
        }
    }

    if (showAddTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("إضافة مهمة إلى وردي اليوم") },
            text = {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    placeholder = { Text("مثال: صلاة الضحى أو ورد قراءة صفحتين") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addCustomDailyTask(newTaskTitle)
                        newTaskTitle = ""
                        showAddTaskDialog = false
                    }
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun TopIconPill(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalWirdExtraColors.current.subtleBorder)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DailyHistorySheetContent(history: List<DailyHistoryRow>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("سجل الأيام السابقة (١٤ يوماً)", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(14.dp))
        LazyColumn(
            modifier = Modifier.height(360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(history, key = { it.dateKey }) { row ->
                val pct = if (row.totalTasks == 0) 0 else (row.completedTasks * 100) / row.totalTasks
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ArabicFormatters.formatShortDate(row.dateKey),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "أذكار: ${ArabicFormatters.toArabicDigits(row.completedAdhkar)} · تسبيح: ${ArabicFormatters.toArabicDigits(row.tasbihCount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (pct >= 80) LocalWirdExtraColors.current.successContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (pct >= 100) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = LocalWirdExtraColors.current.onSuccessContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = "${ArabicFormatters.toArabicDigits(pct)}٪",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (pct >= 80) LocalWirdExtraColors.current.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
