package medfinder.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import medfinder.config.AppConfig;
import medfinder.exception.AiServiceException;
import medfinder.support.FakeLlmClient;
import org.junit.jupiter.api.Test;

/** Local tests for AI configuration, interpretation and failure fallback. */
class AiAssistantServiceTest {

    @Test
    void configuredServiceParsesSearchAndPassesOnlyTypedTextToClient()
            throws IOException {
        FakeLlmClient client = new FakeLlmClient(
                "{\"intent\":\"SEARCH\",\"keywords\":[\"Amoxicillin\"],"
                        + "\"subCity\":\"Bole\","
                        + "\"message\":\"I will search near Bole.\"}");
        AiAssistantService service = service(true, "test-key", client);

        assertTrue(service.isConfigured());
        AiOutcome outcome = service.interpret("Find amoxicillin in Bole");

        assertEquals(AiOutcome.Kind.SEARCH, outcome.kind());
        assertEquals("Amoxicillin", outcome.keywords().get(0));
        assertEquals("Bole", outcome.subCity());
        assertEquals("I will search near Bole.", outcome.message());
        assertEquals(1, client.callCount());
        assertEquals("Find amoxicillin in Bole", client.lastUserText());
        assertTrue(client.lastSystemPrompt().contains("medicine-search assistant"));
    }

    @Test
    void serviceReturnsUnsupportedForUnsupportedIntent() throws IOException {
        FakeLlmClient client = new FakeLlmClient(
                "{\"intent\":\"UNSUPPORTED\",\"keywords\":[],"
                        + "\"subCity\":null,"
                        + "\"message\":\"I cannot provide medical advice.\"}");
        AiAssistantService service = service(true, "test-key", client);

        AiOutcome outcome = service.interpret("What is this medicine used for?");

        assertEquals(AiOutcome.Kind.UNSUPPORTED, outcome.kind());
        assertTrue(outcome.keywords().isEmpty());
        assertEquals("I cannot provide medical advice.", outcome.message());
    }

    @Test
    void disabledOrUnkeyedServiceIsNotConfiguredAndFallsBackWithoutCallingClient()
            throws IOException {
        FakeLlmClient disabledClient = new FakeLlmClient("unused");
        AiAssistantService disabled = service(false, "test-key", disabledClient);
        AiOutcome disabledOutcome = disabled.interpret("paracetamol");

        assertFalse(disabled.isConfigured());
        assertFallback(disabledOutcome, "paracetamol");
        assertEquals(0, disabledClient.callCount());

        FakeLlmClient unkeyedClient = new FakeLlmClient("unused");
        AiAssistantService unkeyed = service(true, "", unkeyedClient);
        AiOutcome unkeyedOutcome = unkeyed.interpret("ibuprofen");

        assertFalse(unkeyed.isConfigured());
        assertFallback(unkeyedOutcome, "ibuprofen");
        assertEquals(0, unkeyedClient.callCount());
    }

    @Test
    void providerFailureReturnsFallbackWithOnlyTypedRequest() throws IOException {
        FakeLlmClient client = new FakeLlmClient(
                new AiServiceException("simulated provider failure"));
        AiAssistantService service = service(true, "test-key", client);

        AiOutcome outcome = service.interpret("amoxcillin");

        assertFallback(outcome, "amoxcillin");
        assertEquals(1, client.callCount());
    }

    @Test
    void invalidProviderJsonReturnsFallback() throws IOException {
        FakeLlmClient client = new FakeLlmClient("not json");
        AiAssistantService service = service(true, "test-key", client);

        AiOutcome outcome = service.interpret("paracetamol");

        assertFallback(outcome, "paracetamol");
    }

    private AiAssistantService service(
            boolean enabled, String apiKey, FakeLlmClient client)
            throws IOException {
        Path directory = Files.createTempDirectory("medfinder-ai-service");
        Map<String, String> environment = new HashMap<>();
        environment.put("MEDFINDER_AI_ENABLED", String.valueOf(enabled));
        if (apiKey != null) {
            environment.put("MEDFINDER_AI_KEY", apiKey);
        }
        AppConfig config = new AppConfig(
                directory.resolve("missing.properties"), environment);
        return new AiAssistantService(config, new PromptBuilder(), client,
                new AiResponseParser());
    }

    private void assertFallback(AiOutcome outcome, String typedText) {
        assertEquals(AiOutcome.Kind.FALLBACK, outcome.kind());
        assertEquals(1, outcome.keywords().size());
        assertEquals(typedText, outcome.keywords().get(0));
        assertEquals("AI is not available right now", outcome.notice());
    }
}
