package medfinder.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Local tests for configuration defaults, precedence and validation. */
class AppConfigTest {

    @Test
    void missingSettingsFileUsesDocumentedDefaults() throws IOException {
        Path directory = Files.createTempDirectory("medfinder-config-defaults");
        AppConfig config = new AppConfig(
                directory.resolve("missing.properties"),
                Collections.<String, String>emptyMap());

        assertEquals("data", config.dataDirectory().toString());
        assertEquals("Africa/Addis_Ababa", config.timeZone().getId());
        assertFalse(config.debug());
        assertTrue(config.aiEnabled());
        assertEquals(
                "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={apiKey}",
                config.aiEndpoint());
        assertEquals("gemini-flash-lite-latest", config.aiModel());
        assertEquals(15, config.aiTimeoutSeconds());
        assertEquals("Addis Ababa", config.activeRegion());
        assertEquals("Sub-city", config.districtLabel());
        assertEquals(0.6, AppConfig.MATCH_THRESHOLD, 0.000001);
        assertEquals(20, AppConfig.MAX_RESULTS);
    }

    @Test
    void environmentOverridesPropertiesAndAiKeyUsesSpecialName() throws IOException {
        Path directory = Files.createTempDirectory("medfinder-config-override");
        Path settingsFile = directory.resolve("config.properties");
        Files.write(settingsFile, Arrays.asList(
                "data.directory=from-file",
                "app.debug=false",
                "ai.timeoutSeconds=15",
                "ai.apiKey=file-key"), StandardCharsets.UTF_8);

        Map<String, String> environment = new HashMap<>();
        environment.put("MEDFINDER_DATA_DIRECTORY", "from-environment");
        environment.put("MEDFINDER_APP_DEBUG", "true");
        environment.put("MEDFINDER_AI_TIMEOUTSECONDS", "30");
        environment.put("MEDFINDER_AI_KEY", "test-only-key");

        AppConfig config = new AppConfig(settingsFile, environment);

        assertEquals("from-environment", config.dataDirectory().toString());
        assertTrue(config.debug());
        assertEquals(30, config.aiTimeoutSeconds());
        assertEquals("test-only-key", config.aiApiKey());
    }

    @Test
    void invalidBooleanNamesTheConfigurationKey() throws IOException {
        Path directory = Files.createTempDirectory("medfinder-config-boolean");
        Path settingsFile = directory.resolve("config.properties");
        Files.write(settingsFile, Arrays.asList("app.debug=perhaps"),
                StandardCharsets.UTF_8);

        try {
            new AppConfig(settingsFile, Collections.<String, String>emptyMap());
            fail("Expected invalid boolean to be rejected");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("app.debug"));
        }
    }

    @Test
    void invalidTimeoutNamesTheConfigurationKey() throws IOException {
        Path directory = Files.createTempDirectory("medfinder-config-timeout");
        Path settingsFile = directory.resolve("config.properties");
        Files.write(settingsFile, Arrays.asList("ai.timeoutSeconds=fast"),
                StandardCharsets.UTF_8);

        try {
            new AppConfig(settingsFile, Collections.<String, String>emptyMap());
            fail("Expected invalid timeout to be rejected");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("ai.timeoutSeconds"));
        }
    }
}
