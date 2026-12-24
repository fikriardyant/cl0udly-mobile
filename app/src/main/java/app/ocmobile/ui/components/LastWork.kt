package app.ocmobile.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ocmobile.Graph
import app.ocmobile.data.I18n
import app.ocmobile.ui.theme.Ic
import app.ocmobile.ui.theme.Oc
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** When something happened, short: the time today, "Yesterday", the weekday within a week, the date before that. */
internal fun whenShort(at: Long, now: Long = System.currentTimeMillis()): String {
    if (at <= 0) return ""
    val loc = if (I18n.lang == "system") Locale.getDefault() else Locale.forLanguageTag(I18n.lang)
    fun day(t: Long) = java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
    fun f(p: String) = SimpleDateFormat(p, loc).format(Date(at))
    return when (day(now) - day(at)) { 0L -> f("HH:mm"); 1L -> I18n.t("Yesterday"); in 2L..6L -> f("EEE"); else -> f("d MMM") }
}

/** The page made last, with the chat it belongs to; null when there is none or either is gone. */
@Composable
internal fun rememberLastWork(): Pair<app.ocmobile.api.Session, File>? {
    val sessions by Graph.chats.sessions.collectAsState()
    val raw = Graph.prefs.lastPage
    return remember(raw, sessions) {
        val p = raw.split('\t'); if (p.size < 3 || Graph.devices.isRemote) return@remember null
        val s = sessions.firstOrNull { it.id == p[0] } ?: return@remember null
        File(p[1]).takeIf { it.isFile }?.let { s to it }
    }
}

/** Home for someone who already made something: go on with it, or start one of three things. */
@Composable
internal fun LastWork(s: app.ocmobile.api.Session, f: File, code: Boolean, typing: Boolean, onOpen: () -> Unit, onPick: (String) -> Unit) {
    val c = Oc.c
    LaunchedEffect(f.path, f.lastModified()) { PageShots.load(f) }
    val shot = PageShots.of(f)
    Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 16.dp)) {
        Txt("What shall we make?", Modifier.padding(start = 4.dp, bottom = 18.dp), size = 28.sp, weight = FontWeight.SemiBold)
        Column(Modifier.fillMaxWidth().clip(Oc.round(20.dp)).background(c.surface).tap(scale = 0.98f, onClick = onOpen)) {
            if (shot != null) Image(shot, null, Modifier.fillMaxWidth().aspectRatio(2.1f), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, top = 13.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt(s.displayTitle, size = 17.sp, weight = FontWeight.SemiBold, maxLines = 1)
                    Txt(whenShort(s.time.updated.takeIf { it > 0 } ?: s.time.created), size = 13.sp, color = c.textDim, maxLines = 1, raw = true)
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.height(40.dp).clip(Oc.pill).background(c.text).tap(scale = 0.96f, onClick = onOpen).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Txt("Continue", size = 15.sp, color = c.bg, weight = FontWeight.Medium)
                }
            }
        }
        // the rows stay in place while you type, only fainter: the page must not jump under the keyboard
        val ideas = remember(code) { ideasFor(code) }
        Column(Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp)) {
            ideas.forEachIndexed { i, t ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.6f)))
                Row(Modifier.fillMaxWidth().tap(enabled = !typing, scale = 1f) { onPick(I18n.t(t)) }.padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(t, Modifier.weight(1f), size = 16.sp, maxLines = 1, color = if (typing) c.textDim else c.text)
                    Ico(Ic.ChevronRight, tint = c.textDim, size = 18.dp)
                }
            }
        }
    }
}
