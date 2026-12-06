@file:OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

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
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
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

    val tn = tones()
    val col = eventColor(e.color)
    val header = androidx.compose.ui.graphics.lerp(col, cs.background, if (tn.dark) 0.78f else 0.84f)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // The page grows out of the event row that was tapped, and shrinks back into it when closed.
    val rv = rememberReveal(320)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { rv.close(); onDismiss() } }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize().reveal(rv), color = cs.background) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // ---- tinted header: back, actions, title
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(header)
                        .statusBarsPadding()
                        .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 22.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = close) { Icon(Ic.back, contentDescription = s.t("Back", "رجوع"), modifier = Modifier.size(24.dp)) }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { shareEvent(ctx, e) }) { Icon(Ic.share, contentDescription = s.t("Share", "مشاركة"), modifier = Modifier.size(22.dp)) }
                        IconButton(onClick = onEdit) { Icon(Ic.edit, contentDescription = s.t("Edit", "تعديل"), modifier = Modifier.size(22.dp)) }
                        IconButton(onClick = { confirm = true }) {
                            Icon(Ic.trash, contentDescription = s.t("Delete", "حذف"), tint = cs.error, modifier = Modifier.size(22.dp))
                        }
                    }
                    Row(Modifier.padding(start = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(col, CircleShape))
                        Text(
                            if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin),
                            fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Text(
                        e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                        fontFamily = Amiri, fontSize = 40.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }

                Column(
                    Modifier.padding(16.dp).navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DCard {
                        val whenSub = buildString {
                            if (!e.allDay) {
                                append(s.timeText(e.startMin)); append(" – ")
                                if (e.endDay > e.startDay) { append(s.primaryText(end)); append(" ") }
                                append(s.timeText(e.endMin))
                            } else if (e.endDay > e.startDay) {
                                append(s.t("until ", "حتى ")); append(s.primaryText(end))
                            } else append(s.t("All day", "طوال اليوم"))
                            s.secondaryText(start)?.let { append(" · "); append(it) }
                        }
                        DRow(Ic.clock, s.fullDate(start), whenSub, neutralTile = true)
                        if (e.repeat != "NONE") DRow(Ic.repeat, s.repeatLabel(e.repeat), null, neutralTile = true)
                        if (e.reminderList.isNotEmpty()) {
                            val r = e.reminderList.sorted()
                            DRow(
                                Ic.bell, s.reminderLabel(r.first(), e.allDay),
                                if (r.size > 1) r.drop(1).joinToString(s.t(", ", "، ")) { s.reminderLabel(it, e.allDay) } else null,
                                neutralTile = true,
                            )
                        }
                        if (e.location.isNotBlank()) {
                            Row(
                                Modifier.fillMaxWidth().rowLine().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                IconTile(Ic.pin, cs.surfaceVariant, cs.onSurface)
                                Box(Modifier.weight(1f)) { LinkText(e.location) }
                            }
                        }
                    }
                    if (e.notes.isNotBlank()) {
                        DCard {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Ic.note, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Text(s.t("Notes", "ملاحظات"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                                }
                                LinkText(e.notes)
                            }
                        }
                    }
                    // ---- on this day: the season and the star
                    val k = remember(start) { Stars.at(start) }
                    // The chips move under the label when they do not fit beside it.
                    androidx.compose.foundation.layout.FlowRow(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.surfaceVariant).padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(s.t("On this day", "في هذا اليوم"), fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f).align(Alignment.CenterVertically))
                        DChip(
                            SEASONS[k.season].name(s) + " · " + s.t("${s.num(k.seasonDay)} of ${s.num(k.seasonLen)}", "${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"),
                            tn.seaC, tn.sea, Ic.starFilled,
                        )
                        DChip(NAWHS[k.nawh].name(s), tn.stC, tn.st, Ic.moon)
                    }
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
