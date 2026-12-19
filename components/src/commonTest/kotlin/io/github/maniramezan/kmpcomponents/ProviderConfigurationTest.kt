package io.github.maniramezan.kmpcomponents

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProviderConfigurationTest {
    private val complete = ProviderConfigurationState(
        providerName = "Example",
        baseUrl = "https://api.example.com/v1",
        model = "example-large",
        apiKey = "sk-secret-value",
    )

    @Test
    fun `toString never exposes the api key`() {
        val rendered = complete.toString()
        assertFalse("sk-secret-value" in rendered, rendered)
        assertEquals(
            "ProviderConfigurationState(providerName=<set>, baseUrl=<set>, model=<set>, apiKey=<set>)",
            rendered,
        )
    }

    @Test
    fun `toString shows an empty state as empty`() {
        assertEquals(
            "ProviderConfigurationState(providerName=<empty>, baseUrl=<empty>, model=<empty>, apiKey=<empty>)",
            ProviderConfigurationState().toString(),
        )
    }

    @Test
    fun `toString omits a sentinel placed in any free-form value`() {
        val sentinel = "SENTINEL-4f9c"
        val state = ProviderConfigurationState(
            providerName = "Name $sentinel",
            baseUrl = "https://user:$sentinel@api.example.test/v1?key=$sentinel#$sentinel",
            model = "model-$sentinel",
            apiKey = sentinel,
        )
        assertFalse(sentinel in state.toString(), state.toString())
    }

    @Test
    fun `toString omits a sentinel in query fragment and userinfo of invalid input`() {
        val sentinel = "SENTINEL-77ab"
        val inputs = listOf(
            "api.example.test/v1?key=$sentinel",
            "ftp://api.example.test/#$sentinel",
            "https://$sentinel@api.example.test",
            "https://user:$sentinel@api.example.test:99999/v1",
            "https://exa mple.test/?token=$sentinel",
            "not a url $sentinel",
        )
        for (input in inputs) {
            val state = complete.copy(baseUrl = input)
            assertFalse(sentinel in state.toString(), "leaked for $input: $state")
            assertFalse(sentinel in state.copy(providerName = input, model = input).toString())
        }
    }

    @Test
    fun `base url validation is unchanged for urls carrying credentials`() {
        val sentinel = "SENTINEL-1d2e"
        assertEquals(
            ProviderConfigurationError.INVALID_URL,
            complete.copy(
                baseUrl = "https://user:$sentinel@api.example.test/v1",
            ).validate()[ProviderConfigurationField.BASE_URL],
        )
        assertTrue(complete.copy(baseUrl = "https://api.example.test/v1?key=$sentinel").isValid())
        assertTrue(complete.copy(baseUrl = "https://api.example.test/v1#$sentinel").isValid())
        assertEquals(
            ProviderConfigurationError.INVALID_URL,
            complete.copy(
                baseUrl = "api.example.test/v1?key=$sentinel",
            ).validate()[ProviderConfigurationField.BASE_URL],
        )
    }

    @Test
    fun `complete state is valid`() {
        assertTrue(complete.isValid())
        assertTrue(complete.validate().isEmpty())
    }

    @Test
    fun `blank fields are required`() {
        val errors = ProviderConfigurationState(providerName = "  ").validate()
        assertEquals(
            ProviderConfigurationField.entries.associateWith { ProviderConfigurationError.REQUIRED },
            errors,
        )
    }

    @Test
    fun `api key is optional when not required`() {
        val state = complete.copy(apiKey = "")
        assertTrue(state.isValid(apiKeyRequired = false))
        assertEquals(
            mapOf(ProviderConfigurationField.API_KEY to ProviderConfigurationError.REQUIRED),
            state.validate(apiKeyRequired = true),
        )
    }

    @Test
    fun `base url must be absolute http or https`() {
        listOf(
            "api.example.com",
            "ftp://example.com",
            "https://",
            "https://exa mple.com",
            "https://:oops",
            "https://example.com:99999",
            "https://example.com:",
            "https://example.com:+80",
            "https://example..com",
            "https://user@example.com",
            "http://[:::]",
            "http://[::ffff:999.1.1.1]",
            "http://999.1.1.1",
            "http://10.0.1",
            "http://256.256.256.256:8080",
            "http://example.123",
        ).forEach { url ->
            assertEquals(
                ProviderConfigurationError.INVALID_URL,
                complete.copy(baseUrl = url).validate()[ProviderConfigurationField.BASE_URL],
                url,
            )
        }
        listOf(
            "http://localhost:11434",
            "HTTPS://Example.com",
            " https://example.com/v1?x=1 ",
            "http://[::1]:11434",
            "http://10.0.0.1:8080",
            "http://192.168.1.20",
            "https://123.example.com",
        ).forEach { url ->
            assertTrue(complete.copy(baseUrl = url).isValid(), url)
        }
    }

    @Test
    fun `labels map every error to a message`() {
        val labels = ProviderConfigurationLabels(requiredError = "req", invalidUrlError = "url")
        assertEquals("req", labels.messageFor(ProviderConfigurationError.REQUIRED))
        assertEquals("url", labels.messageFor(ProviderConfigurationError.INVALID_URL))
    }

    private val identityModes = ProviderIdentitySource.entries
    private val keyModes = ApiKeyRequirement.entries

    private fun modeOf(identity: ProviderIdentitySource, apiKey: ApiKeyRequirement) =
        ProviderConfigurationMode(identity = identity, apiKey = apiKey)

    @Test
    fun `default mode matches the legacy validation`() {
        val blank = ProviderConfigurationState()
        assertEquals(blank.validate(), blank.validate(ProviderConfigurationMode()))
        assertEquals(
            blank.validate(apiKeyRequired = false),
            blank.validate(ProviderConfigurationMode(apiKey = ApiKeyRequirement.OPTIONAL)),
        )
        assertEquals(ProviderIdentitySource.EDITABLE, ProviderConfigurationMode().identity)
        assertEquals(ApiKeyRequirement.REQUIRED, ProviderConfigurationMode().apiKey)
    }

    @Test
    fun `every mode validates exactly its visible fields on a blank state`() {
        val blank = ProviderConfigurationState()
        for (identity in identityModes) {
            for (key in keyModes) {
                val expected = buildMap {
                    if (identity == ProviderIdentitySource.EDITABLE) {
                        put(ProviderConfigurationField.PROVIDER_NAME, ProviderConfigurationError.REQUIRED)
                    }
                    put(ProviderConfigurationField.BASE_URL, ProviderConfigurationError.REQUIRED)
                    put(ProviderConfigurationField.MODEL, ProviderConfigurationError.REQUIRED)
                    if (key == ApiKeyRequirement.REQUIRED) {
                        put(ProviderConfigurationField.API_KEY, ProviderConfigurationError.REQUIRED)
                    }
                }
                val mode = modeOf(identity, key)
                assertEquals(expected, blank.validate(mode), "$identity $key")
                assertEquals(expected.isEmpty(), blank.isValid(mode), "$identity $key")
            }
        }
    }

    @Test
    fun `hidden fields never block a complete form whatever they hold`() {
        val base = complete.copy(providerName = "", apiKey = "")
        assertTrue(base.isValid(modeOf(ProviderIdentitySource.EXTERNAL, ApiKeyRequirement.HIDDEN)))
        assertTrue(base.isValid(modeOf(ProviderIdentitySource.EXTERNAL, ApiKeyRequirement.OPTIONAL)))
        assertFalse(base.isValid(modeOf(ProviderIdentitySource.EXTERNAL, ApiKeyRequirement.REQUIRED)))
        assertFalse(base.isValid(modeOf(ProviderIdentitySource.EDITABLE, ApiKeyRequirement.HIDDEN)))
    }

    @Test
    fun `an invalid url still blocks in every mode`() {
        val state = complete.copy(baseUrl = "example.com")
        for (identity in identityModes) {
            for (key in keyModes) {
                assertEquals(
                    mapOf(ProviderConfigurationField.BASE_URL to ProviderConfigurationError.INVALID_URL),
                    state.validate(modeOf(identity, key)),
                    "$identity $key",
                )
            }
        }
    }

    @Test
    fun `validation never alters or prints a hidden value`() {
        val sentinel = "SENTINEL-c1d2"
        val state = complete.copy(providerName = sentinel, apiKey = sentinel)
        val mode = modeOf(ProviderIdentitySource.EXTERNAL, ApiKeyRequirement.HIDDEN)
        val errors = state.validate(mode)
        assertTrue(errors.isEmpty())
        assertFalse(sentinel in errors.toString())
        assertFalse(sentinel in state.toString())
        assertFalse(sentinel in mode.toString())
    }

    private val twoErrors = mapOf(
        ProviderConfigurationField.PROVIDER_NAME to ProviderConfigurationError.REQUIRED,
        ProviderConfigurationField.BASE_URL to ProviderConfigurationError.INVALID_URL,
    )

    @Test
    fun `showing all errors returns every error`() {
        assertEquals(
            twoErrors,
            providerErrorsToShow(twoErrors, showAll = true, showFor = setOf(ProviderConfigurationField.MODEL)),
        )
    }

    @Test
    fun `nothing shows without the flag or a listed field`() {
        assertEquals(emptyMap(), providerErrorsToShow(twoErrors, showAll = false, showFor = emptySet()))
    }

    @Test
    fun `only listed fields that have an error show`() {
        val shown = providerErrorsToShow(
            twoErrors,
            showAll = false,
            showFor = setOf(ProviderConfigurationField.BASE_URL, ProviderConfigurationField.MODEL),
        )
        assertEquals(mapOf(ProviderConfigurationField.BASE_URL to ProviderConfigurationError.INVALID_URL), shown)
    }

    @Test
    fun `a listed field with no error adds nothing`() {
        assertEquals(
            emptyMap(),
            providerErrorsToShow(emptyMap(), showAll = false, showFor = ProviderConfigurationField.entries.toSet()),
        )
    }

    @Test
    fun `a hidden field is never shown even when listed`() {
        val mode = ProviderConfigurationMode(
            identity = ProviderIdentitySource.EXTERNAL,
            apiKey = ApiKeyRequirement.HIDDEN,
        )
        val errors = ProviderConfigurationState().validate(mode)
        val shown = providerErrorsToShow(errors, showAll = false, showFor = ProviderConfigurationField.entries.toSet())
        assertEquals(
            setOf(ProviderConfigurationField.BASE_URL, ProviderConfigurationField.MODEL),
            shown.keys,
        )
    }

    @Test
    fun `the default base url placeholder is https and null is allowed`() {
        assertEquals("https://", ProviderConfigurationLabels().baseUrlPlaceholder)
        assertEquals(null, ProviderConfigurationLabels(baseUrlPlaceholder = null).baseUrlPlaceholder)
    }
}
