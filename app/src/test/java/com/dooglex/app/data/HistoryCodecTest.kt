package com.dooglex.app.data

import com.dooglex.app.model.HistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryCodecTest {
    @Test
    fun `reads the legacy plain string format`() {
        val decoded = HistoryCodec.decode("""["погода","kotlin"]""")

        assertEquals(listOf("погода", "kotlin"), decoded.map { it.query })
        assertEquals(listOf(1, 1), decoded.map { it.hits })
        assertTrue(decoded.all { it.lastUsedAt == 0L })
    }

    @Test
    fun `round trips the object format`() {
        val entries = listOf(
            HistoryEntry("погода", lastUsedAt = 10L, hits = 3, pinned = true),
            HistoryEntry("kotlin", lastUsedAt = 20L, hits = 1),
        )

        val decoded = HistoryCodec.decode(HistoryCodec.encode(entries))

        assertEquals(entries, decoded)
    }

    @Test
    fun `survives broken JSON and empty values`() {
        assertEquals(emptyList<HistoryEntry>(), HistoryCodec.decode(null))
        assertEquals(emptyList<HistoryEntry>(), HistoryCodec.decode(""))
        assertEquals(emptyList<HistoryEntry>(), HistoryCodec.decode("{not json"))
        assertEquals(listOf("ok"), HistoryCodec.decode("""["", "  ", "ok"]""").map { it.query })
    }

    @Test
    fun `record bumps the counter and moves the phrase above older unpinned entries`() {
        val existing = listOf(
            HistoryEntry("older", lastUsedAt = 100L, hits = 5),
            HistoryEntry("Погода", lastUsedAt = 50L, hits = 2),
        )

        val updated = HistoryCodec.record(existing, "погода", now = 200L, limit = 10)

        assertEquals(listOf("погода", "older"), updated.map { it.query })
        assertEquals(3, updated.first { it.query == "погода" }.hits)
        assertEquals(200L, updated.first { it.query == "погода" }.lastUsedAt)
    }

    @Test
    fun `pinned entries stay above a freshly searched phrase`() {
        val existing = listOf(
            HistoryEntry("old", lastUsedAt = 100L, hits = 5, pinned = true),
            HistoryEntry("Погода", lastUsedAt = 50L, hits = 2),
        )

        val updated = HistoryCodec.record(existing, "погода", now = 200L, limit = 10)

        assertEquals(listOf("old", "погода"), updated.map { it.query })
        assertTrue(updated.first { it.query == "old" }.pinned)
    }

    @Test
    fun `record keeps a pin on the repeated phrase and respects the limit`() {
        val existing = listOf(HistoryEntry("pinned", lastUsedAt = 10L, hits = 1, pinned = true))

        val updated = HistoryCodec.record(existing, "pinned", now = 30L, limit = 10)

        assertEquals(1, updated.size)
        assertTrue(updated.single().pinned)
        assertEquals(2, updated.single().hits)

        val capped = HistoryCodec.record(
            existing = (0 until 5).map { HistoryEntry("q$it", lastUsedAt = it.toLong()) },
            query = "new",
            now = 100L,
            limit = 3,
        )
        assertEquals(3, capped.size)
        assertEquals("new", capped.first().query)
    }

    @Test
    fun `record ignores blank phrases`() {
        val existing = listOf(HistoryEntry("a", lastUsedAt = 1L))
        assertEquals(existing, HistoryCodec.record(existing, "   ", now = 5L, limit = 10))
    }

    @Test
    fun `pinning sorts the phrase above newer entries and unpinning restores recency`() {
        val entries = listOf(
            HistoryEntry("new", lastUsedAt = 300L),
            HistoryEntry("older", lastUsedAt = 100L),
        )

        val pinned = HistoryCodec.setPinned(entries, "older", true)
        assertEquals(listOf("older", "new"), pinned.map { it.query })
        assertTrue(pinned.first().pinned)

        val unpinned = HistoryCodec.setPinned(pinned, "Older", false)
        assertEquals(listOf("new", "older"), unpinned.map { it.query })
        assertFalse(unpinned.last().pinned)
    }

    @Test
    fun `remove is case insensitive within one phrase`() {
        val entries = listOf(HistoryEntry("Kotlin"), HistoryEntry("java"))

        assertEquals(listOf("java"), HistoryCodec.remove(entries, "kotlin").map { it.query })
    }
}
