package com.alisalah.wird.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.wird.BuildConfig
import com.alisalah.wird.data.model.ReciterOption
import com.alisalah.wird.data.model.WirdPalette
import com.alisalah.wird.data.model.WirdThemeMode
import com.alisalah.wird.ui.components.SectionHeading
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.components.WirdTopBar
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.DhikrFontFamily
import com.alisalah.wird.ui.theme.LocalWirdExtraColors
import java.time.LocalDate

@Composable
fun SettingsScreen(
    viewModel: WirdViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val extras = LocalWirdExtraColors.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        WirdTopBar(
            title = "الإعدادات والمظهر",
            subtitle = "السمات الهادئة · الخط · الصوت · النسخ الاحتياطي",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Themes & Appearance
            item { SectionHeading(title = "الهوية البصرية والسمات") }
            item {
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("الوضع اللوني", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WirdThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(mode.arabicName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.6f))
                        Text("السمة الهادئة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                        WirdPalette.entries.forEach { palette ->
                            val selected = settings.palette == palette
                            val (swatchA, swatchB) = when (palette) {
                                WirdPalette.SAKINA -> Color(0xFF1B5E4A) to Color(0xFFF0EDE5)
                                WirdPalette.MIDAD -> Color(0xFF18181B) to Color(0xFFD4B37A)
                                WirdPalette.SAHAR -> Color(0xFF243B55) to Color(0xFFD8B68A)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else extras.subtleBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.setPalette(palette) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(swatchA)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(swatchB)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(palette.arabicName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            palette.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Typography & Reading Experience
            item { SectionHeading(title = "القراءة والخط العربي") }
            item {
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                            fontFamily = DhikrFontFamily,
                            fontSize = (22f * settings.fontScale).sp,
                            lineHeight = (36f * settings.fontScale).sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("حجم الخط", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${ArabicFormatters.toArabicDigits((settings.fontScale * 100).toInt())}٪",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.fontScale,
                            onValueChange = { viewModel.setFontScale(it) },
                            valueRange = 0.85f..1.45f
                        )

                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                        SettingSwitchRow(
                            title = "الاهتزاز الهادئ عند العدّ والتسبيح",
                            checked = settings.hapticEnabled,
                            onCheckedChange = { viewModel.setHapticEnabled(it) }
                        )
                        SettingSwitchRow(
                            title = "الانتقال التلقائي للذكر التالي عند الإتمام",
                            checked = settings.autoAdvanceDhikr,
                            onCheckedChange = { viewModel.setAutoAdvance(it) }
                        )
                        SettingSwitchRow(
                            title = "إظهار المصدر والفضل ودرجة الحديث",
                            checked = settings.showScholarlyNotes,
                            onCheckedChange = { viewModel.setShowScholarlyNotes(it) }
                        )
                    }
                }
            }

            // 3. Audio & Offline Cache
            item { SectionHeading(title = "الصوت والتلاوات بدون نت (Media3)") }
            item {
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("القارئ الافتراضي للقرآن الكريم", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReciterOption.entries.forEach { rec ->
                                FilterChip(
                                    selected = settings.reciter == rec,
                                    onClick = { viewModel.setReciter(rec) },
                                    label = { Text(rec.arabicName, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("سرعة القراءة الصوتية للأذكار (بدون نت)", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${ArabicFormatters.toArabicDigits((settings.ttsSpeed * 100).toInt())}٪",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.ttsSpeed,
                            onValueChange = { viewModel.setTtsSpeed(it) },
                            valueRange = 0.65f..1.25f
                        )

                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("مساحة التلاوات المحفوظة محلياً", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    ArabicFormatters.formatBytes(audioState.cachedBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { viewModel.clearAudioCache() }) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تفريغ")
                            }
                        }
                    }
                }
            }

            // 4. Backup & Restore
            item { SectionHeading(title = "النسخ الاحتياطي والاستعادة") }
            item {
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "احفظ مفضلاتك وقوائمك الخاصة وسجل التسبيح وإنجازاتك اليومية وإعداداتك في ملف JSON خاص بك دون أي حساب سحابي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    exportLauncher.launch("wird-backup-${LocalDate.now()}.json")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تصدير نسخة")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("استعادة")
                            }
                        }
                    }
                }
            }

            // 5. Privacy & Authenticity Info
            item {
                WirdCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("وِرد — v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "خصوصية كاملة: لا يتطلب التطبيق إنشاء حساب ولا يجمع أي بيانات شخصية، ويعمل دون إنترنت 100٪ في الأذكار والمسبحة والقرآن والمواقيت والقبلة. جميع النصوص موثّقة من المصحف الشريف بالرسم العثماني والتفسير الميسّر والسنة النبوية الصحيحة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
