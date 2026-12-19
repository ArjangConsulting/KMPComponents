package io.github.maniramezan.kmpcomponents.sample

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import io.github.maniramezan.kmpcomponents.FormTextField
import io.github.maniramezan.kmpcomponents.InlineProgressIndicator
import io.github.maniramezan.kmpcomponents.SecondaryButton
import io.github.maniramezan.kmpcomponents.SectionCard
import io.github.maniramezan.kmpcomponents.StatusMessage
import io.github.maniramezan.kmpcomponents.StatusTone
import io.github.maniramezan.kmpcomponents.ThemeCheckbox
import io.github.maniramezan.kmpcomponents.ThemeDialog
import io.github.maniramezan.kmpcomponents.ThemeDialogAction
import io.github.maniramezan.kmpcomponents.ThemeDialogActionEmphasis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SAVE_MILLIS = 1_500L

/** A body width wider than Material's 560 dp maximum, to show `ThemeDialog(width = ...)`. */
private val WIDE_DIALOG_WIDTH = 640.dp

/**
 * A form inside [ThemeDialog]: a field, a validation error, and a simulated save that blocks
 * dismissal and disables both actions while it runs. The dialog's visibility, the typed host, and
 * the result survive configuration changes such as rotation; an in-flight simulated save does not,
 * so it simply ends and the dialog stays open.
 */
@Composable
internal fun FormDialogDemo() {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var host by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var result by rememberSaveable { mutableStateOf<String?>(null) }
    var showWideDialog by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val hostError = if (showError && !isValidHost(host)) "Enter a host such as api.example.test" else null

    SectionCard(
        title = "Form dialog",
        description = "A ThemeDialog with a form body. The save is simulated; no network request is made. " +
            "The export dialog adds supporting text, a fixed width, and a text-style dismiss action.",
    ) {
        SecondaryButton(
            text = "Add endpoint…",
            onClick = {
                host = ""
                showError = false
                showDialog = true
            },
        )
        SecondaryButton(text = "Export settings…", onClick = { showWideDialog = true })
        result?.let { Text(it) }
    }

    if (showWideDialog) {
        WideDialogExample(
            onExport = {
                showWideDialog = false
                result = "Exported an example file (simulated)"
            },
            onClose = { showWideDialog = false },
        )
    }

    if (showDialog) {
        val hostFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { hostFocus.requestFocus() }
        ThemeDialog(
            title = "Add endpoint",
            onDismissRequest = { showDialog = false },
            confirmAction = ThemeDialogAction(
                label = "Save",
                enabled = !saving,
                onClick = {
                    showError = true
                    if (isValidHost(host)) {
                        saving = true
                        scope.launch {
                            delay(SAVE_MILLIS)
                            saving = false
                            showDialog = false
                            result = "Saved an example endpoint"
                        }
                    }
                },
            ),
            dismissAction = ThemeDialogAction(label = "Cancel", enabled = !saving, onClick = { showDialog = false }),
            dismissible = !saving,
        ) {
            FormTextField(
                value = host,
                onValueChange = {
                    host = it
                    showError = false
                },
                label = "Host",
                modifier = Modifier.fillMaxWidth().focusRequester(hostFocus),
                enabled = !saving,
                placeholder = "api.example.test",
                errorText = hostError,
            )
            if (saving) {
                InlineProgressIndicator(label = "Saving (simulated)…")
            } else {
                StatusMessage(
                    message = "Back, Esc, and an outside tap are ignored while saving.",
                    modifier = Modifier.fillMaxWidth(),
                    tone = StatusTone.INFO,
                )
            }
        }
    }
}

private fun isValidHost(host: String): Boolean = host.trim().let { it.isNotEmpty() && it.contains('.') && ' ' !in it }

/**
 * A [ThemeDialog] wider than Material's maximum, with supporting text under the title and a
 * text-style dismiss action. Nothing is written; the export is simulated.
 */
@Composable
private fun WideDialogExample(onExport: () -> Unit, onClose: () -> Unit) {
    var includeThemes by rememberSaveable { mutableStateOf(true) }
    var includeLayouts by rememberSaveable { mutableStateOf(false) }
    ThemeDialog(
        title = "Export settings",
        onDismissRequest = onClose,
        confirmAction = ThemeDialogAction(label = "Export", onClick = onExport),
        dismissAction = ThemeDialogAction(
            label = "Cancel",
            onClick = onClose,
            emphasis = ThemeDialogActionEmphasis.TEXT,
        ),
        supportingText = "Pick what the example file includes. The export is simulated.",
        width = WIDE_DIALOG_WIDTH,
    ) {
        ThemeCheckbox(checked = includeThemes, onCheckedChange = { includeThemes = it }, label = "Themes")
        ThemeCheckbox(checked = includeLayouts, onCheckedChange = { includeLayouts = it }, label = "Window layouts")
    }
}
