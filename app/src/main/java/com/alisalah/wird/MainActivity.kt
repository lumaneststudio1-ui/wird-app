package com.alisalah.wird

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alisalah.wird.reminders.ReminderConstants
import com.alisalah.wird.ui.screens.AdhkarScreen
import com.alisalah.wird.ui.screens.DhikrReaderScreen
import com.alisalah.wird.ui.screens.HomeScreen
import com.alisalah.wird.ui.screens.LibraryScreen
import com.alisalah.wird.ui.screens.PrayerScreen
import com.alisalah.wird.ui.screens.QuranReaderScreen
import com.alisalah.wird.ui.screens.QuranScreen
import com.alisalah.wird.ui.screens.RemindersScreen
import com.alisalah.wird.ui.screens.SettingsScreen
import com.alisalah.wird.ui.screens.TasbihScreen
import com.alisalah.wird.ui.state.BottomTab
import com.alisalah.wird.ui.state.WirdRoute
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.LocalWirdExtraColors
import com.alisalah.wird.ui.theme.WirdTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val viewModel: WirdViewModel by viewModels()
    private val deepLinkFlow = MutableStateFlow<Pair<String?, String?>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            WirdTheme(palette = settings.palette, themeMode = settings.themeMode) { isDark ->
                LaunchedEffect(isDark) {
                    val style = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                WirdRootApp(
                    viewModel = viewModel,
                    isDark = isDark,
                    deepLinkFlow = deepLinkFlow
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val category = intent.getStringExtra(ReminderConstants.EXTRA_TARGET_CATEGORY)
        val tab = intent.getStringExtra(ReminderConstants.EXTRA_TARGET_TAB)
        if (category != null || tab != null) {
            deepLinkFlow.value = tab to category
        }
    }
}

@Composable
private fun WirdRootApp(
    viewModel: WirdViewModel,
    isDark: Boolean,
    deepLinkFlow: MutableStateFlow<Pair<String?, String?>?>
) {
    var selectedTab by remember { mutableStateOf(BottomTab.HOME) }
    val backStack = remember { mutableStateListOf<WirdRoute>(WirdRoute.MainTabs) }
    val currentRoute = backStack.lastOrNull() ?: WirdRoute.MainTabs

    val snackbarHostState = remember { SnackbarHostState() }
    val statusMsg by viewModel.statusMessage.collectAsState()
    val audioState by viewModel.audioState.collectAsState()
    val pendingDeepLink by deepLinkFlow.collectAsState()

    fun pushRoute(route: WirdRoute) {
        backStack.add(route)
    }

    fun popRoute() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    LaunchedEffect(pendingDeepLink) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        val (tabKey, categoryId) = link
        when (tabKey) {
            "prayer" -> {
                backStack.clear()
                backStack.add(WirdRoute.MainTabs)
                selectedTab = BottomTab.PRAYER
            }
            "tasbih" -> {
                backStack.clear()
                backStack.add(WirdRoute.MainTabs)
                selectedTab = BottomTab.TASBIH
            }
            "quran" -> {
                backStack.clear()
                backStack.add(WirdRoute.MainTabs)
                selectedTab = BottomTab.QURAN
            }
            else -> {
                if (!categoryId.isNullOrBlank()) {
                    backStack.clear()
                    backStack.add(WirdRoute.MainTabs)
                    backStack.add(WirdRoute.DhikrReader(categoryId = categoryId))
                }
            }
        }
        deepLinkFlow.value = null
    }

    LaunchedEffect(statusMsg) {
        val msg = statusMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    LaunchedEffect(audioState.errorMessage) {
        val err = audioState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(err)
        viewModel.audioManager.clearError()
    }

    BackHandler(enabled = backStack.size > 1 || selectedTab != BottomTab.HOME) {
        if (backStack.size > 1) {
            viewModel.audioManager.stopAll()
            popRoute()
        } else if (selectedTab != BottomTab.HOME) {
            selectedTab = BottomTab.HOME
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute is WirdRoute.MainTabs) {
                WirdFloatingBottomBar(
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (val route = currentRoute) {
                is WirdRoute.MainTabs -> {
                    Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
                        when (tab) {
                            BottomTab.HOME -> HomeScreen(
                                viewModel = viewModel,
                                onStartCategory = { catId, dhikrId ->
                                    pushRoute(WirdRoute.DhikrReader(categoryId = catId, initialDhikrId = dhikrId))
                                },
                                onOpenPrayerTab = { selectedTab = BottomTab.PRAYER },
                                onOpenTasbihTab = { selectedTab = BottomTab.TASBIH },
                                onOpenLibrary = { pushRoute(WirdRoute.Library) },
                                onOpenReminders = { pushRoute(WirdRoute.Reminders) },
                                onOpenSettings = { pushRoute(WirdRoute.Settings) }
                            )

                            BottomTab.ADHKAR -> AdhkarScreen(
                                viewModel = viewModel,
                                onOpenCategory = { catId, dhikrId ->
                                    pushRoute(WirdRoute.DhikrReader(categoryId = catId, initialDhikrId = dhikrId))
                                },
                                onOpenFavorites = {
                                    pushRoute(WirdRoute.DhikrReader(favoritesOnly = true, titleOverride = "الأذكار المفضلة"))
                                },
                                onOpenLibrary = { pushRoute(WirdRoute.Library) }
                            )

                            BottomTab.TASBIH -> TasbihScreen(viewModel = viewModel)

                            BottomTab.QURAN -> QuranScreen(
                                viewModel = viewModel,
                                onOpenSection = { secId -> pushRoute(WirdRoute.QuranReader(secId)) }
                            )

                            BottomTab.PRAYER -> PrayerScreen(viewModel = viewModel)
                        }
                    }
                }

                is WirdRoute.DhikrReader -> DhikrReaderScreen(
                    viewModel = viewModel,
                    categoryId = route.categoryId,
                    customListId = route.customListId,
                    favoritesOnly = route.favoritesOnly,
                    initialDhikrId = route.initialDhikrId,
                    titleOverride = route.titleOverride,
                    isDark = isDark,
                    onBack = { popRoute() }
                )

                is WirdRoute.QuranReader -> QuranReaderScreen(
                    viewModel = viewModel,
                    sectionId = route.sectionId,
                    isDark = isDark,
                    onBack = { popRoute() }
                )

                is WirdRoute.Library -> LibraryScreen(
                    viewModel = viewModel,
                    isDark = isDark,
                    onBack = { popRoute() },
                    onOpenCategoryAt = { catId, dhikrId ->
                        pushRoute(WirdRoute.DhikrReader(categoryId = catId, initialDhikrId = dhikrId))
                    },
                    onOpenFavoritesReader = {
                        pushRoute(WirdRoute.DhikrReader(favoritesOnly = true, titleOverride = "الأذكار المفضلة"))
                    },
                    onOpenCustomListReader = { listId, listName ->
                        pushRoute(WirdRoute.DhikrReader(customListId = listId, titleOverride = listName))
                    }
                )

                is WirdRoute.Reminders -> RemindersScreen(
                    viewModel = viewModel,
                    onBack = { popRoute() }
                )

                is WirdRoute.Settings -> SettingsScreen(
                    viewModel = viewModel,
                    onBack = { popRoute() }
                )
            }
        }
    }
}

@Composable
private fun WirdFloatingBottomBar(
    selected: BottomTab,
    onSelect: (BottomTab) -> Unit
) {
    val extras = LocalWirdExtraColors.current
    Surface(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, extras.subtleBorder),
        tonalElevation = 0.dp
    ) {
        NavigationBar(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            tonalElevation = 0.dp
        ) {
            val items = listOf(
                BottomTab.HOME to Icons.Rounded.Home,
                BottomTab.ADHKAR to Icons.Rounded.AutoStories,
                BottomTab.TASBIH to Icons.Rounded.TouchApp,
                BottomTab.QURAN to Icons.Rounded.MenuBook,
                BottomTab.PRAYER to Icons.Rounded.Mosque
            )
            items.forEach { (tab, icon) ->
                val isSelected = tab == selected
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(icon, contentDescription = tab.label, modifier = Modifier.size(22.dp)) },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}
