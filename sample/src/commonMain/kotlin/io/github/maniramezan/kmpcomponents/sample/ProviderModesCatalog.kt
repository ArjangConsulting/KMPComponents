package io.github.maniramezan.kmpcomponents.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.maniramezan.kmpcomponents.ApiKeyRequirement
import io.github.maniramezan.kmpcomponents.MenuPicker
import io.github.maniramezan.kmpcomponents.ProviderConfigurationField
import io.github.maniramezan.kmpcomponents.ProviderConfigurationForm
import io.github.maniramezan.kmpcomponents.ProviderConfigurationMode
import io.github.maniramezan.kmpcomponents.ProviderConfigurationState
import io.github.maniramezan.kmpcomponents.ProviderIdentitySource
import io.github.maniramezan.kmpcomponents.SectionCard
import io.github.maniramezan.kmpcomponents.StatusMessage
import io.github.maniramezan.kmpcomponents.StatusTone
import io.github.maniramezan.kmpcomponents.ThemeSwitch
import io.github.maniramezan.kmpcomponents.isValid

private val exampleProviders = listOf("Example Cloud", "Example Local")

private fun identityLabel(source: ProviderIdentitySource): String = when (source) {
    ProviderIdentitySource.EDITABLE -> "Editable name field"
    ProviderIdentitySource.EXTERNAL -> "Provider chosen outside the form"
}

private fun keyLabel(requirement: ApiKeyRequirement): String = when (requirement) {
    ApiKeyRequirement.HIDDEN -> "Hidden"
    ApiKeyRequirement.OPTIONAL -> "Optional"
    ApiKeyRequirement.REQUIRED -> "Required"
}

/**
 * A [ProviderConfigurationForm] whose identity source and key requirement can be switched at
 * runtime, to show that a hidden field stays in the state and never blocks submission.
 */
@Composable
internal fun ProviderModesDemo() {
    var identity by remember { mutableStateOf(ProviderIdentitySource.EXTERNAL) }
    var apiKey by remember { mutableStateOf(ApiKeyRequirement.OPTIONAL) }
    var provider by remember { mutableStateOf(ProviderConfigurationState(providerName = exampleProviders.first())) }
    var showValidation by remember { mutableStateOf(false) }
    var validateOnLeave by remember { mutableStateOf(true) }
    var touched by remember { mutableStateOf(emptySet<ProviderConfigurationField>()) }
    val mode = ProviderConfigurationMode(identity = identity, apiKey = apiKey)

    SectionCard(
        title = "Provider form variants",
        description = "Choose who supplies the provider and whether the key is asked for. Nothing is sent anywhere.",
    ) {
        MenuPicker(
            items = ProviderIdentitySource.entries,
            selected = identity,
            onSelect = { identity = it },
            label = "Provider identity",
            itemLabel = ::identityLabel,
        )
        MenuPicker(
            items = ApiKeyRequirement.entries,
            selected = apiKey,
            onSelect = { apiKey = it },
            label = "API key field",
            itemLabel = ::keyLabel,
        )
        if (identity == ProviderIdentitySource.EXTERNAL) {
            MenuPicker(
                items = exampleProviders,
                selected = provider.providerName.ifEmpty { exampleProviders.first() },
                onSelect = { provider = provider.copy(providerName = it) },
                label = "Provider",
                itemLabel = { it },
            )
        }
        ProviderConfigurationForm(
            state = provider,
            onStateChange = { provider = it },
            mode = mode,
            showValidationErrors = showValidation,
            showErrorsFor = if (validateOnLeave) touched else emptySet(),
            onFieldFocusLost = { touched += it },
            onDone = { showValidation = true },
        )
        ThemeSwitch(
            checked = validateOnLeave,
            onCheckedChange = { validateOnLeave = it },
            label = "Validate each field after leaving it",
        )
        ThemeSwitch(
            checked = showValidation,
            onCheckedChange = { showValidation = it },
            label = "Show every error now (after a submit attempt)",
        )
        if (provider.isValid(mode)) {
            StatusMessage("Ready to test the connection.", tone = StatusTone.SUCCESS)
        } else {
            StatusMessage("Fill in the visible fields.", tone = StatusTone.INFO)
        }
    }
}
