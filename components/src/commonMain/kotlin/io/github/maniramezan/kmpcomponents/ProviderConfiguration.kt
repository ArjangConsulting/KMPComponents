package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/**
 * Connection settings for an authenticated service such as an AI provider.
 *
 * [toString] never prints the value of any field: it reports only whether each one is set or empty.
 * [baseUrl], [providerName], and [model] are free-form text and can carry credentials (for example a
 * key in a URL's query, fragment, or user info), so none of them is parsed or partially redacted;
 * all are omitted. Only the [toString] output is covered: text an app copies out of the fields (for
 * example into an error message or a request log) is not.
 */
@Immutable
public data class ProviderConfigurationState(
    public val providerName: String = "",
    public val baseUrl: String = "",
    public val model: String = "",
    public val apiKey: String = "",
) {
    override fun toString(): String =
        "ProviderConfigurationState(providerName=${presence(providerName)}, baseUrl=${presence(baseUrl)}, " +
            "model=${presence(model)}, apiKey=${presence(apiKey)})"
}

private fun presence(value: String): String = if (value.isEmpty()) "<empty>" else "<set>"

/** A field of [ProviderConfigurationState]; the key of [validate]'s result. */
public enum class ProviderConfigurationField { PROVIDER_NAME, BASE_URL, MODEL, API_KEY }

/**
 * Why a field failed [validate]: [REQUIRED] when it is blank, [INVALID_URL] when the base URL is not
 * an absolute `http` or `https` URL. [ProviderConfigurationLabels.messageFor] turns it into text.
 */
public enum class ProviderConfigurationError { REQUIRED, INVALID_URL }

private val HTTP_SCHEME = Regex("^https?://", RegexOption.IGNORE_CASE)
private val HOST_LABEL = Regex("^[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?$")
private val IPV6_GROUP = Regex("^[0-9A-Fa-f]{1,4}$")

private fun isIpv4Host(host: String): Boolean {
    val octets = host.split('.')
    return octets.size == 4 && octets.all { octet ->
        octet.isNotEmpty() && octet.all(Char::isDigit) && octet.toIntOrNull()?.let { it in 0..255 } == true
    }
}

private fun isIpv6Host(host: String): Boolean {
    val compressionAt = host.indexOf("::")
    if (compressionAt >= 0 && host.indexOf("::", compressionAt + 2) >= 0) return false
    val parts = if (compressionAt >= 0) {
        listOf(host.substring(0, compressionAt), host.substring(compressionAt + 2))
    } else {
        listOf(host)
    }
    if (parts.any { it.isNotEmpty() && (it.startsWith(':') || it.endsWith(':')) }) return false
    val groups = parts.flatMap { if (it.isEmpty()) emptyList() else it.split(':') }
    var groupCount = 0
    groups.forEachIndexed { index, group ->
        if ('.' in group) {
            if (index != groups.lastIndex || !isIpv4Host(group)) return false
            groupCount += 2
        } else {
            if (!IPV6_GROUP.matches(group)) return false
            groupCount++
        }
    }
    return if (compressionAt >= 0) groupCount < 8 else groupCount == 8
}

private fun isHttpUrl(value: String): Boolean {
    val url = value.trim()
    if (url.any { it.isWhitespace() || it.code < 0x20 }) return false
    val scheme = HTTP_SCHEME.find(url)?.value ?: return false
    val authority = url.substring(scheme.length).takeWhile { it != '/' && it != '?' && it != '#' }
    if (authority.isEmpty() || '@' in authority) return false

    val portSuffix = if (authority.startsWith('[')) {
        val closingBracket = authority.indexOf(']')
        if (closingBracket < 2) return false
        val host = authority.substring(1, closingBracket)
        if (!isIpv6Host(host)) return false
        authority.substring(closingBracket + 1)
    } else {
        val host = authority.substringBefore(':')
        val labels = host.split('.')
        if (labels.any { !HOST_LABEL.matches(it) }) return false
        // A numeric last label makes the host an IPv4 address (as browsers parse it), so 999.1.1.1
        // or 10.0.1 must not pass as host names.
        if (labels.last().all(Char::isDigit) && !isIpv4Host(host)) return false
        authority.substring(host.length)
    }
    if (portSuffix.isEmpty()) return true
    if (!portSuffix.startsWith(':')) return false
    val port = portSuffix.substring(1)
    return port.isNotEmpty() && port.all(Char::isDigit) && port.toIntOrNull()?.let { it in 1..65535 } == true
}

/** Who supplies the provider identity ([ProviderConfigurationState.providerName]) of a form. */
public enum class ProviderIdentitySource {
    /** The form shows an editable provider name field and validates it. This is the default. */
    EDITABLE,

    /**
     * The caller chose the provider outside the form, so the form has no provider name field.
     * [ProviderConfigurationState.providerName] is the identity: it is never edited, validated,
     * or cleared by the form, and changing it is how the caller switches provider.
     */
    EXTERNAL,
}

/** Whether, and how strictly, a form asks for [ProviderConfigurationState.apiKey]. */
public enum class ApiKeyRequirement {
    /**
     * No key field is shown. The key is never validated, edited, or cleared, so a stored value
     * stays in the state the caller owns.
     */
    HIDDEN,

    /** The key field is shown and labelled optional; a blank key is valid. */
    OPTIONAL,

    /** The key field is shown and a blank key is an error. This is the default. */
    REQUIRED,
}

/**
 * Which fields [ProviderConfigurationForm] shows and [validate] checks.
 *
 * A hidden field never produces an error, so it cannot block submission, and its value is carried
 * through every edit unchanged. The defaults give the full four-field form.
 */
@Immutable
public data class ProviderConfigurationMode(
    public val identity: ProviderIdentitySource = ProviderIdentitySource.EDITABLE,
    public val apiKey: ApiKeyRequirement = ApiKeyRequirement.REQUIRED,
)

/**
 * Validates every field and returns the first problem found per field; an empty map means valid.
 *
 * This is shorthand for the [ProviderConfigurationMode] overload with an editable identity and an
 * API key that is required or optional. Both overloads are supported; use the mode overload for an
 * external identity or a hidden key.
 *
 * All fields are required except [ProviderConfigurationState.apiKey] when [apiKeyRequired] is
 * false. [ProviderConfigurationState.baseUrl] must be an absolute `http` or `https` URL with a
 * valid host name, IPv4 address, or bracketed IPv6 address and, if present, a port from 1 to 65535.
 * Surrounding whitespace is ignored.
 */
public fun ProviderConfigurationState.validate(
    apiKeyRequired: Boolean = true,
): Map<ProviderConfigurationField, ProviderConfigurationError> = buildMap {
    if (providerName.isBlank()) put(ProviderConfigurationField.PROVIDER_NAME, ProviderConfigurationError.REQUIRED)
    when {
        baseUrl.isBlank() -> put(ProviderConfigurationField.BASE_URL, ProviderConfigurationError.REQUIRED)
        !isHttpUrl(baseUrl) -> put(ProviderConfigurationField.BASE_URL, ProviderConfigurationError.INVALID_URL)
    }
    if (model.isBlank()) put(ProviderConfigurationField.MODEL, ProviderConfigurationError.REQUIRED)
    if (apiKeyRequired && apiKey.isBlank()) {
        put(ProviderConfigurationField.API_KEY, ProviderConfigurationError.REQUIRED)
    }
}

/**
 * Whether [validate] finds no problem, with the same [apiKeyRequired] rule.
 *
 * Shorthand for the [ProviderConfigurationMode] overload with an editable identity; both overloads
 * are supported.
 */
public fun ProviderConfigurationState.isValid(apiKeyRequired: Boolean = true): Boolean =
    validate(apiKeyRequired).isEmpty()

/**
 * Validates the fields [mode] shows and returns the first problem found per field; an empty map
 * means valid.
 *
 * A field [mode] hides is skipped, whatever it holds, so it never blocks submission:
 * [ProviderIdentitySource.EXTERNAL] skips [ProviderConfigurationState.providerName] and
 * [ApiKeyRequirement.HIDDEN] skips [ProviderConfigurationState.apiKey]. The remaining rules are
 * those of [validate] with `apiKeyRequired` true, except that [ApiKeyRequirement.OPTIONAL] accepts
 * a blank key.
 */
public fun ProviderConfigurationState.validate(
    mode: ProviderConfigurationMode,
): Map<ProviderConfigurationField, ProviderConfigurationError> {
    val all = validate(apiKeyRequired = mode.apiKey == ApiKeyRequirement.REQUIRED)
    return all.filterKeys { field ->
        when (field) {
            ProviderConfigurationField.PROVIDER_NAME -> mode.identity == ProviderIdentitySource.EDITABLE
            ProviderConfigurationField.API_KEY -> mode.apiKey != ApiKeyRequirement.HIDDEN
            ProviderConfigurationField.BASE_URL, ProviderConfigurationField.MODEL -> true
        }
    }
}

/** Whether [validate] finds no problem for the fields [mode] shows. */
public fun ProviderConfigurationState.isValid(mode: ProviderConfigurationMode): Boolean = validate(mode).isEmpty()

/**
 * The part of [errors] a form displays: all of it when [showAll] is true, otherwise only the fields
 * in [showFor]. A field absent from [errors] never appears, so a hidden or valid field adds nothing.
 */
internal fun providerErrorsToShow(
    errors: Map<ProviderConfigurationField, ProviderConfigurationError>,
    showAll: Boolean,
    showFor: Set<ProviderConfigurationField>,
): Map<ProviderConfigurationField, ProviderConfigurationError> = when {
    showAll -> errors
    showFor.isEmpty() -> emptyMap()
    else -> errors.filterKeys { it in showFor }
}

/**
 * Localizable strings for [ProviderConfigurationForm].
 *
 * [baseUrlPlaceholder] is the hint shown in the empty base URL field. Null means no placeholder:
 * the field has no placeholder slot at all. An empty string is not the same as null: it still
 * creates an empty slot.
 */
@Immutable
public data class ProviderConfigurationLabels(
    public val providerName: String = "Provider name",
    public val baseUrl: String = "Base URL",
    public val model: String = "Model",
    public val apiKey: String = "API key",
    public val apiKeyOptional: String = "API key (optional)",
    public val requiredError: String = "Required",
    public val invalidUrlError: String = "Enter a URL starting with http:// or https://",
    public val showSecret: String = "Show",
    public val hideSecret: String = "Hide",
    public val baseUrlPlaceholder: String? = "https://",
) {
    public fun messageFor(error: ProviderConfigurationError): String = when (error) {
        ProviderConfigurationError.REQUIRED -> requiredError
        ProviderConfigurationError.INVALID_URL -> invalidUrlError
    }
}

/**
 * Stateless form for [ProviderConfigurationState] with provider name, base URL, model, and API key
 * fields.
 *
 * Validation messages are hidden until [showValidationErrors] is true, typically after the user
 * first tries to submit. The IME advances field by field and the last field's Done action invokes
 * [onDone]. [apiKeyRequired] false relabels the key as optional and accepts a blank key.
 *
 * This is shorthand for the [ProviderConfigurationMode] overload with an editable identity; both
 * overloads are supported. Use the mode overload for an external identity or a hidden key, and for
 * per-field error display ([showValidationErrors] here is all-or-nothing).
 */
@Composable
public fun ProviderConfigurationForm(
    state: ProviderConfigurationState,
    onStateChange: (ProviderConfigurationState) -> Unit,
    modifier: Modifier = Modifier,
    apiKeyRequired: Boolean = true,
    enabled: Boolean = true,
    showValidationErrors: Boolean = false,
    labels: ProviderConfigurationLabels = ProviderConfigurationLabels(),
    onDone: (() -> Unit)? = null,
) {
    ProviderConfigurationForm(
        state = state,
        onStateChange = onStateChange,
        mode = ProviderConfigurationMode(
            apiKey = if (apiKeyRequired) ApiKeyRequirement.REQUIRED else ApiKeyRequirement.OPTIONAL,
        ),
        modifier = modifier,
        enabled = enabled,
        showValidationErrors = showValidationErrors,
        labels = labels,
        onDone = onDone,
    )
}

/** Retained for binary compatibility; use the overload with per-field error display. */
@Deprecated("Retained for binary compatibility", level = DeprecationLevel.HIDDEN)
@Composable
public fun ProviderConfigurationForm(
    state: ProviderConfigurationState,
    onStateChange: (ProviderConfigurationState) -> Unit,
    mode: ProviderConfigurationMode,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showValidationErrors: Boolean = false,
    labels: ProviderConfigurationLabels = ProviderConfigurationLabels(),
    onDone: (() -> Unit)? = null,
) {
    ProviderConfigurationForm(
        state = state,
        onStateChange = onStateChange,
        mode = mode,
        modifier = modifier,
        enabled = enabled,
        showValidationErrors = showValidationErrors,
        labels = labels,
        showErrorsFor = emptySet(),
        onFieldFocusLost = null,
        onDone = onDone,
    )
}

/**
 * Stateless form for [ProviderConfigurationState] that shows the fields [mode] selects.
 *
 * With [ProviderIdentitySource.EXTERNAL] the provider name field is omitted; the caller sets
 * [ProviderConfigurationState.providerName] to the provider it chose and the form keeps it through
 * every edit. With [ApiKeyRequirement.HIDDEN] the key field is omitted; a stored key stays in the
 * state, is not validated, and is not cleared. Every change reaches [onStateChange] as a full copy
 * of [state], so hidden values are always carried along. Connection testing and persistence stay
 * with the caller.
 *
 * A field shows its validation message when [showValidationErrors] is true or the field is in
 * [showErrorsFor]; messages cover only the visible fields (see [validate]). Use
 * [showValidationErrors] to reveal everything after a submit attempt, and [showErrorsFor] to reveal
 * a field once the user has left it. The form keeps no "touched" state: the caller owns it and
 * [onFieldFocusLost] reports each field that loses focus, for example
 * `onFieldFocusLost = { touched += it }` with `showErrorsFor = touched`. Moving focus between a field
 * and its own controls (the key's show/hide toggle) is not a loss, and a hidden field never
 * reports. A field removed from the composition while focused is not reported.
 *
 * The IME advances through the visible fields and the last visible field's Done action invokes
 * [onDone]. The key's reveal state resets when an external [ProviderConfigurationState.providerName]
 * changes, so a switch never leaves another provider's key revealed; it is not reset by edits.
 */
@Composable
public fun ProviderConfigurationForm(
    state: ProviderConfigurationState,
    onStateChange: (ProviderConfigurationState) -> Unit,
    mode: ProviderConfigurationMode,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showValidationErrors: Boolean = false,
    labels: ProviderConfigurationLabels = ProviderConfigurationLabels(),
    showErrorsFor: Set<ProviderConfigurationField> = emptySet(),
    onFieldFocusLost: ((ProviderConfigurationField) -> Unit)? = null,
    onDone: (() -> Unit)? = null,
) {
    val errors = if (showValidationErrors || showErrorsFor.isNotEmpty()) {
        remember(state, mode, showValidationErrors, showErrorsFor) {
            providerErrorsToShow(state.validate(mode), showValidationErrors, showErrorsFor)
        }
    } else {
        emptyMap()
    }
    fun errorFor(field: ProviderConfigurationField): String? = errors[field]?.let(labels::messageFor)
    val showsIdentity = mode.identity == ProviderIdentitySource.EDITABLE
    val showsKey = mode.apiKey != ApiKeyRequirement.HIDDEN
    val next = KeyboardOptions(imeAction = ImeAction.Next)
    // Keep the platform's default Done behavior (hide the keyboard) when no callback is set.
    val doneActions = if (onDone != null) KeyboardActions(onDone = { onDone() }) else KeyboardActions.Default

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.kmpSpacing.small),
    ) {
        if (showsIdentity) {
            FormTextField(
                value = state.providerName,
                onValueChange = { onStateChange(state.copy(providerName = it)) },
                label = labels.providerName,
                modifier = Modifier.fillMaxWidth().reportsFocusLost(
                    ProviderConfigurationField.PROVIDER_NAME,
                    onFieldFocusLost,
                ),
                enabled = enabled,
                errorText = errorFor(ProviderConfigurationField.PROVIDER_NAME),
                keyboardOptions = next,
            )
        }
        FormTextField(
            value = state.baseUrl,
            onValueChange = { onStateChange(state.copy(baseUrl = it)) },
            label = labels.baseUrl,
            modifier = Modifier.fillMaxWidth().reportsFocusLost(ProviderConfigurationField.BASE_URL, onFieldFocusLost),
            enabled = enabled,
            placeholder = labels.baseUrlPlaceholder,
            errorText = errorFor(ProviderConfigurationField.BASE_URL),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
            ),
        )
        FormTextField(
            value = state.model,
            onValueChange = { onStateChange(state.copy(model = it)) },
            label = labels.model,
            modifier = Modifier.fillMaxWidth().reportsFocusLost(ProviderConfigurationField.MODEL, onFieldFocusLost),
            enabled = enabled,
            errorText = errorFor(ProviderConfigurationField.MODEL),
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                imeAction = if (showsKey) ImeAction.Next else ImeAction.Done,
            ),
            keyboardActions = if (showsKey) KeyboardActions.Default else doneActions,
        )
        if (showsKey) {
            val identityKey = if (showsIdentity) null else state.providerName
            key(identityKey) {
                SecretTextField(
                    value = state.apiKey,
                    onValueChange = { onStateChange(state.copy(apiKey = it)) },
                    label = if (mode.apiKey == ApiKeyRequirement.REQUIRED) labels.apiKey else labels.apiKeyOptional,
                    modifier = Modifier.fillMaxWidth().reportsFocusLost(
                        ProviderConfigurationField.API_KEY,
                        onFieldFocusLost,
                    ),
                    enabled = enabled,
                    errorText = errorFor(ProviderConfigurationField.API_KEY),
                    imeAction = ImeAction.Done,
                    keyboardActions = doneActions,
                    showLabel = labels.showSecret,
                    hideLabel = labels.hideSecret,
                )
            }
        }
    }
}

/**
 * Calls [onLost] with [field] when focus leaves this element or any descendant for somewhere outside
 * it. Focus that moves between descendants (a field and its trailing control) keeps `hasFocus` true
 * and so is not a loss.
 */
@Composable
private fun Modifier.reportsFocusLost(
    field: ProviderConfigurationField,
    onLost: ((ProviderConfigurationField) -> Unit)?,
): Modifier {
    val latest by rememberUpdatedState(onLost)
    val hadFocus = remember { booleanArrayOf(false) }
    return onFocusChanged { state ->
        val lost = hadFocus[0] && !state.hasFocus
        hadFocus[0] = state.hasFocus
        if (lost) latest?.invoke(field)
    }
}
