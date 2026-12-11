package com.dooglex.app.model

data class SearchResult(
    val title: String,
    val url: String,
    val domain: String,
    val snippet: String,
    val source: String = "Веб",
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class InterfaceStyle {
    CLASSIC,
    DOOGLEX,
}

enum class AccentPalette {
    LIME,
    SKY,
    CORAL,
    VIOLET,
    MINT,
    GRAPHITE,
}

enum class DohProvider {
    CLOUDFLARE,
    GOOGLE,
    QUAD9,
}

enum class AppTab {
    SEARCH,
    SAVED,
    HISTORY,
    STYLE,
    SETTINGS,
}

data class WebPageSettings(
    val textZoom: Int = 100,
    val imagesEnabled: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val desktopMode: Boolean = false,
    val forceDark: Boolean = false,
    val showPrivacyBar: Boolean = true,
    val blockTrackers: Boolean = true,
    val thirdPartyCookiesEnabled: Boolean = false,
    val keepSession: Boolean = false,
    val compatibilityMode: Boolean = true,
) {
    val trackerBlockingActive: Boolean
        get() = blockTrackers && !compatibilityMode

    val thirdPartyCookiesAllowed: Boolean
        get() = compatibilityMode || thirdPartyCookiesEnabled
}

sealed interface SearchUiState {
    data object Idle : SearchUiState

    data object Loading : SearchUiState

    data class Success(
        val results: List<SearchResult>,
        val googleNextStart: Int? = null,
        val googleError: String? = null,
        val loadingMore: Boolean = false,
        val loadMoreError: String? = null,
    ) : SearchUiState

    data class Error(val message: String) : SearchUiState
}

data class DoogleXUiState(
    val query: String = "",
    val activeQuery: String = "",
    val suggestions: List<String> = emptyList(),
    val selectedTab: AppTab = AppTab.SEARCH,
    val searchState: SearchUiState = SearchUiState.Idle,
    val history: List<HistoryEntry> = emptyList(),
    val savedResults: List<SearchResult> = emptyList(),
    val historyEnabled: Boolean = false,
    val safeSearchEnabled: Boolean = true,
    val dohEnabled: Boolean = true,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val googleApiKey: String = "",
    val googleSearchEngineId: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val interfaceStyle: InterfaceStyle = InterfaceStyle.CLASSIC,
    val accentPalette: AccentPalette = AccentPalette.LIME,
    val textScale: Float = 1f,
    val compactResults: Boolean = false,
    val showSuggestions: Boolean = true,
    val webSettings: WebPageSettings = WebPageSettings(),
)
