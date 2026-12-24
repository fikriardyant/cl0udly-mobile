package app.ocmobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ocmobile.ui.theme.Ic
import app.ocmobile.ui.theme.Oc

/** The chat's folder name beside the model pill in the top bar; display only. */
@Composable
fun ChatFolderBadge(name: String, modifier: Modifier = Modifier) {
    val c = Oc.c
    Row(
        modifier.clip(CircleShape).background(c.surfaceHigh.copy(alpha = 0.7f)).border(1.dp, c.border, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ico(Ic.Folder, tint = c.textDim, size = 13.dp)
        Spacer(Modifier.width(4.dp))
        Txt(name, modifier = Modifier.widthIn(max = 96.dp), size = 12.sp, color = c.textDim, maxLines = 1)
    }
}
