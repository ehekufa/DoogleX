package com.dooglex.app.model

/**
 * One search phrase kept on the device. [lastUsedAt] is epoch millis and
 * [hits] counts how often the phrase was searched, newest first in the UI.
 */
data class HistoryEntry(
    val query: String,
    val lastUsedAt: Long = 0L,
    val hits: Int = 1,
    val pinned: Boolean = false,
)
