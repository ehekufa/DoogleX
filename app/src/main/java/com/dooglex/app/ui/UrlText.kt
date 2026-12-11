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
            return BrowserAddress.directUrlOrNull(value)
        }
        if (value.any(Char::isWhitespace)) return null
        if (!bareHost.containsMatchIn(value)) return null
        // URI keeps non-ASCII hosts; toASCIIString() only escapes the path, so the host
        // is converted to punycode explicitly.
        val candidate = runCatching { URI("https://$value") }.getOrNull() ?: return null
        val host = candidate.host ?: return null
        val asciiHost = runCatching { IDN.toASCII(host) }.getOrNull() ?: return null
        if (asciiHost.isBlank()) return null
        val port = if (candidate.port > 0) ":${candidate.port}" else ""
        val tail = buildString {
            append(candidate.rawPath.orEmpty())
            append(candidate.rawQuery?.let { "?$it" }.orEmpty())
            append(candidate.rawFragment?.let { "#$it" }.orEmpty())
        }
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
