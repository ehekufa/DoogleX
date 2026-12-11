package com.dooglex.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dooglex.app.ui.DoogleXApp
import com.dooglex.app.ui.DoogleXViewModel
import com.dooglex.app.ui.linkFromIntent
import com.dooglex.app.ui.textSearchQuery
import com.dooglex.app.ui.theme.DoogleXTheme

class MainActivity : ComponentActivity() {
    /** A link or phrase received from another app while this activity is alive. */
    private val incoming = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readIncomingIntent(intent)
        setContent {
            val doogleXViewModel: DoogleXViewModel = viewModel()
            val uiState by doogleXViewModel.uiState.collectAsState()
            val pendingIncoming by incoming

            DoogleXTheme(
                themeMode = uiState.themeMode,
                interfaceStyle = uiState.interfaceStyle,
                accentPalette = uiState.accentPalette,
                textScale = uiState.textScale,
            ) {
                DoogleXApp(
                    state = uiState,
                    onQueryChange = doogleXViewModel::onQueryChange,
                    onSearch = doogleXViewModel::search,
                    onLoadMoreGoogle = doogleXViewModel::loadMoreGoogleResults,
                    onBackToHome = doogleXViewModel::backToSearchHome,
                    onTabSelected = doogleXViewModel::selectTab,
                    onToggleSaved = doogleXViewModel::toggleSaved,
                    onHistoryEnabledChange = doogleXViewModel::setHistoryEnabled,
                    onSafeSearchChange = doogleXViewModel::setSafeSearchEnabled,
                    onDohEnabledChange = doogleXViewModel::setDohEnabled,
                    onDohProviderChange = doogleXViewModel::setDohProvider,
                    onGoogleSearchConfigSave = doogleXViewModel::setGoogleSearchConfig,
                    onThemeModeChange = doogleXViewModel::setThemeMode,
                    onInterfaceStyleChange = doogleXViewModel::setInterfaceStyle,
                    onAccentPaletteChange = doogleXViewModel::setAccentPalette,
                    onTextScaleChange = doogleXViewModel::setTextScale,
                    onCompactResultsChange = doogleXViewModel::setCompactResults,
                    onShowSuggestionsChange = doogleXViewModel::setShowSuggestions,
                    onWebSettingsChange = doogleXViewModel::setWebSettings,
                    onResetCustomization = doogleXViewModel::resetCustomization,
                    onClearHistory = doogleXViewModel::clearHistory,
                    onRemoveHistoryEntry = doogleXViewModel::removeHistoryEntry,
                    onToggleHistoryPinned = { entry ->
                        doogleXViewModel.setHistoryPinned(entry, !entry.pinned)
                    },
                    onDismissSuggestions = doogleXViewModel::dismissSuggestions,
                    incomingQuery = pendingIncoming,
                    onIncomingQueryHandled = { incoming.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIncomingIntent(intent)
    }

    /**
     * Text from ACTION_PROCESS_TEXT / ACTION_SEND becomes a search, a single link is opened
     * in the in-app browser. External files and unsupported schemes are ignored.
     */
    private fun readIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val link = linkFromIntent(intent)
        if (link != null) {
            startActivity(WebActivity.createIntent(this, link))
            // Only plain text reaches the search screen through the launcher.
            if (intent.action != Intent.ACTION_SEND) return
        }
        incoming.value = textSearchQuery(intent)
    }
}
