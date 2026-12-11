package com.dooglex.app.ui

import com.dooglex.app.model.HistoryEntry
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class HistoryMetaTest {
    private val originalZone = TimeZone.getDefault()

    @Before
    fun useFixedZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(originalZone)
    }

    @Test
    fun `pluralises Russian hit counters`() {
        assertEquals("1 раз", historyMeta(HistoryEntry("a", hits = 1)))
        assertEquals("3 раза", historyMeta(HistoryEntry("a", hits = 3)))
        assertEquals("5 раз", historyMeta(HistoryEntry("a", hits = 5)))
        assertEquals("11 раз", historyMeta(HistoryEntry("a", hits = 11)))
        assertEquals("21 раз", historyMeta(HistoryEntry("a", hits = 21)))
        assertEquals("22 раза", historyMeta(HistoryEntry("a", hits = 22)))
    }

    @Test
    fun `labels today and yesterday in the device zone`() {
        val now = 1_700_000_000_000L
        assertEquals("сегодня", relativeDay(now, now))
        assertEquals("вчера", relativeDay(now - DAY, now))
        assertEquals("3 дн. назад", relativeDay(now - 3 * DAY, now))
    }

    @Test
    fun `older entries fall back to a date`() {
        val now = 1_700_000_000_000L
        val label = relativeDay(now - 40 * DAY, now)

        // 40 days before the fixed timestamp, formatted as "d MMMM".
        assertEquals(java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale("ru"))
            .format(java.time.Instant.ofEpochMilli(now - 40 * DAY).atZone(java.time.ZoneId.of("UTC"))), label)
    }

    @Test
    fun `entries without a timestamp show only the counter`() {
        assertEquals("2 раза", historyMeta(HistoryEntry("a", hits = 2, lastUsedAt = 0L)))
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
    }
}
