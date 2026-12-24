package app.ocmobile.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ocmobile.Graph
import app.ocmobile.api.Part
import app.ocmobile.api.long
import app.ocmobile.api.obj
import app.ocmobile.api.str
import app.ocmobile.data.Haptics
import app.ocmobile.data.HomeWidget
import app.ocmobile.data.I18n
import app.ocmobile.data.PhoneBridge
import app.ocmobile.data.Widgets
import app.ocmobile.ui.theme.Ic
import app.ocmobile.ui.theme.Mo
import app.ocmobile.ui.theme.Oc
import app.ocmobile.ui.theme.rememberMotionEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A widget the agent made on this phone. In a chat of a computer it's an ordinary step: there is no page here to show. */
fun isWidget(p: Part) = p.type == "tool" && p.raw.str("tool") == "${PhoneBridge.NAME}_${Widgets.TOOL}" && !Graph.devices.isRemote && p.raw.obj("state")?.str("status") != "error"

fun widgetPath(p: Part): String = p.raw.obj("state")?.obj("input")?.str("path").orEmpty()

@Composable
fun WidgetPart(p: Part) {
    val all by Widgets.list.collectAsState()
    val state = p.raw.obj("state")
    val busy = state?.str("status").let { it == "running" || it == "pending" }
    val w = widgetPath(p).takeIf { it.isNotBlank() }?.let { path -> all.firstOrNull { it.id == Widgets.idOf(path) } }
    val fresh = System.currentTimeMillis() - (state?.obj("time")?.long("end") ?: 0) < 6_000
    if (w == null && !busy) {
        Txt("This widget was deleted", Modifier.padding(vertical = 8.dp), size = 14.sp, color = Oc.c.textDim)
        return
    }
    WidgetCard(w.takeIf { !busy }, state?.obj("input")?.str("size") ?: w?.size ?: "wide", fresh)
}

/** The widget as it will look, on a piece of a home screen, with the button that puts it there. */
@Composable
fun WidgetCard(w: HomeWidget?, size: String, fresh: Boolean, more: @Composable RowScope.() -> Unit = {}) {
    val c = Oc.c
    val motion = rememberMotionEnabled()
    val scope = rememberCoroutineScope()
    val onHome by Widgets.onHome.collectAsState()
    val (bw, bh) = Widgets.box(w?.size ?: size)
    // 0 the cloud is at work, 1 the widget has come out of it
    val open = remember(w == null) { Animatable(if (w != null && (!fresh || !motion)) 1f else 0f) }
    val lift = remember { Animatable(0f) }
    val pic = widgetPicture(w)
    androidx.compose.runtime.LaunchedEffect(pic != null) { if (pic != null && open.value < 1f) open.animateTo(1f, spring(0.62f, 380f)) }

    Column(Modifier.padding(top = 4.dp, bottom = 10.dp).fillMaxWidth().clip(Oc.round(20.dp)).background(c.surface)) {
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.widthIn(max = bw.dp).fillMaxWidth().aspectRatio(bw / bh.toFloat()), contentAlignment = Alignment.Center) {
                val o = open.value
                if (o < 1f) Box(
                    Modifier.fillMaxSize().graphicsLayer { alpha = (1f - o * 1.6f).coerceIn(0f, 1f) }.clip(Oc.round(24.dp)).background(c.surfaceHigh),
                    contentAlignment = Alignment.Center,
                ) { MiniCloudIcon(56.dp, MiniMood.Idle) }
                pic?.let {
                    Image(
                        it, w?.title,
                        Modifier.fillMaxSize().graphicsLayer {
                            val s = (0.6f + 0.4f * o) * (1f + 0.05f * lift.value)
                            scaleX = s; scaleY = s; alpha = (o * 3f).coerceIn(0f, 1f); translationY = -14.dp.toPx() * lift.value
                            transformOrigin = TransformOrigin.Center
                        },
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 18.dp, end = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt(w?.title ?: I18n.t("Making the widget"), size = 16.sp, raw = true, maxLines = 1)
                w?.let { Txt(under(it), size = 13.sp, color = c.textDim, raw = true, modifier = Modifier.padding(top = 2.dp)) }
            }
            if (w != null) {
                Spacer(Modifier.width(10.dp))
                if (w.id in onHome) { Ico(Ic.Check, tint = c.ok, size = 18.dp); Spacer(Modifier.width(6.dp)); Txt("On the home screen", size = 14.sp, color = c.textDim); Spacer(Modifier.width(8.dp)) }
                else SmallButton("Add to home screen", {
                    scope.launch {
                        Haptics.tick()
                        // it is picked up first, the way a finger lifts an icon, then the phone asks
                        if (motion) lift.animateTo(1f, tween(Mo.SMALL, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
                        if (!Widgets.ask(w)) Graph.chats.toasts.tryEmit("Hold an empty spot on your home screen, tap Widgets and pick cl0udly there")
                        lift.animateTo(0f, spring(0.7f, 400f))
                    }
                }, filled = true)
                more()
            }
        }
    }
}

private fun under(w: HomeWidget): String = when {
    w.every <= 0 -> I18n.t(when (w.size) { "small" -> "Small"; "large" -> "Large"; else -> "Wide" })
    w.every % 60 == 0 -> I18n.t("Updates every ${w.every / 60} h")
    else -> I18n.t("Updates every ${w.every} min")
}

@Composable
private fun widgetPicture(w: HomeWidget?): ImageBitmap? {
    val b by produceState<ImageBitmap?>(null, w?.id, w?.version) {
        value = w?.let { withContext(Dispatchers.IO) { BitmapFactory.decodeFile(Widgets.shot(it.id).path)?.asImageBitmap() } }
    }
    return b
}
