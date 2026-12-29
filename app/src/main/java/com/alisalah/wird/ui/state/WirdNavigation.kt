package com.alisalah.wird.ui.state

enum class BottomTab(val key: String, val label: String) {
    HOME("home", "وردي"),
    ADHKAR("adhkar", "الأذكار"),
    TASBIH("tasbih", "المسبحة"),
    QURAN("quran", "القرآن"),
    PRAYER("prayer", "المواقيت")
}

sealed interface WirdRoute {
    data object MainTabs : WirdRoute
    data class DhikrReader(
        val categoryId: String? = null,
        val customListId: Long? = null,
        val favoritesOnly: Boolean = false,
        val initialDhikrId: String? = null,
        val titleOverride: String? = null
    ) : WirdRoute

    data class QuranReader(val sectionId: String) : WirdRoute
    data object Library : WirdRoute
    data object Reminders : WirdRoute
    data object Settings : WirdRoute
}
