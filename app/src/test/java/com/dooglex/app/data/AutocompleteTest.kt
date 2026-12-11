package com.dooglex.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AutocompleteTest {
    @Test
    fun `Wikipedia OpenSearch keeps titles in provider order`() {
        val json = """
            ["погод", ["погода", "погода в Москве", "погодные явления"],
             ["", "", ""], ["https://ru.wikipedia.org/wiki/Погода"]]
        """.trimIndent()

        assertEquals(
            listOf("погода", "погода в Москве", "погодные явления"),
            WikipediaOpenSearchParser.parse(json).map { it.title },
        )
    }

    @Test
    fun `Mojeek suggestions decode plus separated queries`() {
        val json = """["kotlin", ["kotlin tutorial", "kotlin coroutines", "kotlin playground"]]"""

        assertEquals(
            listOf("kotlin tutorial", "kotlin coroutines", "kotlin playground"),
            MojeekSuggestParser.parse(json).map { it.title },
        )
    }

    @Test
    fun `broken suggestion payloads are ignored`() {
        assertEquals(emptyList<String>(), WikipediaOpenSearchParser.parse("""{}""").map { it.title })
        assertEquals(emptyList<String>(), WikipediaOpenSearchParser.parse("""["q"]""").map { it.title })
        assertEquals(emptyList<String>(), MojeekSuggestParser.parse("""<html>""").map { it.title })
        assertEquals(emptyList<String>(), MojeekSuggestParser.parse("""["q"]""").map { it.title })
    }

    @Test
    fun `dedupe drops blanks, repeats and overlong phrases`() {
        val phrases = listOf(
            " Kotlin ",
            "",
            "kotlin",
            "Kotlin",
            " ",
            "K" .repeat(200),
            "Compose",
        )

        assertEquals(listOf("Kotlin", "Compose"), MetaSearchResultMerger.dedupeSuggestions(phrases, 10))
    }

    @Test
    fun `dedupe respects the limit`() {
        val phrases = (1..10).map { "query $it" }
        assertEquals(3, MetaSearchResultMerger.dedupeSuggestions(phrases, 3).size)
    }
}
