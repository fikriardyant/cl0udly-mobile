package app.ocmobile.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import app.ocmobile.Graph
import app.ocmobile.api.EventHub
import app.ocmobile.api.MessageInfo
import app.ocmobile.api.OcJson
import app.ocmobile.api.OpenCodeApi
import app.ocmobile.api.Part
import app.ocmobile.api.Session
import app.ocmobile.api.TimeInfo
import app.ocmobile.data.Catalog
import app.ocmobile.data.ChatHub
import app.ocmobile.data.ChatMessage
import app.ocmobile.data.Devices
import app.ocmobile.data.I18n
import app.ocmobile.data.Prefs
import app.ocmobile.data.ScheduledTask
import app.ocmobile.data.Scheduler
import app.ocmobile.data.UsageTracker
import app.ocmobile.runtime.RuntimeController
import app.ocmobile.runtime.RuntimePaths
import app.ocmobile.runtime.RuntimeState
import app.ocmobile.ui.components.ChoiceRow
import app.ocmobile.ui.components.DrawnCheck
import app.ocmobile.ui.components.OcDialog
import app.ocmobile.ui.components.OcSwitch
import app.ocmobile.ui.components.OcTextField
import app.ocmobile.ui.components.Segmented
import app.ocmobile.ui.components.SettingsGroup
import app.ocmobile.ui.components.SettingsRow
import app.ocmobile.ui.components.Txt
import app.ocmobile.ui.screens.AboutScreen
import app.ocmobile.ui.screens.ChatScreen
import app.ocmobile.ui.screens.FindBar
import app.ocmobile.ui.screens.HomeScreen
import app.ocmobile.ui.screens.ScheduledScreen
import app.ocmobile.ui.screens.SettingsScreen
import app.ocmobile.ui.theme.Oc
import app.ocmobile.ui.theme.OcTheme
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.JsonObject
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Whole screens as pictures, in Russian, dark and light, to look at without a phone. They go to app/build/shots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "ru-w411dp-h891dp-xxhdpi")
class ScreensShotsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** The language and the tasks are the whole app's, and other tests run in the same process. */
    @After fun back() { I18n.lang = "system"; Scheduler.tasks.value = emptyList() }

    private fun wire(mode: String) {
        val a = compose.activity.application
        Graph.app = a
        a.applicationInfo.nativeLibraryDir = a.filesDir.absolutePath
        Graph.prefs = Prefs(a).apply { colorMode = mode; modelId = "deepseek-v4.1-flash"; providerId = "opencode"; opencodeVersion = "1.19.6"; language = "ru" }
        I18n.lang = "ru"
        Graph.paths = RuntimePaths(a)
        Graph.devices = Devices(Graph.prefs)
        Graph.api = OpenCodeApi(Graph.prefs)
        Graph.runtime = RuntimeController(a, Graph.paths, Graph.prefs, Graph.api).apply { state.value = RuntimeState.Starting }
        Graph.events = EventHub(Graph.api, Graph.runtime)
        Graph.chats = ChatHub(Graph.api, Graph.events, Graph.prefs)
        Graph.catalog = Catalog(Graph.api, Graph.prefs, Graph.events)
        Graph.usage = UsageTracker(a, Graph.api, Graph.prefs, Graph.events)
    }

    private fun save(name: String) {
        val dir = File("build/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shot(name: String, mode: String = "dark", before: () -> Unit = {}, then: () -> Unit = {}, content: @Composable () -> Unit) {
        wire(mode); before()
        compose.mainClock.autoAdvance = false
        compose.setContent { OcTheme { Box(Modifier.fillMaxSize().background(Oc.c.bg)) { content() } } }
        compose.mainClock.advanceTimeBy(2_500)
        then()
        save(name)
    }

    @Test fun aboutDark() = shot("about-dark") { AboutScreen(Nav()) }
    @Test fun aboutLight() = shot("about-light", "light") { AboutScreen(Nav()) }
    @Test @Config(qualifiers = "ru-w411dp-h1400dp-xxhdpi")
    fun aboutWhole() = shot("about-light-whole", "light") { AboutScreen(Nav()) }

    @Test fun settingsDark() = shot("settings-dark") { SettingsScreen(Nav(), {}) }
    @Test fun settingsLight() = shot("settings-light", "light") { SettingsScreen(Nav(), {}) }
    @Test fun homeDark() = shot("home-dark") { HomeScreen(Nav(), {}) }
    @Test fun homeLight() = shot("home-light", "light") { HomeScreen(Nav(), {}) }

    private fun tasks() { Scheduler.tasks.value = listOf(
        ScheduledTask("a", "Сводка по проекту", "p", "/", 9, 0, "weekly", day = 2), ScheduledTask("b", "Проверить сборку", "p", "/", 21, 30, "daily", enabled = false),
    ) }
    @Test fun scheduledLight() = shot("scheduled-light", "light", ::tasks) { ScheduledScreen(Nav(), {}) }
    @Test fun scheduledDark() = shot("scheduled-dark", before = ::tasks) { ScheduledScreen(Nav(), {}) }

    private fun chat() {
        val s = Session(id = "ses_1", title = "Сайт для кофейни", directory = "/root/chats", time = TimeInfo(created = 1_766_000_000_000, updated = 1_766_000_000_000))
        val f = ChatHub::class.java.getDeclaredField("all").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") (f.get(Graph.chats) as MutableStateFlow<Map<String, Session>>).value = mapOf("ses_1" to s)
        Graph.chats.sessions.value = listOf(s)
        val c = Graph.chats.chat("ses_1")
        fun add(id: String, role: String, vararg parts: String) = c.messages.add(ChatMessage(id, MessageInfo(id = id, sessionID = "ses_1", role = role, modelID = "deepseek-v4.1-flash", time = TimeInfo(created = 1_766_000_000_000, completed = 1_766_000_060_000))).also { m ->
            parts.forEach { m.parts.add(Part(OcJson.parseToJsonElement(it) as JsonObject)) }
        })
        add("msg_1", "user", """{"id":"p1","type":"text","text":"Сделай страницу меню с ценами"}""")
        add("msg_2", "assistant", """{"id":"p2","type":"text","text":"Готово. Меню лежит в `menu.html`, цены берутся из `prices.json`.\n\n- Кофе и чай стоят отдельными блоками\n- На телефоне карточки идут в одну колонку\n\nПоменять валюту можно в одной строке."}""")
        add("msg_3", "user", """{"id":"p3","type":"text","text":"А тёмная тема есть?"}""")
        add("msg_4", "assistant", """{"id":"p4","type":"text","text":"Да, страница сама берёт тему телефона. Меню проверил в обеих."}""")
        c.loading = false
    }
    @Test fun chatDark() = shot("chat-dark", before = ::chat) { ChatScreen("ses_1", Nav(), {}) }
    @Test fun chatLight() = shot("chat-light", "light", ::chat) { ChatScreen("ses_1", Nav(), {}) }

    /** ⋯, "Find in chat", a word: the newest place is lit and counted. */
    private fun find(mode: String) = shot("chat-find-$mode", mode, ::chat, then = {
        compose.onNodeWithContentDescription("Меню чата").performClick(); compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Найти в чате").performClick(); compose.mainClock.advanceTimeBy(600)
        compose.onNode(hasSetTextAction()).performTextInput("меню"); compose.mainClock.advanceTimeBy(1_500)
        compose.onNodeWithText("3 / 3").assertExists()
    }) { ChatScreen("ses_1", Nav(), {}) }
    @Test fun findDark() = find("dark")
    @Test fun findLight() = find("light")

    /** Dialogs are windows of their own: the picture is of that window. */
    private fun dialog(name: String, mode: String, content: @Composable () -> Unit) {
        wire(mode)
        compose.mainClock.autoAdvance = false
        compose.setContent { OcTheme { content() } }
        compose.mainClock.advanceTimeBy(1_500)
        val dir = File("build/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { compose.onNode(isDialog()).captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun dialogDelete() = dialog("dialog-delete", "dark") {
        OcDialog("Delete this set?", {}, "Delete", {}, danger = true) { Txt("Nothing after it is lost.") }
    }
    @Test fun dialogSave() = dialog("dialog-save", "light") {
        OcDialog("Rename session", {}, "Save", {}) { OcTextField("Сайт для кофейни", {}) }
    }
    @Test fun dialogLong() = dialog("dialog-long", "light") {
        OcDialog("cl0udly closed unexpectedly", {}, "Copy details for a bug report", {}) { Txt("Nothing after it is lost.") }
    }
    @Test fun dialogInfo() = dialog("dialog-info", "dark") {
        OcDialog("How this is counted", {}) { Txt("Nothing after it is lost.") }
    }

    @Composable private fun Parts() = Column(Modifier.padding(vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FindBar("меню", {}, 2, 3, {}, {})
        SettingsGroup {
            SettingsRow("Haptic feedback", trailing = { OcSwitch(true) {} })
            SettingsRow("Check automatically", trailing = { OcSwitch(false) {} })
        }
        Segmented(listOf("a" to "Once", "b" to "Daily", "c" to "Weekly"), "b", {}, Modifier.padding(horizontal = 16.dp))
        ChoiceRow("Dark", true, {}); ChoiceRow("Light", false, {})
        Box(Modifier.padding(horizontal = 24.dp)) { DrawnCheck(Oc.c.text, 48.dp) }
    }
    @Test fun partsDark() = shot("parts-dark") { Parts() }
    @Test fun partsLight() = shot("parts-light", "light") { Parts() }
}
