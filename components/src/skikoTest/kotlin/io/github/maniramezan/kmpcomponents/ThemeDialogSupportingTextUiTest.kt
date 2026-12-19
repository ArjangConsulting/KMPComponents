package io.github.maniramezan.kmpcomponents

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Supporting text and the text-style emphases of the slot-based ThemeDialog.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogSupportingTextUiTest {
    @Test
    fun `supporting text is shown under the title and is not a heading`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ThemeDialog(
                    title = "Export settings",
                    onDismissRequest = {},
                    confirmAction = ThemeDialogAction("Export", {}),
                    supportingText = "Choose what to include.",
                ) { Text("Body") }
            }
        }
        onNodeWithText("Export settings").assertIsDisplayed().assert(isHeading())
        onNodeWithText("Choose what to include.").assertIsDisplayed().assert(!isHeading())
        val title = onNodeWithText("Export settings").fetchSemanticsNode().boundsInRoot
        val supporting = onNodeWithText("Choose what to include.").fetchSemanticsNode().boundsInRoot
        assertTrue(supporting.top >= title.bottom, "supporting text is not under the title: $title vs $supporting")
    }

    @Test
    fun `text and destructive emphases are clickable buttons`() = runComposeUiTest {
        var deleted = 0
        var kept = 0
        setContent {
            KmpTheme {
                ThemeDialog(
                    title = "Delete item",
                    onDismissRequest = {},
                    confirmAction = ThemeDialogAction(
                        "Delete",
                        { deleted++ },
                        emphasis = ThemeDialogActionEmphasis.DESTRUCTIVE,
                    ),
                    dismissAction = ThemeDialogAction("Keep", { kept++ }, emphasis = ThemeDialogActionEmphasis.TEXT),
                ) { Text("This cannot be undone.") }
            }
        }
        onNodeWithText("Keep").performClick()
        onNodeWithText("Delete").performClick()
        assertEquals(listOf(1, 1), listOf(deleted, kept))
    }
}
