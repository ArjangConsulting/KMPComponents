package io.github.maniramezan.kmpcomponents.sample

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.maniramezan.kmpcomponents.KmpTheme
import io.github.maniramezan.kmpcomponents.LocalReduceMotionEnabled
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class FormDialogDemoTest {
    @Test
    fun `form dialog validates then blocks actions while saving`() = runDesktopComposeUiTest(
        width = 560,
        height = 900,
    ) {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalReduceMotionEnabled provides true) { KmpTheme { FormDialogDemo() } }
        }
        onNodeWithText("Add endpoint…").performClick()
        mainClock.advanceTimeByFrame()
        onNodeWithText("Save").performClick()
        mainClock.advanceTimeByFrame()
        onNodeWithText("Enter a host such as api.example.test").assertIsDisplayed()
        onNodeWithText("Host").performTextInput("api.example.test")
        mainClock.advanceTimeByFrame()
        onNodeWithText("Save").performClick()
        mainClock.advanceTimeByFrame()
        onNodeWithText("Saving (simulated)…").assertIsDisplayed()
        onNodeWithText("Save").assertIsNotEnabled()
        onNodeWithText("Cancel").assertIsNotEnabled()
        mainClock.advanceTimeBy(2_000)
        onNodeWithText("Saved an example endpoint").assertIsDisplayed()
        onNodeWithText("Cancel").assertDoesNotExist()
    }
}
