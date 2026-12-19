package io.github.maniramezan.kmpcomponents.sample

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.maniramezan.kmpcomponents.FormTextField
import io.github.maniramezan.kmpcomponents.ScrollableForm
import io.github.maniramezan.kmpcomponents.SectionCard

private val FORM_HEIGHT = 220.dp
private val FIELD_LABELS = listOf("Display name", "Host", "Port", "Region", "Notes")

/** A short, bounded [ScrollableForm]: five fields that overflow it, so the form scrolls and reveals a focused field. */
@Composable
internal fun ScrollableFormDemo() {
    var values by remember { mutableStateOf(List(FIELD_LABELS.size) { "" }) }
    SectionCard(
        title = "Scrollable form",
        description = "Token-spaced fields in one vertical scroll. Focus a lower field to scroll it into view.",
    ) {
        ScrollableForm(Modifier.fillMaxWidth().height(FORM_HEIGHT)) {
            FIELD_LABELS.forEachIndexed { index, label ->
                FormTextField(
                    value = values[index],
                    onValueChange = { next -> values = values.toMutableList().also { it[index] = next } },
                    label = label,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
