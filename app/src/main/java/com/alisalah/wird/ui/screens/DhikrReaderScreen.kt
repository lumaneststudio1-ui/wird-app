package com.alisalah.wird.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.wird.data.model.DhikrItem
import com.alisalah.wird.share.DhikrCardRenderer
import com.alisalah.wird.ui.components.HapticHelper
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.components.WirdTopBar
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.DhikrFontFamily
import com.alisalah.wird.ui.theme.LocalWirdExtraColors
import com.alisalah.wird.ui.theme.QuranFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DhikrReaderScreen(
    viewModel: WirdViewModel,
    categoryId: String?,
    customListId: Long?,
    favoritesOnly: Boolean,
    initialDhikrId: String?,
    titleOverride: String?,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsState()
    val progressMap by viewModel.todayDhikrProgress.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val customLists by viewModel.customLists.collectAsState()
    val customListItems by viewModel.customListItemsMap.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val extras = LocalWirdExtraColors.current

    val items: List<DhikrItem> = remember(categoryId, customListId, favoritesOnly, favoriteIds, customListItems) {
        when {
            favoritesOnly -> favoriteIds.mapNotNull { viewModel.adhkarCatalog.itemsById[it] }
            customListId != null -> customListItems[customListId].orEmpty()
                .mapNotNull { viewModel.adhkarCatalog.itemsById[it] }
            categoryId != null -> viewModel.adhkarCatalog.itemsByCategory[categoryId].orEmpty()
            else -> viewModel.adhkarCatalog.items
        }
    }

    val screenTitle = titleOverride ?: when {
        favoritesOnly -> "الأذكار المفضلة"
        customListId != null -> customLists.firstOrNull { it.id == customListId }?.name ?: "قائمة خاصة"
        categoryId != null -> viewModel.adhkarCatalog.categoriesById[categoryId]?.title ?: "الأذكار"
        else -> "الأذكار"
    }

    var focusMode by remember { mutableStateOf(false) }
    var listPickerForDhikrId by remember { mutableStateOf<String?>(null) }
    var audioImportDhikrId by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = audioImportDhikrId
        if (uri != null && id != null) {
            viewModel.importCustomAudioForDhikr(id, uri)
        }
        audioImportDhikrId = null
    }

    val startIndex = remember(items, initialDhikrId, categoryId) {
        if (items.isEmpty()) 0
        else if (initialDhikrId != null) {
            items.indexOfFirst { it.id == initialDhikrId }.takeIf { it >= 0 } ?: 0
        } else if (categoryId != null && settings.lastCategoryId == categoryId) {
            // Auto-resume first incomplete dhikr or last index
            val firstIncomplete = items.indexOfFirst { progressMap[it.id]?.completed != true }
            if (firstIncomplete >= 0) firstIncomplete
            else settings.lastDhikrIndex.coerceIn(0, items.lastIndex)
        } else {
            0
        }
    }

    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { items.size.coerceAtLeast(1) })

    LaunchedEffect(pagerState.currentPage, items) {
        val current = items.getOrNull(pagerState.currentPage)
        if (current != null && categoryId != null) {
            viewModel.recordLastRead(categoryId, current.id, pagerState.currentPage)
        }
    }

    val completedCount = items.count { progressMap[it.id]?.completed == true }
    val isCatAudioDownloaded = remember(items, audioState.cachedBytes) {
        viewModel.audioManager.isCategoryAdhkarDownloaded(items)
    }
    val isDownloadingCat = categoryId != null && audioState.downloadingSectionId == "cat_$categoryId"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedVisibility(visible = !focusMode) {
            Column {
                WirdTopBar(
                    title = screenTitle,
                    subtitle = if (items.isNotEmpty()) {
                        "أنجزت ${ArabicFormatters.toArabicDigits(completedCount)} من ${ArabicFormatters.toArabicDigits(items.size)}"
                    } else null,
                    onBack = {
                        viewModel.audioManager.stopAll()
                        onBack()
                    },
                    actions = {
                        if (categoryId != null) {
                            IconButton(
                                onClick = {
                                    if (!isDownloadingCat && !isCatAudioDownloaded) {
                                        viewModel.downloadCategoryAdhkar(categoryId)
                                    } else if (isCatAudioDownloaded) {
                                        viewModel.showMessage("صوتيات $screenTitle محفوظة بالفعل للعمل دون إنترنت.")
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isCatAudioDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                                    contentDescription = "حفظ صوتيات القسم بدون نت",
                                    tint = if (isCatAudioDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.setReaderListMode(!settings.readerListMode) }) {
                            Icon(
                                imageVector = if (settings.readerListMode) Icons.Rounded.ViewCarousel else Icons.Rounded.ViewAgenda,
                                contentDescription = "تبديل العرض"
                            )
                        }
                        IconButton(onClick = { focusMode = true }) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "وضع التركيز")
                        }
                        if (categoryId != null) {
                            IconButton(onClick = { viewModel.resetCategoryProgress(categoryId) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "تصفير القسم")
                            }
                        }
                    }
                )
                if (isDownloadingCat) {
                    LinearProgressIndicator(
                        progress = { audioState.downloadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 2.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        strokeCap = StrokeCap.Round
                    )
                }
                if ((audioState.isPlaying || audioState.isBuffering) && audioState.activeDhikrId != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = audioState.modeLabel.ifBlank { "جارٍ التشغيل الصوتي…" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TextButton(onClick = { viewModel.audioManager.stopAll() }) {
                                Text("إيقاف")
                            }
                        }
                    }
                }
                if (items.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { completedCount.toFloat() / items.size.coerceAtLeast(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        if (focusMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "وضع التركيز · ${ArabicFormatters.toArabicDigits(pagerState.currentPage + 1)} / ${ArabicFormatters.toArabicDigits(items.size)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { focusMode = false }) {
                    Text("إنهاء التركيز")
                }
            }
        }

        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "لا توجد أذكار في هذه القائمة حالياً.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (settings.readerListMode && !focusMode) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    val currentCount = progressMap[item.id]?.currentCount ?: 0
                    val isDone = progressMap[item.id]?.completed == true
                    val isFav = item.id in favoriteIds
                    val isSpeaking = audioState.isPlaying && audioState.activeDhikrId == item.id
                    val isBufferingAudio = audioState.isBuffering && audioState.activeDhikrId == item.id

                    DhikrCardItem(
                        item = item,
                        currentCount = currentCount,
                        isDone = isDone,
                        isFavorite = isFav,
                        isSpeaking = isSpeaking,
                        isBufferingAudio = isBufferingAudio,
                        showNotes = settings.showScholarlyNotes,
                        fontScale = settings.fontScale,
                        focusMode = false,
                        onTapCount = {
                            if (!isDone) {
                                val nextIsDone = currentCount + 1 >= item.repeatCount
                                if (nextIsDone) HapticHelper.success(context, settings.hapticEnabled)
                                else HapticHelper.tick(context, settings.hapticEnabled)
                                viewModel.incrementDhikr(item)
                            }
                        },
                        onResetSingle = { viewModel.resetDhikr(item.id) },
                        onToggleFav = { viewModel.toggleFavorite(item.id) },
                        onAddToList = { listPickerForDhikrId = item.id },
                        onToggleAudio = {
                            viewModel.audioManager.togglePlayDhikr(item, settings.ttsSpeed)
                        },
                        onAttachAudio = {
                            audioImportDhikrId = item.id
                            audioPicker.launch(arrayOf("audio/*"))
                        },
                        onCopy = {
                            clipboard.setText(AnnotatedString("${item.title}\n${item.text}\n(${item.source})"))
                            viewModel.showMessage("تم نسخ الذكر مع مصدره")
                        },
                        onShareImage = {
                            DhikrCardRenderer.shareAsImage(
                                context = context,
                                title = item.title,
                                body = item.text,
                                source = "${item.source} · ${item.grade}",
                                isQuran = item.isQuran,
                                palette = settings.palette,
                                isDark = isDark
                            )
                        }
                    )
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val item = items[page]
                val currentCount = progressMap[item.id]?.currentCount ?: 0
                val isDone = progressMap[item.id]?.completed == true
                val isFav = item.id in favoriteIds
                val isSpeaking = audioState.isPlaying && audioState.activeDhikrId == item.id
                val isBufferingAudio = audioState.isBuffering && audioState.activeDhikrId == item.id

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = if (focusMode) Alignment.Center else Alignment.TopCenter
                    ) {
                        DhikrCardItem(
                            item = item,
                            currentCount = currentCount,
                            isDone = isDone,
                            isFavorite = isFav,
                            isSpeaking = isSpeaking,
                            isBufferingAudio = isBufferingAudio,
                            showNotes = settings.showScholarlyNotes && !focusMode,
                            fontScale = settings.fontScale,
                            focusMode = focusMode,
                            onTapCount = {
                                if (!isDone) {
                                    val nextIsDone = currentCount + 1 >= item.repeatCount
                                    if (nextIsDone) HapticHelper.success(context, settings.hapticEnabled)
                                    else HapticHelper.tick(context, settings.hapticEnabled)
                                    viewModel.incrementDhikr(item) {
                                        if (settings.autoAdvanceDhikr && page < items.lastIndex) {
                                            scope.launch {
                                                delay(340L)
                                                pagerState.animateScrollToPage(page + 1)
                                            }
                                        }
                                    }
                                }
                            },
                            onResetSingle = { viewModel.resetDhikr(item.id) },
                            onToggleFav = { viewModel.toggleFavorite(item.id) },
                            onAddToList = { listPickerForDhikrId = item.id },
                            onToggleAudio = {
                                viewModel.audioManager.togglePlayDhikr(item, settings.ttsSpeed)
                            },
                            onAttachAudio = {
                                audioImportDhikrId = item.id
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            onCopy = {
                                clipboard.setText(AnnotatedString("${item.title}\n${item.text}\n(${item.source})"))
                                viewModel.showMessage("تم نسخ الذكر مع مصدره")
                            },
                            onShareImage = {
                                DhikrCardRenderer.shareAsImage(
                                    context = context,
                                    title = item.title,
                                    body = item.text,
                                    source = "${item.source} · ${item.grade}",
                                    isQuran = item.isQuran,
                                    palette = settings.palette,
                                    isDark = isDark
                                )
                            }
                        )
                    }

                    // Bottom Tactile Counter Dock
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${ArabicFormatters.toArabicDigits(page + 1)} / ${ArabicFormatters.toArabicDigits(items.size)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        DhikrCounterButton(
                            current = currentCount,
                            target = item.repeatCount,
                            isDone = isDone,
                            onClick = {
                                if (!isDone) {
                                    val nextIsDone = currentCount + 1 >= item.repeatCount
                                    if (nextIsDone) HapticHelper.success(context, settings.hapticEnabled)
                                    else HapticHelper.tick(context, settings.hapticEnabled)
                                    viewModel.incrementDhikr(item) {
                                        if (settings.autoAdvanceDhikr && page < items.lastIndex) {
                                            scope.launch {
                                                delay(340L)
                                                pagerState.animateScrollToPage(page + 1)
                                            }
                                        }
                                    }
                                }
                            }
                        )

                        if (currentCount > 0) {
                            TextButton(onClick = { viewModel.resetDhikr(item.id) }) {
                                Text("إعادة")
                            }
                        } else {
                            Spacer(Modifier.width(56.dp))
                        }
                    }
                }
            }
        }
    }

    listPickerForDhikrId?.let { dhikrId ->
        ModalBottomSheet(
            onDismissRequest = { listPickerForDhikrId = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("إضافة إلى قائمة خاصة", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                if (customLists.isEmpty()) {
                    Text(
                        text = "لم تنشئ قوائم خاصة بعد. أنشئ قائمة من قسم «مكتبتي» ثم أضف إليها ما تشاء.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customLists.forEach { list ->
                        val included = dhikrId in customListItems[list.id].orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.toggleItemInCustomList(list.id, dhikrId) }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(list.name, style = MaterialTheme.typography.bodyLarge)
                            if (included) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DhikrCardItem(
    item: DhikrItem,
    currentCount: Int,
    isDone: Boolean,
    isFavorite: Boolean,
    isSpeaking: Boolean,
    isBufferingAudio: Boolean,
    showNotes: Boolean,
    fontScale: Float,
    focusMode: Boolean,
    onTapCount: () -> Unit,
    onResetSingle: () -> Unit,
    onToggleFav: () -> Unit,
    onAddToList: () -> Unit,
    onToggleAudio: () -> Unit,
    onAttachAudio: () -> Unit,
    onCopy: () -> Unit,
    onShareImage: () -> Unit
) {
    val extras = LocalWirdExtraColors.current
    val remaining = (item.repeatCount - currentCount).coerceAtLeast(0)

    WirdCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTapCount
            ),
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = if (isDone) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else extras.subtleBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (focusMode) 28.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDone) extras.successContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (isDone) "مكتمل ✓" else "المتبقي ${ArabicFormatters.toArabicDigits(remaining)} / ${ArabicFormatters.toArabicDigits(item.repeatCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDone) extras.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.bismillah.isNotBlank()) {
                Text(
                    text = item.bismillah,
                    fontFamily = if (item.isQuran) QuranFontFamily else DhikrFontFamily,
                    fontSize = (16f * fontScale).sp,
                    color = extras.goldAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = item.text,
                fontFamily = if (item.isQuran) QuranFontFamily else DhikrFontFamily,
                fontSize = (23f * fontScale).sp,
                lineHeight = (40f * fontScale).sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            if (showNotes) {
                HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.7f))

                if (item.virtue.isNotBlank()) {
                    Text(
                        text = item.virtue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${item.source} · ${item.grade}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!focusMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onToggleAudio, modifier = Modifier.size(38.dp)) {
                            if (isBufferingAudio) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                    contentDescription = "قراءة صوتية",
                                    tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(onClick = onAttachAudio, modifier = Modifier.size(38.dp)) {
                            Icon(
                                Icons.Rounded.AudioFile,
                                contentDescription = "ربط ملف صوتي محلي",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(onClick = onToggleFav, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "مفضلة",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onAddToList, modifier = Modifier.size(38.dp)) {
                            Icon(
                                Icons.Rounded.BookmarkAdd,
                                contentDescription = "إضافة إلى قائمة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onCopy, modifier = Modifier.size(38.dp)) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "نسخ",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onShareImage, modifier = Modifier.size(38.dp)) {
                            Icon(
                                Icons.Rounded.Image,
                                contentDescription = "مشاركة كصورة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (currentCount > 0) {
                            IconButton(onClick = onResetSingle, modifier = Modifier.size(38.dp)) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "إعادة",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DhikrCounterButton(
    current: Int,
    target: Int,
    isDone: Boolean,
    onClick: () -> Unit
) {
    val progress = (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val remaining = (target - current).coerceAtLeast(0)

    Surface(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (isDone) LocalWirdExtraColors.current.successContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalWirdExtraColors.current.subtleBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(66.dp)) {
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            if (isDone) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "مكتمل",
                    tint = LocalWirdExtraColors.current.onSuccessContainer,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Text(
                    text = ArabicFormatters.toArabicDigits(remaining),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
