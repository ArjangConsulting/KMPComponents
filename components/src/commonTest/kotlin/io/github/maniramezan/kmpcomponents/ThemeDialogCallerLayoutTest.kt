package io.github.maniramezan.kmpcomponents

import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeDialogCallerLayoutTest {
    @Test
    fun `a body that keeps its minimum gets everything the pinned header and actions leave`() {
        assertEquals(104, bodyMaxHeight(viewport = 224, header = 40, actions = 72))
        assertEquals(MIN_BODY, bodyMaxHeight(viewport = 216, header = 40, actions = 72))
    }

    @Test
    fun `one pixel under the minimum the header stops counting and the body grows`() {
        assertEquals(143, bodyMaxHeight(viewport = 215, header = 40, actions = 72))
    }

    @Test
    fun `a body that cannot keep its minimum fills the space above the actions`() {
        assertEquals(124, bodyMaxHeight(viewport = 204, header = 160, actions = 80))
    }

    @Test
    fun `the body never drops under its minimum when the actions alone overflow`() {
        assertEquals(MIN_BODY, bodyMaxHeight(viewport = 64, header = 72, actions = 64))
        assertEquals(MIN_BODY, bodyMaxHeight(viewport = 0, header = 72, actions = 64))
        assertEquals(MIN_BODY, bodyMaxHeight(viewport = -16, header = 72, actions = 64))
    }

    @Test
    fun `the body height is never negative without a minimum`() {
        assertEquals(
            0,
            themeDialogCallerBodyMaxHeight(viewport = 10, header = 72, actions = 64, gap = GAP, minBody = 0),
        )
    }

    private fun bodyMaxHeight(viewport: Int, header: Int, actions: Int): Int =
        themeDialogCallerBodyMaxHeight(viewport, header, actions, gap = GAP, minBody = MIN_BODY)

    private companion object {
        const val GAP = 8
        const val MIN_BODY = 96
    }
}
