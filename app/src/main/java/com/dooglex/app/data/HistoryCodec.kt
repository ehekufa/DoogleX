package com.dooglex.app.data

import com.dooglex.app.model.HistoryEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serialisation and ordering rules for the local search history.
 *
 * Entries are objects (`query`, `lastUsedAt`, `hits`, `pinned`). History written by
 * earlier versions is a JSON array of plain strings and is still readable, so an
 * upgrade keeps the phrases the user already searched.
 */
internal object HistoryCodec {
    fun decode(raw: String?): List<HistoryEntry> = runCatching {
        val array = JSONArray(raw ?: "[]")
        buildList {
            for (index in 0 until array.length()) {
                val entry = when (val item = array.opt(index)) {
                    is JSONObject -> item.toEntry()
                    is String -> item.trim().takeIf { it.isNotEmpty() }
                        ?.let { HistoryEntry(query = it) }
                    else -> null
                } ?: continue
                if (entry.query.isNotBlank()) add(entry)
            }
        }
    }.getOrDefault(emptyList()).sortedHistory()

    fun encode(entries: List<HistoryEntry>): String = JSONArray().apply {
        entries.forEach { entry ->
            put(
                JSONObject()
                    .put("query", entry.query)
                    .put("lastUsedAt", entry.lastUsedAt)
                    .put("hits", entry.hits)
                    .put("pinned", entry.pinned),
            )
        }
    }.toString()

    /** Records [query]: hit counter grows, the phrase moves to the top, pin state survives. */
    fun record(
        existing: List<HistoryEntry>,
        query: String,
        now: Long,
        limit: Int,
    ): List<HistoryEntry> {
        val phrase = query.trim().take(MAX_QUERY_LENGTH)
        if (phrase.isEmpty()) return existing
        val previous = existing.firstOrNull { it.query.equals(phrase, true) }
        val updated = buildList {
            add(
                HistoryEntry(
                    query = phrase,
                    lastUsedAt = now,
                    hits = (previous?.hits ?: 0) + 1,
                    pinned = previous?.pinned ?: false,
                ),
            )
            addAll(existing.filterNot { it.query.equals(phrase, true) })
        }
        // Pinned phrases stay on top, the others are ordered by recency.
        return updated.sortedHistory().take(limit)
    }

    fun setPinned(entries: List<HistoryEntry>, query: String, pinned: Boolean): List<HistoryEntry> =
        entries.map { entry ->
            if (entry.query.equals(query, true)) entry.copy(pinned = pinned) else entry
        }.sortedHistory()

    fun remove(entries: List<HistoryEntry>, query: String): List<HistoryEntry> =
        entries.filterNot { it.query.equals(query, true) }

    private fun JSONObject.toEntry(): HistoryEntry? {
        val phrase = optString("query").trim().takeIf { it.isNotEmpty() } ?: return null
        return HistoryEntry(
            query = phrase,
            lastUsedAt = optLong("lastUsedAt"),
            hits = optInt("hits", 1).coerceAtLeast(1),
            pinned = optBoolean("pinned", false),
        )
    }

    private const val MAX_QUERY_LENGTH = 200
}

/** Pinned phrases first, then the most recently used ones. */
internal fun List<HistoryEntry>.sortedHistory(): List<HistoryEntry> =
    sortedWith(
        compareByDescending<HistoryEntry> { it.pinned }
            .thenByDescending { it.lastUsedAt },
    )
