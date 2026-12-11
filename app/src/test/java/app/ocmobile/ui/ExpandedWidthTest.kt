package app.ocmobile.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedWidthTest {
    @Test fun belowThresholdIsCompact() = assertFalse(isExpandedWidth(599))
    @Test fun atThresholdIsExpanded() = assertTrue(isExpandedWidth(600))
    @Test fun aboveThresholdIsExpanded() = assertTrue(isExpandedWidth(900))
    @Test fun zeroIsCompact() = assertFalse(isExpandedWidth(0))
    @Test fun negativeIsCompact() = assertFalse(isExpandedWidth(-1))
}
