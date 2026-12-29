package com.alisalah.wird.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alisalah.wird.share.DhikrCardRenderer
import com.alisalah.wird.ui.components.SectionHeading
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.components.WirdTopBar
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.WirdViewModel

@Composable
fun LibraryScreen(
    viewModel: WirdViewModel,
    isDark: Boolean,
    onBack: () -> Unit,
    onOpenCategoryAt: (categoryId: String, dhikrId: String?) -> Unit,
    onOpenFavoritesReader: () -> Unit,
    onOpenCustomListReader: (listId: Long, listName: String) -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val customLists by viewModel.customLists.collectAsState()
    val listItems by viewModel.customListItemsMap.collectAsState()

    val favoriteItems = remember(favoriteIds) {
        favoriteIds.mapNotNull { viewModel.adhkarCatalog.itemsById[it] }
    }
    val lastDhikr = viewModel.adhkarCatalog.itemsById[settings.lastDhikrId]
    val lastCategory = viewModel.adhkarCatalog.categoriesById[settings.lastCategoryId]

    var showCreateListDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var newListDesc by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        WirdTopBar(
            title = "مكتبتي",
            subtitle = "المفضلة · آخر ذكر قرأته · قوائمك الخاصة",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreateListDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "إنشاء قائمة خاصة")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Auto-Resume Last Read
            if (lastDhikr != null && lastCategory != null) {
                item {
                    SectionHeading(title = "آخر ذكر قرأته (استكمال تلقائي)")
                }
                item {
                    WirdCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenCategoryAt(lastCategory.id, lastDhikr.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lastDhikr.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${lastCategory.title} · اضغط للاستكمال من نفس الموضع",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. Custom Lists
            item {
                SectionHeading(
                    title = "قوائمي الخاصة (${ArabicFormatters.toArabicDigits(customLists.size)})",
                    actionLabel = "+ قائمة جديدة",
                    onAction = { showCreateListDialog = true }
                )
            }

            if (customLists.isEmpty()) {
                item {
                    WirdCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showCreateListDialog = true }
                    ) {
                        Text(
                            text = "أنشئ قوائم خاصة بك (مثل: أذكار الامتحان، أدعية الوالدين، أذكار قبل العمل) ثم أضف إليها أي ذكر من القارئ.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(customLists, key = { it.id }) { list ->
                    val count = listItems[list.id].orEmpty().size
                    WirdCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenCustomListReader(list.id, list.name) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(list.name, style = MaterialTheme.typography.titleMedium)
                                val sub = buildString {
                                    append("${ArabicFormatters.toArabicDigits(count)} ذكر")
                                    if (list.description.isNotBlank()) append(" · ${list.description}")
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCustomList(list.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف القائمة",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Favorites
            item {
                SectionHeading(
                    title = "الأذكار المفضلة (${ArabicFormatters.toArabicDigits(favoriteItems.size)})",
                    actionLabel = if (favoriteItems.isNotEmpty()) "قراءة الكل" else null,
                    onAction = if (favoriteItems.isNotEmpty()) onOpenFavoritesReader else null
                )
            }

            if (favoriteItems.isEmpty()) {
                item {
                    WirdCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "اضغط على أيقونة القلب بجانب أي ذكر لحفظه هنا والرجوع إليه سريعاً أو مشاركته كصورة أنيقة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(favoriteItems, key = { it.id }) { item ->
                    WirdCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenCategoryAt(item.categoryId, item.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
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
                            ) {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = "مشاركة كصورة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateListDialog) {
        AlertDialog(
            onDismissRequest = { showCreateListDialog = false },
            title = { Text("إنشاء قائمة أذكار خاصة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        label = { Text("اسم القائمة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newListDesc,
                        onValueChange = { newListDesc = it },
                        label = { Text("وصف مختصر (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createCustomList(newListName, newListDesc)
                        newListName = ""
                        newListDesc = ""
                        showCreateListDialog = false
                    }
                ) { Text("إنشاء") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateListDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
