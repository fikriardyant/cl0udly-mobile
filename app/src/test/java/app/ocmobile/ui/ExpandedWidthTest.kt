package app.ocmobile.ui

import androidx.compose.ui.unit.dp
import app.ocmobile.ui.theme.Mo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedWidthTest {
    @Test fun belowThresholdIsCompact() = assertFalse(isExpandedWidth(599))
    @Test fun atThresholdIsExpanded() = assertTrue(isExpandedWidth(600))
    @Test fun aboveThresholdIsExpanded() = assertTrue(isExpandedWidth(900))
    @Test fun zeroIsCompact() = assertFalse(isExpandedWidth(0))
    @Test fun negativeIsCompact() = assertFalse(isExpandedWidth(-1))

    @Test fun expandedClosedZeroOffsetIsZero() =
        assertEquals(0f, drawerUiProgress(expanded = true, isOpen = false, offset = 0f, sheetW = 1000f), 0.001f)
    @Test fun expandedOpenZeroOffsetIsZero() =
        assertEquals(0f, drawerUiProgress(expanded = true, isOpen = true, offset = 0f, sheetW = 1000f), 0.001f)
    @Test fun compactClosedFullOffsetIsZero() =
        assertEquals(0f, drawerUiProgress(expanded = false, isOpen = false, offset = -940f, sheetW = 940f), 0.001f)
    @Test fun compactOpenZeroOffsetIsOne() =
        assertEquals(1f, drawerUiProgress(expanded = false, isOpen = true, offset = 0f, sheetW = 940f), 0.001f)
    @Test fun compactClosedHalfOffsetIsHalf() =
        assertEquals(0.5f, drawerUiProgress(expanded = false, isOpen = false, offset = -470f, sheetW = 940f), 0.001f)
    @Test fun compactClosedZeroSheetIsZero() =
        assertEquals(0f, drawerUiProgress(expanded = false, isOpen = false, offset = 0f, sheetW = 0f), 0.001f)
    @Test fun compactOpenZeroSheetIsOne() =
        assertEquals(1f, drawerUiProgress(expanded = false, isOpen = true, offset = 0f, sheetW = 0f), 0.001f)
    @Test fun compactClosedNaNOffsetIsZero() =
        assertEquals(0f, drawerUiProgress(expanded = false, isOpen = false, offset = Float.NaN, sheetW = 940f), 0.001f)
    @Test fun compactOpenNaNOffsetIsOne() =
        assertEquals(1f, drawerUiProgress(expanded = false, isOpen = true, offset = Float.NaN, sheetW = 940f), 0.001f)

    @Test fun frameFullWidthWhenPaneHidden() = assertEquals(1280.dp, frameContentMaxWidth(1280.dp, 0f))
    @Test fun frameCapped720WhenPaneShown() = assertEquals(720.dp, frameContentMaxWidth(1280.dp, 1f))
    @Test fun frameHalfwayDuringPaneAnimation() = assertEquals(1000.dp, frameContentMaxWidth(1280.dp, 0.5f))
    @Test fun frameCapInertInNarrowPane() = assertEquals(600.dp, frameContentMaxWidth(600.dp, 1f))
    @Test fun frameFullWidthInNarrowPaneHidden() = assertEquals(600.dp, frameContentMaxWidth(600.dp, 0f))
    @Test fun drawerPaneAnimationIs300ms() = assertEquals(300, Mo.DRAWER)
}
