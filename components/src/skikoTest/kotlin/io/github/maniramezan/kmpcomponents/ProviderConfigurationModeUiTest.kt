package io.github.maniramezan.kmpcomponents

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SECRET = "SENTINEL-9e41"
private val labels = ProviderConfigurationLabels()

private val allModes = ProviderIdentitySource.entries.flatMap { identity ->
    ApiKeyRequirement.entries.map { key -> ProviderConfigurationMode(identity, key) }
}

private fun ProviderConfigurationMode.visibleLabels(): List<String> = buildList {
    if (identity == ProviderIdentitySource.EDITABLE) add(labels.providerName)
    add(labels.baseUrl)
    add(labels.model)
    when (apiKey) {
        ApiKeyRequirement.HIDDEN -> Unit
        ApiKeyRequirement.OPTIONAL -> add(labels.apiKeyOptional)
        ApiKeyRequirement.REQUIRED -> add(labels.apiKey)
    }
}

private val allFieldLabels = listOf(
    labels.providerName,
    labels.baseUrl,
    labels.model,
    labels.apiKey,
    labels.apiKeyOptional,
)

// Interaction tests for ProviderConfigurationForm's identity and API key modes.
@OptIn(ExperimentalTestApi::class)
class ProviderConfigurationModeUiTest {
    private val stored = ProviderConfigurationState(
        providerName = "Example",
        baseUrl = "https://api.example.test/v1",
        model = "example-large",
        apiKey = SECRET,
    )

    @Test
    fun `every mode shows exactly its visible fields with the right labels`() {
        for (mode in allModes) {
            runComposeUiTest {
                setContent {
                    KmpTheme {
                        ProviderConfigurationForm(state = ProviderConfigurationState(), onStateChange = {}, mode = mode)
                    }
                }
                val visible = mode.visibleLabels()
                for (label in allFieldLabels) {
                    val expected = if (label in visible) 1 else 0
                    onAllNodesWithText(label).assertCountEquals(expected)
                }
                val expectedToggles = if (mode.apiKey == ApiKeyRequirement.HIDDEN) 0 else 1
                onAllNodesWithText(labels.showSecret).assertCountEquals(expectedToggles)
            }
        }
    }

    @Test
    fun `the legacy overload keeps four fields and relabels an optional key`() = runComposeUiTest {
        var required by mutableStateOf(true)
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(),
                    onStateChange = {},
                    apiKeyRequired = required,
                )
            }
        }
        onNodeWithText(labels.providerName).assertExists()
        onNodeWithText(labels.apiKey).assertExists()
        required = false
        waitForIdle()
        onNodeWithText(labels.apiKeyOptional).assertExists()
        onAllNodesWithText(labels.apiKey).assertCountEquals(0)
    }

    @Test
    fun `errors wait for the flag and hidden fields never show one`() {
        for (mode in allModes) {
            runComposeUiTest {
                var show by mutableStateOf(false)
                setContent {
                    KmpTheme {
                        ProviderConfigurationForm(
                            state = ProviderConfigurationState(),
                            onStateChange = {},
                            mode = mode,
                            showValidationErrors = show,
                        )
                    }
                }
                onAllNodesWithText(labels.requiredError).assertCountEquals(0)
                show = true
                waitForIdle()
                val expected = mode.visibleLabels().size - if (mode.apiKey == ApiKeyRequirement.OPTIONAL) 1 else 0
                onAllNodesWithText(labels.requiredError).assertCountEquals(expected)
            }
        }
    }

    @Test
    fun `edits report the full state and keep hidden values`() {
        for (mode in allModes) {
            runComposeUiTest {
                var state by mutableStateOf(stored)
                setContent {
                    KmpTheme {
                        ProviderConfigurationForm(state = state, onStateChange = { state = it }, mode = mode)
                    }
                }
                val visible = mode.visibleLabels()
                val markers = mapOf(
                    labels.providerName to "~p",
                    labels.baseUrl to "~u",
                    labels.model to "~m",
                    labels.apiKey to "~k",
                    labels.apiKeyOptional to "~k",
                )
                for (label in visible) {
                    onNode(hasSetTextAction() and hasText(label)).performTextInput(markers.getValue(label))
                }
                waitForIdle()
                val editedName = labels.providerName in visible
                val editedKey = labels.apiKey in visible || labels.apiKeyOptional in visible
                assertEquals(editedName, "~p" in state.providerName, "$mode name")
                assertEquals(editedKey, "~k" in state.apiKey, "$mode key")
                assertEquals(true, "~u" in state.baseUrl, "$mode url")
                assertEquals(true, "~m" in state.model, "$mode model")
                if (!editedName) assertEquals(stored.providerName, state.providerName, "$mode name kept")
                if (!editedKey) assertEquals(stored.apiKey, state.apiKey, "$mode key kept")
            }
        }
    }

    @Test
    fun `hiding the key keeps it and showing it again restores the field`() = runComposeUiTest {
        var keyMode by mutableStateOf(ApiKeyRequirement.REQUIRED)
        var state by mutableStateOf(stored)
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = state,
                    onStateChange = { state = it },
                    mode = ProviderConfigurationMode(apiKey = keyMode),
                )
            }
        }
        keyMode = ApiKeyRequirement.HIDDEN
        waitForIdle()
        onAllNodesWithText(labels.apiKey).assertCountEquals(0)
        assertEquals(SECRET, state.apiKey)
        keyMode = ApiKeyRequirement.OPTIONAL
        waitForIdle()
        onNodeWithText(labels.apiKeyOptional).assertExists()
        assertEquals(SECRET, state.apiKey)
    }

    @Test
    fun `an external identity change hides a revealed key and an edit does not`() = runComposeUiTest {
        var state by mutableStateOf(stored)
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = state,
                    onStateChange = { state = it },
                    mode = ProviderConfigurationMode(identity = ProviderIdentitySource.EXTERNAL),
                )
            }
        }
        onNodeWithText(labels.showSecret).performClick()
        onNodeWithText(labels.hideSecret).assertExists()
        onNode(hasSetTextAction() and hasText(labels.model)).performTextInput("2")
        waitForIdle()
        onNodeWithText(labels.hideSecret).assertExists()
        state = state.copy(providerName = "Other", apiKey = "${SECRET}b")
        waitForIdle()
        onNodeWithText(labels.showSecret).assertExists()
        onAllNodesWithText(labels.hideSecret).assertCountEquals(0)
    }

    @Test
    fun `an editable identity keeps a revealed key while the name is typed`() = runComposeUiTest {
        var state by mutableStateOf(stored)
        setContent {
            KmpTheme {
                ProviderConfigurationForm(state = state, onStateChange = {
                    state = it
                }, mode = ProviderConfigurationMode())
            }
        }
        onNodeWithText(labels.showSecret).performClick()
        onNode(hasSetTextAction() and hasText(labels.providerName)).performTextInput("2")
        waitForIdle()
        onNodeWithText(labels.hideSecret).assertExists()
    }

    @Test
    fun `the ime moves through visible fields and the last one calls onDone`() {
        for (mode in allModes) {
            runComposeUiTest {
                var done = 0
                setContent {
                    KmpTheme {
                        ProviderConfigurationForm(
                            state = stored,
                            onStateChange = {},
                            mode = mode,
                            onDone = { done++ },
                        )
                    }
                }
                val visible = mode.visibleLabels()
                visible.forEachIndexed { index, label ->
                    val field = onNode(hasSetTextAction() and hasText(label))
                    field.requestFocus()
                    field.assertIsFocused()
                    field.performImeAction()
                    waitForIdle()
                    if (index < visible.lastIndex) {
                        assertEquals(0, done, "$mode before the last field")
                        onNode(hasSetTextAction() and hasText(visible[index + 1])).assertIsFocused()
                    } else {
                        assertEquals(1, done, "$mode on the last field")
                    }
                }
            }
        }
    }

    @Test
    fun `a disabled form disables every visible field and the toggle`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ProviderConfigurationForm(state = stored, onStateChange = {
                }, mode = ProviderConfigurationMode(), enabled = false)
            }
        }
        onNodeWithText(labels.model).assertIsNotEnabled()
        onNodeWithText(labels.showSecret).assertIsNotEnabled()
    }

    @Test
    fun `a hidden key is absent from the tree and a shown key is masked`() {
        val rawSecret = SemanticsMatcher("editable text is the raw secret") {
            it.config.getOrNull(SemanticsProperties.EditableText)?.text == SECRET
        }
        for (mode in allModes) {
            runComposeUiTest {
                setContent {
                    KmpTheme {
                        ProviderConfigurationForm(state = stored, onStateChange = {}, mode = mode)
                    }
                }
                onAllNodes(rawSecret).assertCountEquals(0)
                if (mode.apiKey == ApiKeyRequirement.HIDDEN) {
                    onAllNodes(hasSetTextAction() and hasText(labels.apiKey)).assertCountEquals(0)
                    onAllNodes(hasSetTextAction() and hasText(labels.apiKeyOptional)).assertCountEquals(0)
                }
            }
        }
    }
}
