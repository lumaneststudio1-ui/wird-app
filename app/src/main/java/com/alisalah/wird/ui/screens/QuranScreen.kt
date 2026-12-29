package com.alisalah.wird.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.wird.data.model.QuranAyah
import com.alisalah.wird.data.model.ReciterOption
import com.alisalah.wird.share.DhikrCardRenderer
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.components.WirdTopBar
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.LocalWirdExtraColors
import com.alisalah.wird.ui.theme.QuranFontFamily

@Composable
fun QuranScreen(
    viewModel: WirdViewModel,
    onOpenSection: (sectionId: String) -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val extras = LocalWirdExtraColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.statusBarsPadding()) {
                Text("القرآن الكريم", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "سور وآيات مختارة للأذكار بالرسم العثماني والتفسير الميسّر الموثّق (بدون نت)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReciterOption.entries.forEach { rec ->
                        FilterChip(
                            selected = settings.reciter == rec,
                            onClick = { viewModel.setReciter(rec) },
                            label = { Text(rec.arabicName, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        }

        itemsIndexed(viewModel.quranCatalog.sections, key = { _, s -> s.id }) { _, section ->
            val downloaded = remember(settings.reciter, audioState.cachedBytes) {
                viewModel.audioManager.isSectionDownloaded(settings.reciter, section)
            }
            val isDownloading = audioState.downloadingSectionId == section.id

            WirdCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenSection(section.id) }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(section.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = section.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (downloaded) extras.successContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (downloaded) "صوت محفوظ" else "${ArabicFormatters.toArabicDigits(section.ayahs.size)} آية",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (downloaded) extras.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = section.timing,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (isDownloading) {
                        LinearProgressIndicator(
                            progress = { audioState.downloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
    viewModel: WirdViewModel,
    sectionId: String,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val settings by viewModel.settings.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val extras = LocalWirdExtraColors.current

    val section = viewModel.quranCatalog.sectionsById[sectionId] ?: return
    var focusMode by remember { mutableStateOf(false) }
    var selectedAyahForTafsir by remember { mutableStateOf<QuranAyah?>(null) }

    val isDownloaded = remember(settings.reciter, audioState.cachedBytes) {
        viewModel.audioManager.isSectionDownloaded(settings.reciter, section)
    }
    val isDownloading = audioState.downloadingSectionId == section.id
    val isPlayingSection = (audioState.isPlaying || audioState.isBuffering) && audioState.activeQuranSectionId == section.id

    LaunchedEffect(section.id) {
        viewModel.recordLastQuran(section.id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedVisibility(visible = !focusMode) {
            Column {
                WirdTopBar(
                    title = section.title,
                    subtitle = "${section.subtitle} · اضغط أي آية للتفسير والاستماع",
                    onBack = {
                        viewModel.audioManager.stopAll()
                        onBack()
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (isPlayingSection) {
                                    viewModel.audioManager.stopAll()
                                } else {
                                    viewModel.audioManager.playQuranAyah(
                                        section = section,
                                        ayahIndex = 0,
                                        reciter = settings.reciter,
                                        continuous = true
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isPlayingSection) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل التلاوة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!isDownloading && !isDownloaded) {
                                    viewModel.downloadQuranSection(section)
                                } else if (isDownloaded) {
                                    viewModel.showMessage("تلاوة ${section.title} محفوظة للعمل دون إنترنت.")
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                                contentDescription = "حفظ الصوت بدون نت",
                                tint = if (isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { focusMode = true }) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "وضع التركيز")
                        }
                    }
                )

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { audioState.downloadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        strokeCap = StrokeCap.Round
                    )
                }

                if (isPlayingSection && audioState.modeLabel.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "يتلو: ${audioState.modeLabel} · آية ${ArabicFormatters.toArabicDigits(audioState.activeAyahNumber ?: 1)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TextButton(onClick = { viewModel.audioManager.stopAll() }) {
                                Text("إيقاف")
                            }
                        }
                    }
                }
            }
        }

        if (focusMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(section.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { focusMode = false }) { Text("إنهاء التركيز") }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!focusMode && section.virtue.isNotBlank()) {
                item {
                    WirdCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(section.virtue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                Text(
                                    "${section.source} · ${section.grade}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (section.showBismillahHeader) {
                item {
                    Text(
                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        fontFamily = QuranFontFamily,
                        fontSize = (24f * settings.fontScale).sp,
                        color = extras.goldAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }
            }

            itemsIndexed(section.ayahs, key = { _, a -> a.numberInSurah }) { index, ayah ->
                val isCurrentAyah = audioState.activeQuranSectionId == section.id &&
                    audioState.activeAyahNumber == ayah.numberInSurah

                WirdCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (isCurrentAyah) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    borderColor = if (isCurrentAyah) MaterialTheme.colorScheme.primary else extras.subtleBorder,
                    onClick = { selectedAyahForTafsir = ayah }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${ayah.text}  ﴿${ArabicFormatters.toArabicDigits(ayah.numberInSurah)}﴾",
                            fontFamily = QuranFontFamily,
                            fontSize = (25f * settings.fontScale).sp,
                            lineHeight = (48f * settings.fontScale).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!focusMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "اضغط للتفسير الميسّر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = {
                                        viewModel.audioManager.playQuranAyah(
                                            section = section,
                                            ayahIndex = index,
                                            reciter = settings.reciter,
                                            continuous = false
                                        )
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentAyah && audioState.isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "تلاوة الآية",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedAyahForTafsir?.let { ayah ->
        val ayahIndex = section.ayahs.indexOfFirst { it.numberInSurah == ayah.numberInSurah }.coerceAtLeast(0)
        ModalBottomSheet(
            onDismissRequest = { selectedAyahForTafsir = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${section.title} · الآية ${ArabicFormatters.toArabicDigits(ayah.numberInSurah)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = ayah.text,
                    fontFamily = QuranFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 40.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                HorizontalDivider(color = extras.subtleBorder)
                Text(
                    text = "التفسير الميسّر (مجمع الملك فهد)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = ayah.tafsir,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.audioManager.playQuranAyah(
                                section = section,
                                ayahIndex = ayahIndex,
                                reciter = settings.reciter,
                                continuous = false
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("استماع (Media3)")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.audioManager.speakQuranAyahOfflineTts(
                                section = section,
                                ayahNumber = ayah.numberInSurah,
                                text = ayah.text,
                                ttsSpeed = settings.ttsSpeed
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("نطق بدون نت")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString("${ayah.text}\n(${section.title}: ${ayah.numberInSurah})"))
                            viewModel.showMessage("تم نسخ الآية")
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("نسخ")
                    }
                    TextButton(
                        onClick = {
                            DhikrCardRenderer.shareAsImage(
                                context = context,
                                title = section.title,
                                body = "﴿ ${ayah.text} ﴾",
                                source = "${section.title} · الآية ${ArabicFormatters.toArabicDigits(ayah.numberInSurah)}",
                                isQuran = true,
                                palette = settings.palette,
                                isDark = isDark
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاركة كصورة")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
