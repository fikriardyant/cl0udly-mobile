package app.ocmobile

import android.content.Context
import app.ocmobile.api.EventHub
import app.ocmobile.api.OpenCodeApi
import app.ocmobile.api.Session
import app.ocmobile.data.CHAT_DIR
import app.ocmobile.data.Catalog
import app.ocmobile.data.ChatHub
import app.ocmobile.data.ChatKind
import app.ocmobile.data.Devices
import app.ocmobile.data.I18n
import app.ocmobile.data.Prefs
import app.ocmobile.data.UsageTracker
import app.ocmobile.runtime.RuntimeController
import app.ocmobile.runtime.RuntimePaths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class FolderChatIdentityTest {
    private val folderChat = Session(
        id = "fc1",
        title = "New session - 2026-12-24T10:00:00.000Z",
        directory = "/root/work/Proyek",
        time = app.ocmobile.api.TimeInfo(created = System.currentTimeMillis()),
    )
    private val normalChat = Session(
        id = "nc1",
        title = "New session - 2026-12-24T10:00:00.000Z",
        directory = CHAT_DIR,
        time = app.ocmobile.api.TimeInfo(created = System.currentTimeMillis()),
    )

    @Before fun setUp() {
        val a = RuntimeEnvironment.getApplication()
        a.getSharedPreferences("oc", Context.MODE_PRIVATE).edit().clear().commit()
        a.applicationInfo.nativeLibraryDir = a.filesDir.absolutePath
        val prefs = Prefs(a).apply { colorMode = "dark" }
        Graph.app = a
        Graph.prefs = prefs
        Graph.paths = RuntimePaths(a)
        Graph.devices = Devices(prefs)
        Graph.api = OpenCodeApi(prefs)
        Graph.runtime = RuntimeController(a, Graph.paths, prefs, Graph.api)
        Graph.events = EventHub(Graph.api, Graph.runtime)
        Graph.chats = ChatHub(Graph.api, Graph.events, prefs)
        Graph.catalog = Catalog(Graph.api, prefs, Graph.events)
        Graph.usage = UsageTracker(a, Graph.api, prefs, Graph.events)
        I18n.lang = "en"
    }

    @Test fun folderDirSessionBeforeMarkingIsNotAChat() {
        val hub = Graph.chats
        assertFalse(hub.isChat(folderChat))
        assertFalse(hub.chatsOnly(listOf(folderChat)).contains(folderChat))
        assertTrue(hub.codeOnly(listOf(folderChat)).contains(folderChat))
    }

    @Test fun markedFolderChatIsNormalEverywhere() {
        val hub = Graph.chats
        Graph.prefs.markFolderChat("fc1")
        assertTrue(hub.isChat(folderChat))
        assertTrue(hub.chatsOnly(listOf(folderChat)).contains(folderChat))
        assertTrue(hub.folderOnly(listOf(folderChat)).contains(folderChat))
        assertTrue(hub.codeOnly(listOf(folderChat)).isEmpty())
        assertEquals(ChatKind.Talk, ChatKind.of(folderChat))
        assertEquals("New chat", folderChat.displayTitle)
    }

    @Test fun markingTwiceDoesNotDuplicateAndPersists() {
        Graph.prefs.markFolderChat("fc1")
        Graph.prefs.markFolderChat("fc1")
        val ids = Graph.prefs.folderChatIds.split('\n').filter { it.isNotBlank() }
        assertEquals(listOf("fc1"), ids)
        val fresh = Prefs(RuntimeEnvironment.getApplication())
        assertTrue(fresh.isFolderChat("fc1"))
        assertFalse(fresh.isFolderChat("other"))
    }

    @Test fun unmarkedProjectChatKeepsNewSessionTitle() {
        val other = Session(
            id = "p9",
            title = "New session - 2026-12-24T10:00:00.000Z",
            directory = "/root/work/Other",
            time = app.ocmobile.api.TimeInfo(created = System.currentTimeMillis()),
        )
        assertEquals("New session", other.displayTitle)
        assertFalse(Graph.prefs.isFolderChat("p9"))
    }
}
