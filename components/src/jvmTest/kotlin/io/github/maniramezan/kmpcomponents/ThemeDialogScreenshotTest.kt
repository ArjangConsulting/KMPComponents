package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.RoborazziOptions
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test

// Golden images of the slot-based ThemeDialog showing a form with an error and a loading row.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogScreenshotTest {
    @Test
    fun `form dialog in light mode`() = capture("theme-dialog-light", ThemeMode.LIGHT)

    @Test
    fun `form dialog in dark mode`() = capture("theme-dialog-dark", ThemeMode.DARK)

    @Test
    fun `form dialog at double font scale`() = capture("theme-dialog-font-200", ThemeMode.LIGHT, fontScale = 2f)

    @Test
    fun `dialog with supporting text and text emphasis actions`() = capture(
        "theme-dialog-supporting-text-light",
        ThemeMode.LIGHT,
        confirmLabel = "Delete",
    ) { SupportingTextDialogExample() }

    private fun capture(
        name: String,
        mode: ThemeMode,
        fontScale: Float = 1f,
        confirmLabel: String = "Save",
        dialog: @Composable () -> Unit = { FormDialogExample() },
    ) = runDesktopComposeUiTest(
        width = WINDOW_WIDTH,
        height = WINDOW_HEIGHT,
    ) {
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
                LocalReduceMotionEnabled provides true,
            ) {
                KmpTheme(mode = mode) {
                    Surface(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) { dialog() } }
                }
            }
        }
        onNodeWithText(confirmLabel).assertIsDisplayed()
        onAllNodes(isRoot())[0].captureRoboImage("$SNAPSHOT_DIR/$name.png", roborazziOptions = OPTIONS)
    }

    private companion object {
        const val SNAPSHOT_DIR = "src/jvmTest/snapshots"
        const val WINDOW_WIDTH = 480
        const val WINDOW_HEIGHT = 720

        // Allow antialiasing noise between machines; real regressions change far more pixels.
        val OPTIONS = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))
    }
}

@Composable
private fun FormDialogExample() {
    ThemeDialog(
        title = "Add endpoint",
        onDismissRequest = {},
        confirmAction = ThemeDialogAction("Save", {}, enabled = false),
        dismissAction = ThemeDialogAction("Cancel", {}),
        dismissible = false,
    ) {
        FormTextField(
            value = "api.example.test",
            onValueChange = {},
            label = "Host",
            modifier = Modifier.fillMaxWidth(),
            errorText = "Enter a valid host name",
        )
        FormTextField(
            value = "user@example.com",
            onValueChange = {},
            label = "Account",
            modifier = Modifier.fillMaxWidth(),
            enabled = false,
        )
        InlineProgressIndicator(label = "Checking connection")
        StatusMessage(
            message = "The last attempt did not finish.",
            modifier = Modifier.fillMaxWidth(),
            tone = StatusTone.ERROR,
        )
    }
}

@Composable
private fun SupportingTextDialogExample() {
    ThemeDialog(
        title = "Delete endpoint",
        onDismissRequest = {},
        confirmAction = ThemeDialogAction("Delete", {}, emphasis = ThemeDialogActionEmphasis.DESTRUCTIVE),
        dismissAction = ThemeDialogAction("Cancel", {}, emphasis = ThemeDialogActionEmphasis.TEXT),
        supportingText = "api.example.test will stop receiving requests.",
    ) {
        StatusMessage(
            message = "Saved requests for this endpoint are kept.",
            modifier = Modifier.fillMaxWidth(),
            tone = StatusTone.INFO,
        )
    }
}
