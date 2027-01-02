package medfinder.ai;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import medfinder.exception.AiServiceException;

/** Loads the fixed AI instructions from the application classpath. */
public final class PromptBuilder {

    private static final String RESOURCE_PATH = "ai/system-prompt.txt";

    private final String systemPrompt;

    /** Loads and stores the system prompt for later AI requests. */
    public PromptBuilder() {
        this.systemPrompt = loadSystemPrompt();
    }

    /** @return the fixed system instructions sent to the language model */
    public String build() {
        return systemPrompt;
    }

    private String loadSystemPrompt() {
        InputStream resource = PromptBuilder.class.getClassLoader()
                .getResourceAsStream(RESOURCE_PATH);
        if (resource == null) {
            throw new AiServiceException(
                    "The AI system prompt resource is missing.");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            StringBuilder prompt = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (prompt.length() > 0) {
                    prompt.append('\n');
                }
                prompt.append(line);
            }
            String loadedPrompt = prompt.toString().trim();
            if (loadedPrompt.isEmpty()) {
                throw new AiServiceException(
                        "The AI system prompt resource is empty.");
            }
            return loadedPrompt;
        } catch (IOException e) {
            throw new AiServiceException(
                    "The AI system prompt resource could not be read.", e);
        }
    }
}
