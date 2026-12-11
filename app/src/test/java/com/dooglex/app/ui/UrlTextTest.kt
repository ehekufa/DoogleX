package com.dooglex.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlTextTest {
    @Test
    fun `accepts https and http links and upgrades the latter`() {
        assertEquals("https://example.org/path?q=1", UrlText.supportedOrNull("https://example.org/path?q=1"))
        assertEquals("https://example.org/path", UrlText.supportedOrNull("http://example.org/path"))
        assertEquals("https://example.org/path", UrlText.supportedOrNull("  https://example.org/path  "))
    }

    @Test
    fun `accepts bare hosts with a real top-level domain`() {
        assertEquals("https://github.com/ehekufa/DoogleX", UrlText.supportedOrNull("github.com/ehekufa/DoogleX"))
        assertEquals("https://example.org", UrlText.supportedOrNull("example.org"))
        assertEquals("https://xn--80ak6aa92e.com", UrlText.supportedOrNull("пример.com"))
    }

    @Test
    fun `rejects text, local files and unsupported schemes`() {
        assertNull(UrlText.supportedOrNull("погода в Франкфурте"))
        assertNull(UrlText.supportedOrNull("file:///etc/passwd"))
        assertNull(UrlText.supportedOrNull("content://contacts/1"))
        assertNull(UrlText.supportedOrNull("javascript:alert(1)"))
        assertNull(UrlText.supportedOrNull("ftp://example.org/file"))
        assertNull(UrlText.supportedOrNull("localhost:8080"))
        assertNull(UrlText.supportedOrNull(""))
        assertNull(UrlText.supportedOrNull("https://example.org/a b"))
    }

    @Test
    fun `builds an encoded web search`() {
        assertEquals("https://duckduckgo.com/?q=DoogleX%20browser", UrlText.searchUrl("DoogleX browser"))
        assertEquals("https://duckduckgo.com/?q=%D0%BF%D0%BE%D0%B3%D0%BE%D0%B4%D0%B0", UrlText.searchUrl("  погода "))
    }
}
