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
}
