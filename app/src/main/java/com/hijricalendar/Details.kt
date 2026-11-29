@file:OptIn(ExperimentalMaterial3Api::class)

package com.hijricalendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate

/** Read-only view of an event, with Edit and Delete in the top bar. Delete asks for confirmation. */
@Composable
fun EventDetails(
    s: Settings,
    e: EventEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val start = LocalDate.ofEpochDay(e.startDay)
    val end = LocalDate.ofEpochDay(e.endDay)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = s.t("Close", "إغلاق")) }
                    Spacer(Modifier.weight(1f))
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    IconButton(onClick = { shareEvent(ctx, e) }) { Icon(Icons.Default.Share, contentDescription = s.t("Share", "مشاركة")) }
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = s.t("Edit", "تعديل")) }
                    IconButton(onClick = { confirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = s.t("Delete", "حذف"), tint = cs.error)
                    }
                }
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(16.dp).background(eventColor(e.color), CircleShape))
                        Text(
                            e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp),
                        )
                    }

                    Field(s.t("When", "الموعد")) {
                        Text(s.fullDate(start), fontWeight = FontWeight.SemiBold)
                        s.secondaryText(start)?.let { Text(it, color = cs.onSurfaceVariant) }
                        if (e.allDay) {
                            if (e.endDay > e.startDay) Text(s.t("until ", "حتى ") + s.fullDate(end))
                            else Text(s.t("All day", "طوال اليوم"))
                        } else if (e.endDay > e.startDay) {
                            Text(s.timeText(e.startMin) + "  →  " + s.fullDate(end) + " " + s.timeText(e.endMin))
                        } else {
                            Text(s.timeText(e.startMin) + " – " + s.timeText(e.endMin))
                        }
                    }
                    if (e.repeat != "NONE") Field(s.t("Repeat", "التكرار")) { Text(s.repeatLabel(e.repeat)) }
                    if (e.reminderList.isNotEmpty()) Field(s.t("Reminders", "التذكيرات")) {
                        Column { e.reminderList.forEach { Text(s.reminderLabel(it, e.allDay)) } }
                    }
                    if (e.location.isNotBlank()) Field(s.t("Location", "الموقع")) { LinkText(e.location) }
                    if (e.notes.isNotBlank()) Field(s.t("Notes", "ملاحظات")) { LinkText(e.notes) }
                }
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(s.t("Delete this event?", "حذف هذا الحدث؟")) },
            text = {
                Text(
                    if (e.repeat != "NONE") s.t("All repeats of “${e.title}” will be deleted. This can’t be undone.", "ستُحذف كل تكرارات «${e.title}». لا يمكن التراجع.")
                    else s.t("“${e.title}” will be deleted. This can’t be undone.", "سيتم حذف «${e.title}». لا يمكن التراجع.")
                )
            },
            confirmButton = {
                TextButton(onClick = { confirm = false; onDelete() }) {
                    Text(s.t("Delete", "حذف"), color = cs.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(s.t("Cancel", "إلغاء")) } },
        )
    }
}

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

private val URL_RE = Regex("""(https?://|www\.)[^\s<>"']+""", RegexOption.IGNORE_CASE)

/** Text whose web links (meeting URLs, etc.) are tappable. */
@Composable
internal fun LinkText(text: String) {
    val uri = LocalUriHandler.current
    val color = MaterialTheme.colorScheme.primary
    val styles = TextLinkStyles(SpanStyle(color = color, textDecoration = TextDecoration.Underline))
    val annotated = remember(text, color) {
        buildAnnotatedString {
            var last = 0
            for (m in URL_RE.findAll(text)) {
                val raw = m.value.trimEnd('.', ',', ';', ')', '!', '?')
                append(text.substring(last, m.range.first))
                val url = if (raw.startsWith("www.", true)) "https://$raw" else raw
                withLink(LinkAnnotation.Url(url, styles) { runCatching { uri.openUri(url) } }) { append(raw) }
                last = m.range.first + raw.length
            }
            append(text.substring(last))
        }
    }
    Text(annotated)
}

/** Shares an event as an .ics file, so it opens in Google Calendar, Outlook, or this app on another phone. */
internal fun shareEvent(ctx: android.content.Context, e: EventEntity) {
    runCatching {
        val dir = java.io.File(ctx.cacheDir, "shared").apply { mkdirs() }
        val name = e.title.replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().take(40).ifBlank { "event" }
        val f = java.io.File(dir, "$name.ics")
        f.writeText(Ics.write(e))
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            putExtra(android.content.Intent.EXTRA_SUBJECT, e.title)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(android.content.Intent.createChooser(send, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
