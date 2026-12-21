package io.github.maniramezan.kmpcomponents

import androidx.compose.material3.Text
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ThemeDialogSupportingContentUiTest {
    @Test
    fun `supporting content stacks its lines between the title and the body`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ThemeDialog(
                    title = "Rename item",
                    onDismissRequest = {},
                    confirmAction = ThemeDialogAction("Apply", {}),
                    supportingContent = {
                        Text("First line")
                        Text("Second line")
                    },
                ) { Text("Body") }
            }
        }
        val tops = listOf("Rename item", "First line", "Second line", "Body").map { text ->
            onNodeWithText(text).assertIsDisplayed().fetchSemanticsNode().positionInRoot.y
        }
        assertTrue(tops.zipWithNext().all { (above, below) -> above < below }, "out of order: $tops")
        onNodeWithText("First line").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))
    }
}
