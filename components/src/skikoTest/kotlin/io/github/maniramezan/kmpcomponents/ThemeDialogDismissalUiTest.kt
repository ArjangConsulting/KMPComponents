package io.github.maniramezan.kmpcomponents

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlin.test.Test
import kotlin.test.assertEquals

// Esc and outside-click dismissal of ThemeDialog, using the test recipe documented in
// docs/forms-and-dialogs.md. Key events sent with performKeyInput never reach a dialog's back handler
// in a ComposeUiTest, so Esc is delivered as a completed back event through a test navigation input.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogDismissalUiTest {
    @Test
    fun `back event dismisses a dismissible dialog`() = runComposeUiTest {
        val back = DirectNavigationEventInput()
        var requested = 0
        setContent { BackInput(back) { Dialog(dismissible = true, onDismissRequest = { requested++ }) } }
        runOnIdle { back.backCompleted() }
        waitForIdle()
        assertEquals(1, requested)
    }

    @Test
    fun `back event is ignored while the dialog is not dismissible`() = runComposeUiTest {
        val back = DirectNavigationEventInput()
        var requested = 0
        setContent { BackInput(back) { Dialog(dismissible = false, onDismissRequest = { requested++ }) } }
        runOnIdle { back.backCompleted() }
        waitForIdle()
        assertEquals(0, requested)
    }

    @Test
    fun `outside click dismisses a dismissible dialog`() = runComposeUiTest {
        var requested = 0
        setContent { Dialog(dismissible = true, onDismissRequest = { requested++ }) }
        onAllNodes(isRoot())[1].performTouchInput { click(Offset(1f, 1f)) }
        waitForIdle()
        assertEquals(1, requested)
    }

    @Test
    fun `outside click is ignored while the dialog is not dismissible`() = runComposeUiTest {
        var requested = 0
        setContent { Dialog(dismissible = false, onDismissRequest = { requested++ }) }
        onAllNodes(isRoot())[1].performTouchInput { click(Offset(1f, 1f)) }
        waitForIdle()
        assertEquals(0, requested)
    }

    @Composable
    private fun BackInput(input: DirectNavigationEventInput, content: @Composable () -> Unit) {
        val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
        DisposableEffect(dispatcher) {
            dispatcher.addInput(input)
            onDispose { dispatcher.removeInput(input) }
        }
        content()
    }

    @Composable
    private fun Dialog(dismissible: Boolean, onDismissRequest: () -> Unit) {
        KmpTheme {
            ThemeDialog(
                title = "Rename item",
                onDismissRequest = onDismissRequest,
                confirmAction = ThemeDialogAction("Apply", {}),
                dismissible = dismissible,
            ) { Text("Pick a name") }
        }
    }
}
