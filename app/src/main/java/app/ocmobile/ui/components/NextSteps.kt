package app.ocmobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ocmobile.ui.theme.Oc

/**
 * What to do next, offered by the cloud after a finished piece of work. The agent ends such a reply with a ```next
 * block, one message of yours per line; the block itself is never shown, its lines become buttons that send them.
 */
object NextSteps {
    const val INSTRUCTION = "After you finish a piece of work (made or changed files, set something up, researched something), end the reply " + // i18n-ignore
        "with a ```next block: one to three lines, each a short message (at most 6 words, in the user's language, written as the user's " + // i18n-ignore
        "own instruction to you, never as a question) for the most useful next step in this very work. The app shows them as buttons and opens files by itself, so don't offer to open anything. Don't mention the block. " + // i18n-ignore
        "Leave it out for small talk, plain answers, questions to the user and unfinished work." // i18n-ignore

    private val block = Regex("\\n*```next[ \\t]*\\n([\\s\\S]*?)(```|\\z)")

    fun of(text: String): List<String> = block.findAll(text).lastOrNull()?.takeIf { it.groupValues[2].isNotEmpty() }?.groupValues?.get(1)?.lines().orEmpty()
        .map { it.trim().removePrefix("- ").removePrefix("* ").replace(Regex("^\\d+[.)] "), "").trim('"', '`', ' ') }
        .filter { it.length in 2..80 }
        // small models offer to open what the app already shows
        .filterNot { l -> listOf("open ", "открой ", "открыть ", "abrir ", "abra ", "buka ", "打开").any { l.startsWith(it, ignoreCase = true) } } // i18n-ignore
       .distinct().take(3)

    /** The reply without the block, for copying, reading aloud and sharing. */
    fun strip(text: String): String = if ("```next" !in text) text else text.replace(block, "").trimEnd() // i18n-ignore
}

@Composable
fun NextStepsRow(steps: List<String>, onPick: (String) -> Unit) {
    val c = Oc.c
    Row(Modifier.padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.Top) {
        if (Oc.look.id == "cloud") { Column(Modifier.padding(top = 11.dp)) { MiniCloudIcon(30.dp, MiniMood.Idle) }; Spacer(Modifier.width(14.dp)) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.forEach { s ->
                Txt(s, Modifier.clip(Oc.round(18.dp)).background(c.surface).border(1.dp, c.border, Oc.round(18.dp)).tap(scale = 0.97f) { onPick(s) }.padding(horizontal = 16.dp, vertical = 10.dp), size = 15.sp, raw = true)
            }
        }
    }
}
