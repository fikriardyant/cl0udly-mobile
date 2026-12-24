package app.ocmobile.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.RemoteViews
import app.ocmobile.Graph
import app.ocmobile.MainActivity
import app.ocmobile.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** A widget the agent made: one web page the phone's home screen shows as a picture ([WidgetPage]). */
@Serializable
data class HomeWidget(
    val id: String,
    val title: String,
    /** small 2×2, wide 4×2, large 4×4 cells; on the home screen it can be stretched. */
    val size: String,
    /** Minutes between redraws, 0 for only when tapped or made again. */
    val every: Int = 0,
    /** Where the agent keeps the page, to change it later. */
    val path: String = "",
    val made: Long = 0,
    /** Grows with each new picture, so what shows it looks again. */
    val version: Int = 0,
)

object Widgets {
    const val TOOL = "home_widget"
    const val TITLE = "Home screen widget"
    const val ACT_TAP = "app.ocmobile.WIDGET_TAP"
    const val ACT_TICK = "app.ocmobile.WIDGET_TICK"

    @Serializable
    private data class Spot(val widget: String, val drawn: Long = 0, val flip: Int = 0)

    @Serializable
    private data class State(val widgets: List<HomeWidget> = emptyList(), val placed: Map<Int, Spot> = emptyMap())

    private val json = Json { ignoreUnknownKeys = true }
    private val ctx: Context get() = Graph.app
    private val root get() = File(ctx.filesDir, "widgets")
    private val lock = Any()

    val list = MutableStateFlow<List<HomeWidget>>(emptyList())
    /** Which widgets stand on the home screen. */
    val onHome = MutableStateFlow<Set<String>>(emptySet())

    private var state: State = State()
        get() { if (!read) { read = true; field = runCatching { json.decodeFromString(State.serializer(), File(root, "state.json").readText()) }.getOrDefault(State()); publish(field) }; return field }
    private var read = false

    private fun publish(s: State) { list.value = s.widgets; onHome.value = s.placed.values.map { it.widget }.toSet() }

    private fun change(f: (State) -> State) = synchronized(lock) {
        state = f(state)
        root.mkdirs()
        File(root, "state.new").let { it.writeText(json.encodeToString(State.serializer(), state)); it.renameTo(File(root, "state.json")) }
        publish(state)
    }

    fun load() { synchronized(lock) { state } }

    fun byId(id: String) = synchronized(lock) { state.widgets.firstOrNull { it.id == id } }
    fun shot(id: String) = File(root, "$id/shot.png")
    private fun page(id: String) = File(root, "$id/page")

    /** Width and height in dp of the picture in the chat, about what the cells of a usual launcher give. */
    fun box(size: String): Pair<Int, Int> = when (size) { "small" -> 170 to 170; "large" -> 350 to 370; else -> 350 to 170 }

    /** The widget's name inside the app, from where its page lies: the same file made again is the same widget. */
    fun idOf(path: String): String {
        val p = path.trimEnd('/')
        val name = if (p.endsWith("/index.html")) p.removeSuffix("/index.html").substringAfterLast('/') else p.substringAfterLast('/').substringBeforeLast('.')
        return "w" + Integer.toHexString(p.hashCode()) + name.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.take(20)
    }

    // ---------- made by the agent ----------

    /** Takes the page the agent wrote, draws it and tells the agent what came out, so it can put it right itself. */
    suspend fun make(path: String, title: String, size: String, every: Int): String {
        val src = source(path)
        val id = idOf(path)
        val s = size.trim().lowercase().takeIf { it in setOf("small", "wide", "large") } ?: "wide"
        val new = File(root, "$id/page.new")
        withContext(Dispatchers.IO) { new.deleteRecursively(); copyPage(src, new) }
        val (w, h) = box(s)
        WidgetPage.close(id)
        val shot = WidgetPage.shoot(ctx, id, new, WidgetPage.px(ctx, w), WidgetPage.px(ctx, h))
        val peek = File(src.parentFile, "widget-preview.png")
        withContext(Dispatchers.IO) {
            peek.outputStream().use { shot.full.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (shot.empty) return@withContext
            page(id).deleteRecursively(); new.renameTo(page(id))
            shot(id).outputStream().use { WidgetPage.rounded(shot.full, radius()).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        val notes = shot.errors.joinToString("") { "\n- $it" }
        val seePeek = "The picture is in ${File(path).parent}/widget-preview.png, look at it if you can see images." // i18n-ignore
        if (shot.empty) { new.deleteRecursively(); error("The page came out empty, so the widget wasn't made. It must draw itself right away, without waiting for a click.$notes") } // i18n-ignore
        change { st ->
            val old = st.widgets.firstOrNull { it.id == id }
            st.copy(widgets = listOf(HomeWidget(id, title.trim().ifBlank { "Widget" }.take(40), s, if (every <= 0) 0 else every.coerceAtLeast(15), path, System.currentTimeMillis(), (old?.version ?: 0) + 1)) + st.widgets.filter { it.id != id }) // i18n-ignore
        }
        WidgetPage.close(id)
        val here = placedOf(id)
        if (here.isNotEmpty()) Graph.scope.launch { here.forEach { draw(it) }; arm() }
        return buildString {
            append(if (here.isEmpty()) "Made. The user sees it in the chat with an \"Add to home screen\" button; only they can put it there." else "Updated, on the home screen too.") // i18n-ignore
            append(" Drawn at ${w}x$h, ${shot.targets.size} tappable, ${shot.clocks.size} live clocks. $seePeek") // i18n-ignore
            if (shot.over) append("\nProblem: the content is bigger than the widget and is cut off. Make it fit and call this again.") // i18n-ignore
            if (shot.late) append("\nProblem: the page was still loading after 8 seconds.") // i18n-ignore
            if (notes.isNotEmpty()) append("\nThe page's own errors, fix them and call this again:$notes") // i18n-ignore
        }
    }

    /** Only the agent's own places: no hidden folders (keys lie in one) and nothing outside its system. */
    private fun source(path: String): File {
        val segs = path.split('/').filter { it.isNotEmpty() }
        if (segs.firstOrNull() !in setOf("root", "tmp") || segs.any { it.startsWith(".") }) error("Put the page into /root/widgets/<name>/index.html and give that path.") // i18n-ignore
        var f = Graph.paths.host(path).canonicalFile
        if (f.isDirectory) f = File(f, "index.html").canonicalFile
        val base = Graph.paths.host("/").canonicalFile
        if (!f.isFile || !f.path.startsWith(base.path + File.separator) || f.path.removePrefix(base.path).split(File.separator).any { it.startsWith(".") }) error("No such file: $path") // i18n-ignore
        return f
    }

    private fun copyPage(src: File, to: File) {
        to.mkdirs()
        if (src.length() > 2_000_000) error("The page is over 2 MB, make it smaller.") // i18n-ignore
        src.copyTo(File(to, "index.html"), overwrite = true)
        // what lies next to it (pictures, a font) comes along, unless it's a whole project
        if (src.name != "index.html") return
        val dir = src.parentFile!!.canonicalFile
        val near = dir.walkTopDown().onEnter { it == dir || !it.name.startsWith(".") && it.name != "node_modules" }.take(200)
            .filter { it.isFile && it != src && !it.name.startsWith(".") && it.name != "widget-preview.png" && it.canonicalPath.startsWith(dir.path + File.separator) }.toList()
        if (near.size > 60 || near.sumOf { it.length() } > 6_000_000) return
        near.forEach { it.copyTo(File(to, it.relativeTo(dir).path), overwrite = true) }
    }

    fun delete(id: String) {
        val m = AppWidgetManager.getInstance(ctx)
        placedOf(id).forEach { m.updateAppWidget(it, none(it)) }
        change { st -> st.copy(widgets = st.widgets.filter { it.id != id }, placed = st.placed.filterValues { it.widget != id }) }
        Graph.scope.launch { withContext(Dispatchers.Main) { WidgetPage.close(id) }; withContext(Dispatchers.IO) { File(root, id).deleteRecursively() }; arm() }
    }

    // ---------- onto the home screen ----------

    private class Wanted(val id: String, val at: Long)
    @Volatile private var wanted: Wanted? = null

    private fun hostOf(size: String): Class<out Host> = when (size) { "small" -> Small::class.java; "large" -> Large::class.java; else -> Wide::class.java }

    /** Asks the home screen to take the widget; the phone shows its own question with the picture. False: this home screen can't. */
    fun ask(w: HomeWidget): Boolean {
        wanted = Wanted(w.id, System.currentTimeMillis())
        val m = AppWidgetManager.getInstance(ctx)
        if (!m.isRequestPinAppWidgetSupported) return false
        val extras = Bundle().apply {
            BitmapFactory.decodeFile(shot(w.id).path)?.let { b -> putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, RemoteViews(ctx.packageName, R.layout.widget_preview).apply { setImageViewBitmap(R.id.widget_a, b) }) }
        }
        return runCatching { m.requestPinAppWidget(ComponentName(ctx, hostOf(w.size)), extras, null) }.getOrDefault(false)
    }

    private fun placedOf(id: String) = synchronized(lock) { state.placed.filterValues { it.widget == id }.keys.toList() }

    /** The home screen has a place for us: a new one gets the widget that was asked for, dropped in by the cloud. */
    private suspend fun arrive(place: Int) {
        if (synchronized(lock) { state.placed[place] } != null) { draw(place); return }
        val asked = wanted?.takeIf { System.currentTimeMillis() - it.at < 180_000 }?.id?.let(::byId)
        wanted = null
        // from the phone's own widget list: the newest that isn't out yet
        val w = asked ?: synchronized(lock) { state.widgets.firstOrNull { x -> state.placed.values.none { it.widget == x.id } } ?: state.widgets.firstOrNull() }
        val m = AppWidgetManager.getInstance(ctx)
        if (w == null) { m.updateAppWidget(place, none(place)); return }
        change { it.copy(placed = it.placed + (place to Spot(w.id))) }
        m.updateAppWidget(place, RemoteViews(ctx.packageName, R.layout.widget_land))
        val began = System.currentTimeMillis()
        // asked for in the app: over to the home screen, to see it land
        if (asked != null && Graph.chats.foreground) runCatching { ctx.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        draw(place, landing = true) { delay((1_100 - (System.currentTimeMillis() - began)).coerceIn(0, 1_100)) }
        arm()
    }

    /** Draws the page for this place at its size and hands it to the home screen. */
    private suspend fun draw(place: Int, tap: WidgetPage.Target? = null, landing: Boolean = false, before: suspend () -> Unit = {}) {
        val spot = synchronized(lock) { state.placed[place] } ?: return
        val w = byId(spot.widget) ?: return
        val m = AppWidgetManager.getInstance(ctx)
        val (dw, dh) = sizeOf(m, place, w)
        try {
            val shot = WidgetPage.shoot(ctx, w.id, page(w.id), WidgetPage.px(ctx, dw), WidgetPage.px(ctx, dh), tap)
            // no network or a broken answer: the last good picture stays, only the very first one is shown as it is
            val poor = shot.empty || tap == null && shot.offline && spot.drawn > 0
            before()
            if (!poor) m.updateAppWidget(place, views(w, place, shot, landing, spot.flip))
            else if (landing) m.updateAppWidget(place, still(w, place))
            change { st -> st.placed[place]?.let { st.copy(placed = st.placed + (place to it.copy(drawn = System.currentTimeMillis(), flip = if (poor) it.flip else 1 - it.flip))) } ?: st }
            if (tap != null) placedOf(w.id).filter { it != place }.forEach { draw(it) }
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            Graph.runtime.logLine("widget ${w.id}: ${e.message}") // i18n-ignore
            if (landing) m.updateAppWidget(place, still(w, place))
        }
    }

    private fun none(place: Int) = RemoteViews(ctx.packageName, R.layout.widget_none).apply {
        setTextViewText(R.id.widget_text, I18n.t("Ask cl0udly for a widget")); setOnClickPendingIntent(android.R.id.background, app("", place))
    }

    /** The picture from the chat, when the page can't be drawn right now. */
    private fun still(w: HomeWidget, place: Int) = RemoteViews(ctx.packageName, R.layout.widget_land).apply {
        BitmapFactory.decodeFile(shot(w.id).path)?.let { setImageViewBitmap(R.id.widget_a, it) }
        setDisplayedChild(R.id.widget_flip, 1)
        setOnClickPendingIntent(android.R.id.background, app("", place))
    }

    private fun sizeOf(m: AppWidgetManager, place: Int, w: HomeWidget): Pair<Int, Int> {
        val o = m.getAppWidgetOptions(place)
        val def = box(w.size)
        // upright a widget is as wide as its least width and as tall as its greatest height
        val a = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: def.first
        val b = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: def.second
        return a.coerceIn(60, 700) to b.coerceIn(60, 800)
    }

    private fun radius(): Float = if (Build.VERSION.SDK_INT >= 31) runCatching { ctx.resources.getDimension(android.R.dimen.system_app_widget_background_radius) }.getOrDefault(0f).takeIf { it > 0 } ?: WidgetPage.px(ctx, 24).toFloat() else WidgetPage.px(ctx, 24).toFloat()

    internal fun views(w: HomeWidget, place: Int, s: WidgetPage.Shot, landing: Boolean, flip: Int) = RemoteViews(ctx.packageName, if (landing) R.layout.widget_land else R.layout.widget_page).apply {
        val pic = WidgetPage.rounded(s.bare, radius())
        if (landing) { setImageViewBitmap(R.id.widget_a, pic); setDisplayedChild(R.id.widget_flip, 1) }
        // the two pictures take turns, so a change melts into the next one
        else { setImageViewBitmap(if (flip == 0) R.id.widget_a else R.id.widget_b, pic); setDisplayedChild(R.id.widget_flip, flip) }
        setContentDescription(android.R.id.background, w.title)
        removeAllViews(R.id.widget_over)
        s.clocks.forEach { c ->
            val view = when { c.weight >= 600 -> R.layout.widget_clock_bold; c.weight >= 500 -> R.layout.widget_clock_medium; c.weight <= 300 -> R.layout.widget_clock_light; else -> R.layout.widget_clock }
            addView(R.id.widget_over, RemoteViews(ctx.packageName, view).apply {
                pad(c.l, c.t, c.r, c.b, s)
                setCharSequence(R.id.widget_time, "setFormat12Hour", c.format); setCharSequence(R.id.widget_time, "setFormat24Hour", c.format)
                setTextViewTextSize(R.id.widget_time, TypedValue.COMPLEX_UNIT_PX, c.size)
                setTextColor(R.id.widget_time, c.color.let { Color.argb(it[3], it[0], it[1], it[2]) })
                setInt(R.id.widget_time, "setGravity", Gravity.CENTER_VERTICAL or when (c.align) { "center" -> Gravity.CENTER_HORIZONTAL; "right", "end" -> Gravity.END; else -> Gravity.START })
            })
        }
        // nothing on it answers a tap: then the whole widget opens the app
        if (s.targets.isEmpty()) setOnClickPendingIntent(android.R.id.background, app("", place))
        s.targets.forEach { t ->
            addView(R.id.widget_over, RemoteViews(ctx.packageName, R.layout.widget_tap).apply {
                pad(t.l, t.t, t.r, t.b, s)
                setContentDescription(R.id.widget_hit, t.label)
                setOnClickPendingIntent(R.id.widget_hit, when (t.kind) {
                    "link" -> PendingIntent.getActivity(ctx, place * 64 + t.i, Intent(Intent.ACTION_VIEW, Uri.parse(t.value)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), FLAGS)
                    "ask" -> app(t.value, place * 64 + t.i)
                    else -> PendingIntent.getBroadcast(ctx, place * 64 + t.i, Intent(ctx, Tick::class.java).setAction(ACT_TAP).putExtra("place", place).putExtra("i", t.i).putExtra("label", t.label).addFlags(Intent.FLAG_RECEIVER_FOREGROUND), FLAGS)
                })
            })
        }
    }

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun RemoteViews.pad(l: Float, t: Float, r: Float, b: Float, s: WidgetPage.Shot) {
        val w = s.bare.width.toFloat(); val h = s.bare.height.toFloat()
        setViewPadding(R.id.widget_pad, l.coerceIn(0f, w).toInt(), t.coerceIn(0f, h).toInt(), (w - r).coerceIn(0f, w).toInt(), (h - b).coerceIn(0f, h).toInt())
    }

    /** Opens the app; with [text] ready in the input of a new chat, for the user to send. */
    private fun app(text: String, code: Int): PendingIntent =
        PendingIntent.getActivity(ctx, code, Intent(ctx, MainActivity::class.java).setAction("app.ocmobile.WIDGET").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply { if (text.isNotBlank()) putExtra("ask", text.take(2_000)) }, FLAGS)

    // ---------- redrawing ----------

    private suspend fun due() {
        val now = System.currentTimeMillis()
        val late = synchronized(lock) { state.placed.filter { (_, s) -> (byId(s.widget)?.every ?: 0).let { it > 0 && now - s.drawn >= it * 60_000L - 30_000 } }.keys.toList() }
        late.forEach { draw(it) }
        arm()
    }

    /** One alarm for the nearest of them. It doesn't wake the phone: a widget nobody looks at can wait. */
    private fun arm() {
        val next = synchronized(lock) { state.placed.values.mapNotNull { s -> byId(s.widget)?.every?.takeIf { it > 0 }?.let { s.drawn + it * 60_000L } }.minOrNull() }
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(ctx, 1, Intent(ctx, Tick::class.java).setAction(ACT_TICK), FLAGS)
        if (next == null) am.cancel(pi) else am.set(AlarmManager.RTC, next.coerceAtLeast(System.currentTimeMillis() + 60_000), pi)
    }

    private fun BroadcastReceiver.work(limit: Long, f: suspend () -> Unit) {
        val r = goAsync()
        Graph.scope.launch { try { withTimeoutOrNull(limit) { f() } } catch (e: CancellationException) { throw e } catch (e: Exception) { Graph.runtime.logLine("widget: ${e.message}") } finally { runCatching { r.finish() } } } // i18n-ignore
    }

    /** What the home screen talks to. Three, because each has its own size there. */
    abstract class Host : AppWidgetProvider() {
        override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = work(40_000) { ids.forEach { arrive(it) }; arm() }
        override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) = work(9_000) { if (synchronized(lock) { (state.placed[id]?.drawn ?: 0) > 0 }) draw(id) }
        override fun onDeleted(c: Context, ids: IntArray) { change { it.copy(placed = it.placed - ids.toSet()) }; arm() }
    }
    class Small : Host()
    class Wide : Host()
    class Large : Host()

    class Tick : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == ACT_TAP) work(9_000) { draw(i.getIntExtra("place", 0), WidgetPage.Target(i.getIntExtra("i", 0), "tap", "", i.getStringExtra("label").orEmpty(), 0f, 0f, 0f, 0f)) }
            else work(50_000) { due() }
        }
    }
}
