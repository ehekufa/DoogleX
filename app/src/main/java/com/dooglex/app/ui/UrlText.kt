package com.dooglex.app.ui

import java.net.IDN
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Classifies plain text that arrives from the clipboard, the text selection menu or
 * another app. Only http/https URLs survive; everything else stays a search phrase.
 */
internal object UrlText {
    // A bare host is treated as a link only when its last label looks like a top-level
    // domain; letters and digits also cover internationalised domains (IDN).
    private val bareHost =
        Regex(
            "^[\\p{L}\\p{N}-]+(\\.[\\p{L}\\p{N}-]+)*\\.[\\p{L}]{2,24}(:\\d{1,5})?(?=[/?#]|$)",
        )
    private val httpScheme = Regex("^https?://", RegexOption.IGNORE_CASE)

    /** Returns the HTTPS form of [raw] or null when it is not a web address. */
    fun supportedOrNull(raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty() || value.length > MAX_URL_LENGTH) return null
        if (httpScheme.containsMatchIn(value)) {
            // ASCII addresses keep their exact path and query via the shared resolver.
            BrowserAddress.directUrlOrNull(value)?.let { return it }
            return normalizeHttps(value)
        }
        if (value.any(Char::isWhitespace)) return null
        if (!bareHost.containsMatchIn(value)) return null
        return normalizeHttps("https://$value")
    }

    /**
     * Rebuilds an HTTPS URL with a punycode host. java.net.URI rejects non-ASCII hosts,
     * so the authority is handled here and only the host is converted.
     */
    private fun normalizeHttps(raw: String): String? {
        // Raw spaces and control characters never belong in a link taken from other apps.
        if (raw.any { it.isWhitespace() || it.isISOControl() }) return null
        val schemeEnd = raw.indexOf("://")
        if (schemeEnd <= 0) return null
        val rest = raw.substring(schemeEnd + 3)
        val boundary = rest.indexOfFirst { it == '/' || it == '?' || it == '#' }
            .let { if (it < 0) rest.length else it }
        val authority = rest.substring(0, boundary)
        val tail = rest.substring(boundary)
        if (authority.isEmpty() || authority.contains('@')) return null

        val colon = authority.lastIndexOf(':')
        val hasPort = colon > 0 &&
            colon < authority.lastIndex &&
            authority.substring(colon + 1).all(Char::isDigit)
        val host = if (hasPort) authority.substring(0, colon) else authority
        val port = if (hasPort) authority.substring(colon) else ""
        if (!host.contains('.')) return null

        val asciiHost = runCatching { IDN.toASCII(host) }.getOrNull() ?: return null
        if (!asciiHost.contains('.')) return null
        return "https://$asciiHost$port$tail"
    }

    /** Builds the URL of a plain web search phrase. */
    fun searchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        return "$SEARCH_BASE$encoded"
    }

    private const val MAX_URL_LENGTH = 2_048
    private const val SEARCH_BASE = "https://duckduckgo.com/?q="
}
