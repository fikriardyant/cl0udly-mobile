package app.ocmobile.ui

import androidx.compose.ui.unit.dp
import app.ocmobile.ui.theme.Mo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedWidthTest {
    @Test fun phonePortraitIsCompact() = assertFalse(isWideLayout(599, 900))
    @Test fun narrowTabletPortraitIsCompact() = assertFalse(isWideLayout(600, 900))
    @Test fun phoneOnItsSideIsWide() = assertTrue(isWideLayout(600, 500))
    @Test fun tabletIsWide() = assertTrue(isWideLayout(840, 1200))
    @Test fun belowTabletInPortraitIsCompact() = assertFalse(isWideLayout(839, 1200))

    @Test fun frameFullWidthWhenPaneHidden() = assertEquals(1280.dp, frameContentMaxWidth(1280.dp, 0f))
    @Test fun frameCapped720WhenPaneShown() = assertEquals(720.dp, frameContentMaxWidth(1280.dp, 1f))
    @Test fun frameHalfwayDuringPaneAnimation() = assertEquals(1000.dp, frameContentMaxWidth(1280.dp, 0.5f))
    @Test fun frameCapInertInNarrowPane() = assertEquals(600.dp, frameContentMaxWidth(600.dp, 1f))
    @Test fun frameFullWidthInNarrowPaneHidden() = assertEquals(600.dp, frameContentMaxWidth(600.dp, 0f))
    @Test fun drawerPaneAnimationIs300ms() = assertEquals(300, Mo.DRAWER)

    @Test fun wideClosedZeroOffsetStaysClosed() =
        assertEquals(0f, drawerUiProgress(wide = true, isOpen = false, offset = 0f, sheetW = 1000f), 0.001f)
    @Test fun wideOpenStaysClosed() =
        assertEquals(0f, drawerUiProgress(wide = true, isOpen = true, offset = 0f, sheetW = 1000f), 0.001f)
    @Test fun wideNaNOffsetStaysClosed() =
        assertEquals(0f, drawerUiProgress(wide = true, isOpen = false, offset = Float.NaN, sheetW = 1000f), 0.001f)
    @Test fun wideIgnoresPull() =
        assertEquals(0f, drawerUiProgress(wide = true, isOpen = false, offset = 0f, sheetW = 1000f, pull = 0.8f), 0.001f)
    @Test fun compactClosedFullOffsetIsZero() =
        assertEquals(0f, drawerUiProgress(wide = false, isOpen = false, offset = -940f, sheetW = 940f), 0.001f)
    @Test fun compactOpenZeroOffsetIsOne() =
        assertEquals(1f, drawerUiProgress(wide = false, isOpen = true, offset = 0f, sheetW = 940f), 0.001f)
    @Test fun compactClosedHalfOffsetIsHalf() =
        assertEquals(0.5f, drawerUiProgress(wide = false, isOpen = false, offset = -470f, sheetW = 940f), 0.001f)
    @Test fun compactClosedZeroSheetIsZero() =
        assertEquals(0f, drawerUiProgress(wide = false, isOpen = false, offset = 0f, sheetW = 0f), 0.001f)
    @Test fun compactOpenZeroSheetIsOne() =
        assertEquals(1f, drawerUiProgress(wide = false, isOpen = true, offset = 0f, sheetW = 0f), 0.001f)
    @Test fun compactClosedNaNOffsetIsZero() =
        assertEquals(0f, drawerUiProgress(wide = false, isOpen = false, offset = Float.NaN, sheetW = 940f), 0.001f)
    @Test fun compactPullCounts() =
        assertEquals(0.8f, drawerUiProgress(wide = false, isOpen = false, offset = -940f, sheetW = 940f, pull = 0.8f), 0.001f)
}
