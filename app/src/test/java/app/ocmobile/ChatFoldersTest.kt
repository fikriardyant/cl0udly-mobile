package app.ocmobile

import app.ocmobile.api.Session
import app.ocmobile.data.BugReport
import app.ocmobile.data.CHAT_DIR
import app.ocmobile.data.CHATS_FOLDER_KEY
import app.ocmobile.data.LangMaker
import app.ocmobile.data.NewChatTarget
import app.ocmobile.data.folderBadgeName
import app.ocmobile.data.folderGroups
import app.ocmobile.data.isFolderCollapsed
import app.ocmobile.data.newChatProjects
import app.ocmobile.data.toggleFolderCollapsed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatFoldersTest {
    private fun session(id: String, dir: String) = Session(id = id, title = "Chat $id", directory = dir)

    @Test fun duplicateBasenamesStaySeparate() {
        val a = session("a1", "/root/work/alpha/app")
        val b = session("b1", "/root/work/beta/app")
        val groups = folderGroups(listOf(a, b))
        assertEquals(2, groups.size)
        val ga = groups.first { it.key == "/root/work/alpha/app" }
        val gb = groups.first { it.key == "/root/work/beta/app" }
        assertTrue(ga.label.contains("app"))
        assertTrue(gb.label.contains("app"))
        assertNotEquals(ga.label, gb.label)
        assertEquals("work/alpha/app", ga.label)
        assertEquals("work/beta/app", gb.label)
        assertEquals(listOf("a1"), ga.sessions.map { it.id })
        assertEquals(listOf("b1"), gb.sessions.map { it.id })
        assertTrue(ga.folder && gb.folder)
    }

    @Test fun chatsGroupMergesBlankAndChatDir() {
        val groups = folderGroups(listOf(session("c1", ""), session("c2", CHAT_DIR)))
        assertEquals(1, groups.size)
        val g = groups[0]
        assertEquals("chats", CHATS_FOLDER_KEY)
        assertEquals(CHATS_FOLDER_KEY, g.key)
        assertEquals("Chats", g.label)
        assertTrue(g.folder)
        assertEquals(setOf("c1", "c2"), g.sessions.map { it.id }.toSet())
    }

    @Test fun nonDuplicateFoldersUseLastSegment() {
        val p = session("p1", "/root/work/Proyek/")
        val groups = folderGroups(listOf(session("c", CHAT_DIR), p, session("z", "/root/work/Alpha")))
        assertEquals(listOf("chats", "/root/work/Alpha", "/root/work/Proyek"), groups.map { it.key })
        val proyek = groups.first { it.key == "/root/work/Proyek" }
        assertEquals("Proyek", proyek.label)
        assertEquals(listOf("p1"), proyek.sessions.map { it.id })
    }

    @Test fun badgeNameHidesServiceAndChatDirs() {
        assertNull(folderBadgeName(CHAT_DIR))
        assertNull(folderBadgeName(BugReport.CHAT_DIR))
        assertNull(folderBadgeName(LangMaker.DIR))
        assertNull(folderBadgeName(""))
        assertNull(folderBadgeName(null))
        assertEquals("Proyek", folderBadgeName("/root/work/Proyek/"))
    }

    @Test fun newChatProjectsDropsServiceAndChatDirs() {
        val input = listOf(
            CHAT_DIR to 2,
            BugReport.CHAT_DIR to 3,
            LangMaker.DIR to 1,
            "   " to 1,
            "/root/work/Proyek" to 4,
            "/root/work/Proyek/" to 5,
        )
        assertEquals(listOf("/root/work/Proyek" to 4), newChatProjects(input))
    }

    @Test fun newChatTargetTrimsAndClears() {
        NewChatTarget.set("/root/work/Proyek///")
        assertEquals("/root/work/Proyek", NewChatTarget.folder)
        NewChatTarget.set(null)
        assertNull(NewChatTarget.folder)
        NewChatTarget.set("   ")
        assertNull(NewChatTarget.folder)
    }

    @Test fun collapseTokensRoundTripAndAreLineSeparated() {
        assertFalse(isFolderCollapsed("", "/root/work/a"))
        val one = toggleFolderCollapsed("", "/root/work/a")
        assertTrue(one.lines().contains("/root/work/a"))
        assertTrue(isFolderCollapsed(one, "/root/work/a"))
        val back = toggleFolderCollapsed(one, "/root/work/a")
        assertFalse(isFolderCollapsed(back, "/root/work/a"))

        val both = toggleFolderCollapsed(toggleFolderCollapsed("", "/root/work/a"), "/root/work/b")
        assertEquals(2, both.lines().size)
        assertTrue(isFolderCollapsed(both, "/root/work/a"))
        assertTrue(isFolderCollapsed(both, "/root/work/b"))
        assertFalse(isFolderCollapsed(both, "/root/work/ab"))
        val onlyB = toggleFolderCollapsed(both, "/root/work/a")
        assertFalse(isFolderCollapsed(onlyB, "/root/work/a"))
        assertTrue(isFolderCollapsed(onlyB, "/root/work/b"))
    }
}
