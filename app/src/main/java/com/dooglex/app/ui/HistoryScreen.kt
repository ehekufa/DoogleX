package com.dooglex.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dooglex.app.model.HistoryEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.TimeZone

/**
 * Full local search history: replay a phrase, pin the ones used every day, delete a
 * single entry. Pinned entries stay above the recency order.
 */
@Composable
fun HistoryScreen(
    history: List<HistoryEntry>,
    historyEnabled: Boolean,
    onSearch: (String) -> Unit,
    onRemove: (HistoryEntry) -> Unit,
    onTogglePinned: (HistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    onExploreClick: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Очистить историю?") },
            text = { Text("Все запросы будут удалены с этого устройства. Закладки останутся.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearHistory()
                    },
                ) { Text("Очистить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Отмена") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Text("История", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = when {
                        !historyEnabled -> "Локальная история выключена в настройках"
                        history.isEmpty() -> "Здесь появятся ваши запросы"
                        else -> "${homeSubtitle(history.size)} только на этом устройстве"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (history.isEmpty()) {
            item {
                HistoryEmptyState(
                    historyEnabled = historyEnabled,
                    onExploreClick = onExploreClick,
                )
            }
            return@LazyColumn
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Нажмите, чтобы повторить. Удерживайте — закрепить или удалить.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { confirmClear = true }) {
                    Text("Очистить")
                }
            }
        }

        items(history, key = { it.query }) { entry ->
            HistoryRow(
                entry = entry,
                onSearch = { onSearch(entry.query) },
                onRemove = { onRemove(entry) },
                onTogglePinned = { onTogglePinned(entry) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onSearch: () -> Unit,
    onRemove: () -> Unit,
    onTogglePinned: () -> Unit,
) {
    var actionsOpen by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSearch),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (entry.pinned) Icons.Filled.PushPin else Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.query,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = historyMeta(entry),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { actionsOpen = true }, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Outlined.PushPin,
                    contentDescription = "Действия с запросом",
                    modifier = Modifier.size(18.dp),
                    tint = if (entry.pinned) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (actionsOpen) {
        ModalBottomSheet(
            onDismissRequest = { actionsOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
                Text(
                    text = entry.query,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = historyMeta(entry),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                HistorySheetAction(
                    icon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    title = "Повторить запрос",
                    onClick = {
                        actionsOpen = false
                        onSearch()
                    },
                )
                HistorySheetAction(
                    icon = {
                        Icon(
                            if (entry.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = null,
                        )
                    },
                    title = if (entry.pinned) "Открепить" else "Закрепить сверху",
                    onClick = {
                        actionsOpen = false
                        onTogglePinned()
                    },
                )
                HistorySheetAction(
                    icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                    title = "Удалить из истории",
                    destructive = true,
                    onClick = {
                        actionsOpen = false
                        onRemove()
                    },
                )
            }
        }
    }
}

@Composable
private fun HistoryEmptyState(
    historyEnabled: Boolean,
    onExploreClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                if (historyEnabled) Icons.Outlined.History else Icons.Outlined.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = if (historyEnabled) "Пока пусто" else "История выключена",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (historyEnabled) {
                    "Каждый запрос сохраняется на телефоне и остаётся доступен офлайн. " +
                        "Запросы не покидают устройство."
                } else {
                    "Включите «Локальную историю» в настройках, чтобы возвращаться " +
                        "к прошлым запросам. Без неё запросы не сохраняются."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onExploreClick) { Text("Перейти к поиску") }
        }
    }
}

@Composable
private fun HistorySheetAction(
    icon: @Composable () -> Unit,
    title: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val color = if (destructive) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides color) {
            icon()
        }
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

/** "1 запрос", "2 запроса", "5 запросов". */
internal fun homeSubtitle(count: Int): String {
    val lastTwo = count % 100
    val last = count % 10
    val word = when {
        lastTwo in 11..14 -> "запросов"
        last == 1 -> "запрос"
        last in 2..4 -> "запроса"
        else -> "запросов"
    }
    return "$count $word"
}

/** "3 раза · сегодня" style summary under the phrase. */
internal fun historyMeta(entry: HistoryEntry, now: Long = System.currentTimeMillis()): String {
    val count = entry.hits.coerceAtLeast(1)
    val lastTwo = count % 100
    val last = count % 10
    val hits = when {
        lastTwo in 11..14 -> "$count раз"
        last == 1 -> "$count раз"
        last in 2..4 -> "$count раза"
        else -> "$count раз"
    }
    val day = entry.lastUsedAt.takeIf { it > 0 }?.let { relativeDay(it, now) }
    return if (day == null) hits else "$hits · $day"
}

/** Human day label in the device time zone: today, yesterday, N days ago, date. */
internal fun relativeDay(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val zone = TimeZone.getDefault().toZoneId()
    val day = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(day, today)
    return when {
        days <= 0L -> "сегодня"
        days == 1L -> "вчера"
        days < 7L -> "$days дн. назад"
        else -> DateTimeFormatter.ofPattern("d MMMM", Locale("ru")).format(day)
    }
}
