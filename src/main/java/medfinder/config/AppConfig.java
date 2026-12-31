package medfinder.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/** Loads typed application settings from a properties file and environment variables. */
public final class AppConfig {

    public static final double MATCH_THRESHOLD = 0.6;
    public static final double WEIGHT_RELEVANCE = 0.6;
    public static final double WEIGHT_FRESHNESS = 0.4;
    public static final long FRESH_HOURS = 12;
    public static final long AGING_HOURS = 48;
    public static final int MAX_RESULTS = 20;
    public static final int MAX_AI_KEYWORDS = 5;

    private static final String DEFAULT_FILE = "config/config.properties";

    private final Path dataDirectory;
    private final ZoneId timeZone;
    private final boolean debug;
    private final boolean aiEnabled;
    private final String aiEndpoint;
    private final String aiModel;
    private final int aiTimeoutSeconds;
    private final String aiApiKey;
    private final String activeRegion;
    private final String districtLabel;

    /** Loads settings from the standard file and the process environment. */
    public AppConfig() {
        this(Paths.get(DEFAULT_FILE), System.getenv());
    }

    /**
     * Loads settings from a selected file and environment map.
     * The map overload also allows configuration precedence to be checked locally.
     *
     * @param settingsFile properties file; it may be missing
     * @param environment environment variables to apply over file values
     */
    public AppConfig(Path settingsFile, Map<String, String> environment) {
        if (settingsFile == null || environment == null) {
            throw new IllegalArgumentException(
                    "Settings path and environment must not be null.");
        }

        Properties settings = defaultSettings();
        loadFile(settingsFile, settings);
        applyEnvironment(settings, environment);

        try {
            this.dataDirectory = Paths.get(requiredValue(settings, "data.directory"));
        } catch (InvalidPathException e) {
            throw new IllegalArgumentException(
                    "Invalid value for data.directory.", e);
        }

        try {
            this.timeZone = ZoneId.of(requiredValue(settings, "time.zone"));
        } catch (DateTimeException e) {
            throw new IllegalArgumentException(
                    "Invalid value for time.zone.", e);
        }

        this.debug = booleanValue(settings, "app.debug");
        this.aiEnabled = booleanValue(settings, "ai.enabled");
        this.aiEndpoint = value(settings, "ai.endpoint");
        this.aiModel = value(settings, "ai.model");
        this.aiTimeoutSeconds = positiveIntegerValue(settings, "ai.timeoutSeconds");
        this.aiApiKey = value(settings, "ai.apiKey");
        this.activeRegion = requiredValue(settings, "location.activeRegion");
        this.districtLabel = requiredValue(settings, "location.districtLabel");
    }

    /** @return the directory where working CSV data is stored */
    public Path dataDirectory() {
        return dataDirectory;
    }

    /** @return the configured display time zone */
    public ZoneId timeZone() {
        return timeZone;
    }

    /** @return true when unexpected errors should print stack traces */
    public boolean debug() {
        return debug;
    }

    /** @return true when AI mode is enabled in configuration */
    public boolean aiEnabled() {
        return aiEnabled;
    }

    /** @return the provider endpoint, or empty text until configured */
    public String aiEndpoint() {
        return aiEndpoint;
    }

    /** @return the provider model, or empty text until configured */
    public String aiModel() {
        return aiModel;
    }

    /** @return the configured HTTP timeout in seconds */
    public int aiTimeoutSeconds() {
        return aiTimeoutSeconds;
    }

    /** @return the AI key, or empty text when it is not configured */
    public String aiApiKey() {
        return aiApiKey;
    }

    /** @return the region served by this application */
    public String activeRegion() {
        return activeRegion;
    }

    /** @return the user-facing name for a district */
    public String districtLabel() {
        return districtLabel;
    }

    private Properties defaultSettings() {
        Properties settings = new Properties();
        settings.setProperty("data.directory", "data");
        settings.setProperty("time.zone", "Africa/Addis_Ababa");
        settings.setProperty("app.debug", "false");
        settings.setProperty("ai.enabled", "true");
        settings.setProperty("ai.endpoint",
                "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={apiKey}");
        settings.setProperty("ai.model", "gemini-flash-lite-latest");
        settings.setProperty("ai.timeoutSeconds", "15");
        settings.setProperty("ai.apiKey", "");
        settings.setProperty("location.activeRegion", "Addis Ababa");
        settings.setProperty("location.districtLabel", "Sub-city");
        return settings;
    }

    private void loadFile(Path settingsFile, Properties settings) {
        if (!Files.exists(settingsFile)) {
            return;
        }
        if (!Files.isRegularFile(settingsFile)) {
            throw new IllegalArgumentException(
                    "Settings path is not a file: " + settingsFile);
        }

        try (Reader reader = Files.newBufferedReader(
                settingsFile, StandardCharsets.UTF_8)) {
            settings.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not read settings file: " + settingsFile, e);
        }
    }

    private void applyEnvironment(
            Properties settings, Map<String, String> environment) {
        String[] propertyNames = {
                "data.directory",
                "time.zone",
                "app.debug",
                "ai.enabled",
                "ai.endpoint",
                "ai.model",
                "ai.timeoutSeconds",
                "location.activeRegion",
                "location.districtLabel"
        };

        for (String propertyName : propertyNames) {
            String environmentValue = environment.get(environmentName(propertyName));
            if (environmentValue != null) {
                settings.setProperty(propertyName, environmentValue);
            }
        }

        String environmentKey = environment.get("MEDFINDER_AI_KEY");
        if (environmentKey != null) {
            settings.setProperty("ai.apiKey", environmentKey);
        }
    }

    private String environmentName(String propertyName) {
        return "MEDFINDER_"
                + propertyName.toUpperCase(Locale.ROOT).replace('.', '_');
    }

    private String value(Properties settings, String key) {
        String setting = settings.getProperty(key);
        return setting == null ? "" : setting.trim();
    }

    private String requiredValue(Properties settings, String key) {
        String setting = value(settings, key);
        if (setting.isEmpty()) {
            throw new IllegalArgumentException(
                    "Configuration value " + key + " must not be empty.");
        }
        return setting;
    }

    private boolean booleanValue(Properties settings, String key) {
        String setting = requiredValue(settings, key);
        if (setting.equalsIgnoreCase("true")) {
            return true;
        }
        if (setting.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException(
                "Configuration value " + key + " must be true or false.");
    }

    private int positiveIntegerValue(Properties settings, String key) {
        String setting = requiredValue(settings, key);
        try {
            int number = Integer.parseInt(setting);
            if (number <= 0) {
                throw new IllegalArgumentException(
                        "Configuration value " + key + " must be greater than zero.");
            }
            return number;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Configuration value " + key + " must be a whole number.", e);
        }
    }
}
