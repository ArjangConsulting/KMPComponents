package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

// Capturing a ThemeDialog to an image in a desktop test, per docs/forms-and-dialogs.md. A host that
// composes only the dialog has an empty main root, so the image must come from the dialog's own root
// (index 1) or the host must be given a size first.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogCaptureDesktopTest {
    @Test
    fun `dialog only host captures through the dialog root`() = runDesktopComposeUiTest(WIDTH, HEIGHT) {
        setContent { KmpTheme { Dialog() } }
        onNodeWithText("Apply").assertIsDisplayed()
        val image = onAllNodes(isRoot())[1].captureToImage()
        assertTrue(image.width > 0 && image.height > 0)
    }

    @Test
    fun `dialog only host cannot capture its empty main root`() = runDesktopComposeUiTest(WIDTH, HEIGHT) {
        setContent { KmpTheme { Dialog() } }
        onNodeWithText("Apply").assertIsDisplayed()
        val failure = assertFails { onAllNodes(isRoot())[0].captureToImage() }
        assertEquals("Can't wrap nullptr", failure.message)
    }

    @Test
    fun `filled surface host captures the window with the dialog through the main root`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            setContent { KmpTheme { Surface(Modifier.fillMaxSize()) { Dialog() } } }
            onNodeWithText("Apply").assertIsDisplayed()
            val image = onAllNodes(isRoot())[0].captureToImage()
            assertEquals(WIDTH to HEIGHT, image.width to image.height)
        }

    @Composable
    private fun Dialog() {
        ThemeDialog(
            title = "Rename item",
            onDismissRequest = {},
            confirmAction = ThemeDialogAction("Apply", {}),
        ) { Text("Pick a name") }
    }

    private companion object {
        const val WIDTH = 480
        const val HEIGHT = 720
    }
}
