package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Interaction tests for the slot-based ThemeDialog overload and the unchanged string overload.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogContentUiTest {
    @Test
    fun `content slot renders caller content with a heading title`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ThemeDialog(title = "Add endpoint", onDismissRequest = {
                }, confirmAction = ThemeDialogAction("Save", {})) {
                    FormTextField(value = "", onValueChange = {}, label = "Name")
                    Text("Body marker")
                }
            }
        }
        onNodeWithText("Add endpoint").assertIsDisplayed().assert(isHeading())
        onNodeWithText("Name").assertIsDisplayed()
        onNodeWithText("Body marker").assertIsDisplayed()
        onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun `confirm and dismiss actions invoke their own callbacks`() = runComposeUiTest {
        var confirmed = 0
        var dismissed = 0
        var requested = 0
        setContent {
            KmpTheme {
                ThemeDialog(
                    title = "Rename item",
                    onDismissRequest = { requested++ },
                    confirmAction = ThemeDialogAction("Apply", { confirmed++ }),
                    dismissAction = ThemeDialogAction("Not now", { dismissed++ }),
                ) { Text("Pick a name") }
            }
        }
        onNodeWithText("Not now").performClick()
        assertEquals(listOf(0, 1, 0), listOf(confirmed, dismissed, requested))
        onNodeWithText("Apply").performClick()
        assertEquals(listOf(1, 1, 0), listOf(confirmed, dismissed, requested))
    }

    @Test
    fun `action enabled states are independent`() = runComposeUiTest {
        var confirmEnabled by mutableStateOf(false)
        var dismissEnabled by mutableStateOf(true)
        var confirmed = 0
        var dismissed = 0
        setContent {
            KmpTheme {
                ThemeDialog(
                    title = "Upload",
                    onDismissRequest = {},
                    confirmAction = ThemeDialogAction("Send", { confirmed++ }, enabled = confirmEnabled),
                    dismissAction = ThemeDialogAction("Cancel", { dismissed++ }, enabled = dismissEnabled),
                ) { Text("Ready") }
            }
        }
        onNodeWithText("Send").assertIsNotEnabled().performClick()
        onNodeWithText("Cancel").assertIsEnabled().performClick()
        assertEquals(0, confirmed)
        assertEquals(1, dismissed)
        confirmEnabled = true
        dismissEnabled = false
        waitForIdle()
        onNodeWithText("Send").assertIsEnabled().performClick()
        onNodeWithText("Cancel").assertIsNotEnabled().performClick()
        assertEquals(1, confirmed)
        assertEquals(1, dismissed)
    }

    @Test
    fun `dismiss request is delivered only while dismissible`() = runComposeUiTest {
        var dismissible by mutableStateOf(false)
        var requested = 0
        setContent {
            KmpTheme {
                ThemeDialog(
                    title = "Saving",
                    onDismissRequest = { requested++ },
                    confirmAction = ThemeDialogAction("Save", {}),
                    dismissible = dismissible,
                ) { Text("Working") }
            }
        }
        onNodeWithText("Save").requestFocus()
        onNodeWithText("Save").performKeyInput { pressKey(Key.Escape) }
        onAllNodes(isRoot())[1].performTouchInput { click(Offset(1f, 1f)) }
        waitForIdle()
        assertEquals(0, requested)
        dismissible = true
        waitForIdle()
        onAllNodes(isRoot())[1].performTouchInput { click(Offset(1f, 1f)) }
        waitForIdle()
        assertEquals(1, requested)
    }

    @Test
    fun `dialog owned scroll keeps a long body reachable`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ThemeDialog(title = "Long form", onDismissRequest = {}, confirmAction = ThemeDialogAction("Done", {})) {
                    repeat(LONG_ROWS) { Text("Row $it") }
                }
            }
        }
        onNodeWithText("Done").assertIsDisplayed()
        onNodeWithText("Row 0").assertIsDisplayed()
    }

    @Test
    fun `caller owned scroll hosts a lazy list without a nested scroll crash`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ThemeDialog(
                    title = "Pick one",
                    onDismissRequest = {},
                    confirmAction = ThemeDialogAction("Choose", {}),
                    bodyScroll = ThemeDialogBodyScroll.CALLER,
                ) {
                    LazyColumn { items((0 until LONG_ROWS).toList()) { Text("Option $it") } }
                }
            }
        }
        onNodeWithText("Option 0").assertIsDisplayed()
        onNodeWithText("Choose").assertIsDisplayed()
    }

    // A height limit stands in for a short window, which only the desktop tests can set.
    @Test
    fun `caller owned scroll keeps a usable list and reaches its action when the dialog is too short to pin both`() =
        runComposeUiTest {
            setContent {
                KmpTheme {
                    ThemeDialog(
                        title = "Pick one",
                        onDismissRequest = {},
                        confirmAction = ThemeDialogAction("Choose", {}),
                        modifier = Modifier.heightIn(max = SHORT_DIALOG),
                        bodyScroll = ThemeDialogBodyScroll.CALLER,
                        supportingText = "The choice applies to every new item.",
                    ) {
                        LazyColumn { items((0 until LONG_ROWS).toList()) { Text("Option $it") } }
                    }
                }
            }
            val list = onNode(hasScrollToIndexAction())
            list.performScrollTo()
            onNodeWithText("Option 0").assertIsDisplayed()
            val listHeight = list.fetchSemanticsNode().size.height
            val minimum = with(density) { CALLER_MIN_BODY.toPx() }
            assertTrue(listHeight >= minimum, "the list is $listHeight px tall but needs $minimum")
            list.performScrollToIndex(LONG_ROWS - 1)
            onNodeWithText("Option ${LONG_ROWS - 1}").assertIsDisplayed()
            onNode(hasText("Choose") and hasClickAction()).performScrollTo().assertIsDisplayed()
        }

    @Test
    fun `string overload resolves for positional and named calls`() = runComposeUiTest {
        var confirmed = 0
        var dismissed = 0
        var showPositional by mutableStateOf(true)
        setContent {
            KmpTheme {
                if (showPositional) {
                    ThemeDialog("Positional", "Body text", "OK", { confirmed++ }, { dismissed++ })
                } else {
                    ThemeDialog(
                        title = "Named",
                        text = "Body text",
                        confirmText = "Yes",
                        onConfirm = { confirmed++ },
                        onDismissRequest = { dismissed++ },
                        dismissText = "No",
                        destructive = true,
                    )
                }
            }
        }
        onNodeWithText("Positional").assert(isHeading())
        onNodeWithText("OK").performClick()
        onNodeWithText("No").assertDoesNotExist()
        showPositional = false
        waitForIdle()
        onNodeWithText("Named").assert(isHeading())
        onNodeWithText("No").performClick()
        onNodeWithText("Yes").performClick()
        assertEquals(listOf(2, 1), listOf(confirmed, dismissed))
    }

    @Test
    fun `confirm dialog behavior is unchanged`() = runComposeUiTest {
        var confirmed = 0
        var dismissed = 0
        setContent {
            KmpTheme {
                ConfirmDialog(title = "Delete?", message = "Gone.", onConfirm = {
                    confirmed++
                }, onDismiss = { dismissed++ })
            }
        }
        onNodeWithText("Gone.").assertIsDisplayed()
        onNodeWithText("Cancel").performClick()
        onNodeWithText("Confirm").performClick()
        assertEquals(listOf(1, 1), listOf(confirmed, dismissed))
    }

    private companion object {
        const val LONG_ROWS = 60
        val SHORT_DIALOG = 200.dp
        val CALLER_MIN_BODY = 96.dp
    }
}
