package com.dooglex.app.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Actions available for a result without leaving the app: copy, share, open. */
internal enum class ResultAction {
    OPEN_IN_APP,
    OPEN_IN_NEW_TAB,
    COPY_LINK,
    SHARE,
    OPEN_EXTERNAL,
}

/**
 * Adds the "DoogleX" entry to the text selection menu of other apps and accepts
 * plain text they send to us. Both are read-only text: no file or storage access.
 */
internal fun Context.textSearchQuery(intent: Intent?): String? {
    if (intent == null) return null
    val raw = when (intent.action) {
        Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
        Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
        else -> null
    } ?: return null
    return raw.toString().normalizeIncomingText()
}

/** Returns a link passed through ACTION_VIEW / ACTION_SEND so it opens inside DoogleX. */
internal fun Context.linkFromIntent(intent: Intent?): String? {
    if (intent == null) return null
    val candidate = when (intent.action) {
        Intent.ACTION_VIEW -> intent.dataString
        Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        else -> null
    } ?: return null
    return candidate.toString().firstHttpUrlOrNull()
}

private fun String.normalizeIncomingText(): String =
    trim().replace(WHITESPACE, " ").take(MAX_INCOMING_TEXT)

private fun String.firstHttpUrlOrNull(): String? {
    val normalized = normalizeIncomingText()
    val directHost = BrowserAddress.directUrlOrNull(normalized)
    if (directHost != null) return directHost
    if (normalized.startsWith("http://", ignoreCase = true) ||
        normalized.startsWith("https://", ignoreCase = true)
    ) {
        return UrlText.supportedOrNull(normalized)
    }
    return normalized.split(' ').firstNotNullOfOrNull { token ->
        UrlText.supportedOrNull(token.trim().trimEnd(',', ';', '.', ')', '»', '"'))
    }
}

internal fun copyLink(context: Context, link: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (clipboard == null) {
        Toast.makeText(context, "Буфер обмена недоступен", Toast.LENGTH_SHORT).show()
        return
    }
    clipboard.setPrimaryClip(ClipData.newPlainText("DoogleX", link))
    Toast.makeText(context, "Ссылка скопирована", Toast.LENGTH_SHORT).show()
}

internal fun shareLink(context: Context, title: String, link: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, if (title.isBlank() || title == link) link else "$title\n$link")
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, "Поделиться ссылкой"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Не найдено приложение для отправки", Toast.LENGTH_SHORT).show()
    }
}

private val WHITESPACE = Regex("\\s+")
private const val MAX_INCOMING_TEXT = 2_000
