package app.ocmobile.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ocmobile.data.HomeWidget
import app.ocmobile.data.I18n
import app.ocmobile.data.ShareInbox
import app.ocmobile.data.Widgets
import app.ocmobile.ui.Nav
import app.ocmobile.ui.Route
import app.ocmobile.ui.components.EmptyState
import app.ocmobile.ui.theme.Ic
import app.ocmobile.ui.theme.screenBackdrop
import app.ocmobile.ui.components.IconBtn
import app.ocmobile.ui.components.OcDialog
import app.ocmobile.ui.components.Pill
import app.ocmobile.ui.components.TopBar
import app.ocmobile.ui.components.Txt
import app.ocmobile.ui.components.WidgetCard
import app.ocmobile.ui.theme.Oc

/** Every widget the agent made: put on the home screen, changed in a chat, deleted. */
@Composable
fun WidgetsScreen(nav: Nav) {
    val all by Widgets.list.collectAsState()
    var drop by remember { mutableStateOf<HomeWidget?>(null) }
    fun say(text: String) { ShareInbox.pending.value = ShareInbox.Shared(text, emptyList()); nav.root(Route.Home) }
    Column(Modifier.fillMaxSize().screenBackdrop("WidgetsScreen")) {
        TopBar("Widgets", left = { IconBtn(Ic.Back, { nav.pop() }) })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (all.isEmpty()) {
                Spacer(Modifier.height(60.dp))
                EmptyState(Ic.Sections, "No widgets yet", "Say what you want on your home screen: the weather, a habit to tick off, days until something. The agent makes it.")
                Pill("Ask for a widget", { say(I18n.t("Make me a home screen widget: ")) })
            } else {
                all.forEach { w ->
                    androidx.compose.runtime.key(w.id) {
                        WidgetCard(w, w.size, fresh = false) {
                            IconBtn(Ic.Edit, { say(I18n.t("Change my widget") + " \"${w.title}\" (${w.path}): ") })
                            IconBtn(Ic.Trash, { drop = w })
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Pill("Ask for a widget", { say(I18n.t("Make me a home screen widget: ")) }, filled = false)
            }
        }
    }
    drop?.let { w ->
        OcDialog("Delete this widget?", { drop = null }, "Delete", { Widgets.delete(w.id); drop = null }, danger = true) {
            Txt("If it is on your home screen, its spot there becomes empty.", Modifier.fillMaxWidth(), size = 15.sp, color = Oc.c.textDim, lineHeight = 21.sp)
        }
    }
}
