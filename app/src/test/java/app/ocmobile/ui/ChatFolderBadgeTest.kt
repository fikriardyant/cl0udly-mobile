package app.ocmobile.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.ocmobile.Graph
import app.ocmobile.api.EventHub
import app.ocmobile.api.OpenCodeApi
import app.ocmobile.data.Catalog
import app.ocmobile.data.ChatHub
import app.ocmobile.data.Devices
import app.ocmobile.data.Prefs
import app.ocmobile.data.UsageTracker
import app.ocmobile.runtime.RuntimeController
import app.ocmobile.runtime.RuntimePaths
import app.ocmobile.ui.components.ChatFolderBadge
import app.ocmobile.ui.theme.OcTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The display-only folder badge in the chat top bar: its text shows, short or long. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class ChatFolderBadgeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun wire() {
        val a = compose.activity.application
        Graph.app = a
        a.applicationInfo.nativeLibraryDir = a.filesDir.absolutePath
        Graph.prefs = Prefs(a).apply { colorMode = "dark"; modelId = "DeepSeek V3.2 Exp Thinking Free"; providerId = "opencode" }
        Graph.paths = RuntimePaths(a)
        Graph.devices = Devices(Graph.prefs)
        Graph.api = OpenCodeApi(Graph.prefs)
        Graph.runtime = RuntimeController(a, Graph.paths, Graph.prefs, Graph.api)
        Graph.events = EventHub(Graph.api, Graph.runtime)
        Graph.chats = ChatHub(Graph.api, Graph.events, Graph.prefs)
        Graph.catalog = Catalog(Graph.api, Graph.prefs, Graph.events)
        Graph.usage = UsageTracker(a, Graph.api, Graph.prefs, Graph.events)
    }

    @Test fun shortFolderNameShows() {
        compose.setContent { OcTheme { ChatFolderBadge("Proyek") } }
        compose.waitForIdle()
        compose.onNodeWithText("Proyek").assertExists()
    }

    @Test fun longFolderNameShows() {
        compose.setContent { OcTheme { ChatFolderBadge("A-very-long-project-folder-name") } }
        compose.waitForIdle()
        compose.onNodeWithText("A-very-long-project-folder-name").assertExists()
    }
}
