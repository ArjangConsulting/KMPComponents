package io.github.maniramezan.kmpcomponents

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val fieldLabels = ProviderConfigurationLabels()

// Per-field error display and focus-loss reporting for ProviderConfigurationForm's mode overload.
@OptIn(ExperimentalTestApi::class)
class ProviderConfigurationFieldErrorsUiTest {
    private fun androidx.compose.ui.test.ComposeUiTest.field(label: String) =
        onNode(hasSetTextAction() and hasText(label))

    @Test
    fun `blurring a field reports that field`() = runComposeUiTest {
        val lost = mutableListOf<ProviderConfigurationField>()
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(),
                    onStateChange = {},
                    mode = ProviderConfigurationMode(),
                    onFieldFocusLost = { lost += it },
                )
            }
        }
        field(fieldLabels.providerName).requestFocus()
        waitForIdle()
        assertEquals(emptyList(), lost)
        field(fieldLabels.baseUrl).requestFocus()
        waitForIdle()
        assertEquals(listOf(ProviderConfigurationField.PROVIDER_NAME), lost)
        field(fieldLabels.model).requestFocus()
        waitForIdle()
        assertEquals(listOf(ProviderConfigurationField.PROVIDER_NAME, ProviderConfigurationField.BASE_URL), lost)
    }

    @Test
    fun `focusing the reveal toggle is not leaving the key field`() = runComposeUiTest {
        val lost = mutableListOf<ProviderConfigurationField>()
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(apiKey = "k"),
                    onStateChange = {},
                    mode = ProviderConfigurationMode(),
                    onFieldFocusLost = { lost += it },
                )
            }
        }
        field(fieldLabels.apiKey).requestFocus()
        onNodeWithText(fieldLabels.showSecret).requestFocus()
        waitForIdle()
        onNodeWithText(fieldLabels.showSecret).assertIsFocused()
        assertEquals(emptyList(), lost)
        field(fieldLabels.model).requestFocus()
        waitForIdle()
        assertEquals(listOf(ProviderConfigurationField.API_KEY), lost)
    }

    @Test
    fun `hidden fields never report`() = runComposeUiTest {
        val lost = mutableListOf<ProviderConfigurationField>()
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(),
                    onStateChange = {},
                    mode = ProviderConfigurationMode(
                        identity = ProviderIdentitySource.EXTERNAL,
                        apiKey = ApiKeyRequirement.HIDDEN,
                    ),
                    onFieldFocusLost = { lost += it },
                )
            }
        }
        field(fieldLabels.baseUrl).requestFocus()
        field(fieldLabels.model).requestFocus()
        field(fieldLabels.baseUrl).requestFocus()
        waitForIdle()
        assertEquals(
            listOf(ProviderConfigurationField.BASE_URL, ProviderConfigurationField.MODEL),
            lost,
        )
        assertTrue(
            lost.none {
                it == ProviderConfigurationField.PROVIDER_NAME ||
                    it == ProviderConfigurationField.API_KEY
            },
        )
    }

    @Test
    fun `an error shows only for the listed fields`() = runComposeUiTest {
        var touched by mutableStateOf(emptySet<ProviderConfigurationField>())
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(),
                    onStateChange = {},
                    mode = ProviderConfigurationMode(),
                    showErrorsFor = touched,
                )
            }
        }
        onAllNodesWithText(fieldLabels.requiredError).assertCountEquals(0)
        touched = setOf(ProviderConfigurationField.MODEL)
        waitForIdle()
        onAllNodesWithText(fieldLabels.requiredError).assertCountEquals(1)
        touched = setOf(ProviderConfigurationField.MODEL, ProviderConfigurationField.API_KEY)
        waitForIdle()
        onAllNodesWithText(fieldLabels.requiredError).assertCountEquals(2)
    }

    @Test
    fun `touched fields from focus loss drive their own errors`() = runComposeUiTest {
        var touched by mutableStateOf(emptySet<ProviderConfigurationField>())
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(),
                    onStateChange = {},
                    mode = ProviderConfigurationMode(),
                    showErrorsFor = touched,
                    onFieldFocusLost = { touched += it },
                )
            }
        }
        field(fieldLabels.model).requestFocus()
        field(fieldLabels.baseUrl).requestFocus()
        waitForIdle()
        assertEquals(setOf(ProviderConfigurationField.MODEL), touched)
        onAllNodesWithText(fieldLabels.requiredError).assertCountEquals(1)
    }

    @Test
    fun `the show everything flag still shows every error`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(),
                    onStateChange = {},
                    mode = ProviderConfigurationMode(),
                    showValidationErrors = true,
                    showErrorsFor = setOf(ProviderConfigurationField.MODEL),
                )
            }
        }
        onAllNodesWithText(fieldLabels.requiredError).assertCountEquals(4)
    }

    @Test
    fun `a null base url placeholder leaves no placeholder node`() = runComposeUiTest {
        var placeholder by mutableStateOf<String?>("https://")
        setContent {
            KmpTheme {
                ProviderConfigurationForm(
                    state = ProviderConfigurationState(),
                    onStateChange = {},
                    mode = ProviderConfigurationMode(),
                    labels = ProviderConfigurationLabels(baseUrlPlaceholder = placeholder),
                )
            }
        }
        field(fieldLabels.baseUrl).requestFocus()
        waitForIdle()
        onAllNodesWithText("https://", substring = false, useUnmergedTree = true).assertCountEquals(1)
        placeholder = null
        waitForIdle()
        onAllNodesWithText("https://", substring = false, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `errors at 200 percent font scale stay inside the form width`() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                KmpTheme {
                    ProviderConfigurationForm(
                        state = ProviderConfigurationState(baseUrl = "ftp://x"),
                        onStateChange = {},
                        mode = ProviderConfigurationMode(),
                        showErrorsFor = ProviderConfigurationField.entries.toSet(),
                    )
                }
            }
        }
        val urlField = field(fieldLabels.baseUrl).getUnclippedBoundsInRoot()
        val urlMessage = onNodeWithText(fieldLabels.invalidUrlError, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(
            urlMessage.left >= urlField.left && urlMessage.right <= urlField.right &&
                urlMessage.bottom <= urlField.bottom,
            "Error text overflows its field: $urlMessage in $urlField",
        )
        val modelField = field(fieldLabels.model).getUnclippedBoundsInRoot()
        val required = onAllNodesWithText(fieldLabels.requiredError, useUnmergedTree = true)
        required.assertCountEquals(3)
        val lastMessage = required[2].getUnclippedBoundsInRoot()
        assertTrue(
            lastMessage.right <= modelField.right && lastMessage.left >= modelField.left,
            "Required text overflows the field column: $lastMessage in $modelField",
        )
    }
}
