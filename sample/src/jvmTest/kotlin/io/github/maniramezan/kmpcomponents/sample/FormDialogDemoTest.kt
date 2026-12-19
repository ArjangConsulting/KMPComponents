package io.github.maniramezan.kmpcomponents.sample

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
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

    @Test
    fun `dialog visibility and typed host survive state restoration`() = runDesktopComposeUiTest(
        width = 560,
        height = 900,
    ) {
        var registry by mutableStateOf(SaveableStateRegistry(restoredValues = null, canBeSaved = { true }))
        var shown by mutableStateOf(true)
        setContent {
            if (shown) {
                CompositionLocalProvider(
                    LocalSaveableStateRegistry provides registry,
                    LocalReduceMotionEnabled provides true,
                ) { KmpTheme { FormDialogDemo() } }
            }
        }
        onNodeWithText("Add endpoint…").performClick()
        onNodeWithText("Host").performTextInput("api.example.test")
        val saved = registry.performSave()
        registry = SaveableStateRegistry(restoredValues = saved, canBeSaved = { true })
        shown = false
        waitForIdle()
        shown = true
        waitForIdle()
        onNodeWithText("Add endpoint").assertIsDisplayed()
        onNodeWithText("api.example.test", substring = true).assertIsDisplayed()
    }

    @Test
    fun `export dialog shows supporting text and closes from its text action`() = runDesktopComposeUiTest(
        width = 1024,
        height = 900,
    ) {
        setContent {
            CompositionLocalProvider(LocalReduceMotionEnabled provides true) { KmpTheme { FormDialogDemo() } }
        }
        onNodeWithText("Export settings…").performClick()
        onNodeWithText("Pick what the example file includes. The export is simulated.").assertIsDisplayed()
        onNodeWithText("Cancel").performClick()
        onNodeWithText("Export settings").assertDoesNotExist()
        onNodeWithText("Export settings…").performClick()
        onNodeWithText("Export").performClick()
        onNodeWithText("Exported an example file (simulated)").assertIsDisplayed()
    }
}
