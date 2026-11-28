package dev.veyra.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class InitialWindowSizeTest {
    @Test
    fun largeScreensKeepThePreferredWindow() {
        assertEquals(DpSize(1180.dp, 820.dp), initialWindowSize(1920 to 1040))
        assertEquals(DpSize(1180.dp, 820.dp), initialWindowSize(null))
    }

    @Test
    fun smallScreensShrinkTheWindowInsideTheUsableArea() {
        // 1024×768 with a 40 px taskbar: the window must not start past either edge.
        assertEquals(DpSize(992.dp, 696.dp), initialWindowSize(1024 to 728))
    }

    @Test
    fun tinyScreensStillGetAUsableMinimum() {
        assertEquals(DpSize(360.dp, 480.dp), initialWindowSize(300 to 400))
    }
}
