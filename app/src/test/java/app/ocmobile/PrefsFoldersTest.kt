package app.ocmobile

import android.content.Context
import android.content.SharedPreferences
import app.ocmobile.data.Prefs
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
class PrefsFoldersTest {
    private fun sp(): SharedPreferences =
        RuntimeEnvironment.getApplication().getSharedPreferences("oc", Context.MODE_PRIVATE)

    @Before fun clearPrefs() {
        sp().edit().clear().commit()
    }

    @Test fun togglePersistsAcrossInstances() {
        val p1 = Prefs(RuntimeEnvironment.getApplication())
        assertFalse(p1.folderCollapsed("/root/work/app"))
        p1.toggleFolder("/root/work/app")
        assertTrue(p1.folderCollapsed("/root/work/app"))
        assertFalse(p1.folderCollapsed("/root/work/app2"))
        val p2 = Prefs(RuntimeEnvironment.getApplication())
        assertTrue(p2.folderCollapsed("/root/work/app"))
        assertFalse(p2.folderCollapsed("/root/work/app2"))
    }

    @Test fun secondFolderTogglesIndependently() {
        val p = Prefs(RuntimeEnvironment.getApplication())
        p.toggleFolder("/root/work/a")
        p.toggleFolder("/root/work/b")
        assertTrue(p.folderCollapsed("/root/work/a"))
        assertTrue(p.folderCollapsed("/root/work/b"))
        p.toggleFolder("/root/work/a")
        assertFalse(p.folderCollapsed("/root/work/a"))
        assertTrue(p.folderCollapsed("/root/work/b"))
        val p2 = Prefs(RuntimeEnvironment.getApplication())
        assertFalse(p2.folderCollapsed("/root/work/a"))
        assertTrue(p2.folderCollapsed("/root/work/b"))
    }

    @Test fun togglingOffPersists() {
        val p = Prefs(RuntimeEnvironment.getApplication())
        p.toggleFolder("/root/work/app")
        p.toggleFolder("/root/work/app")
        assertFalse(p.folderCollapsed("/root/work/app"))
        assertFalse(Prefs(RuntimeEnvironment.getApplication()).folderCollapsed("/root/work/app"))
    }
}
