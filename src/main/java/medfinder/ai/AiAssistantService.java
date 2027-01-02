package medfinder.ai;

import medfinder.config.AppConfig;
import medfinder.exception.AiServiceException;

/** Turns a customer's free-text request into a validated AI outcome. */
public final class AiAssistantService {

    private static final String FALLBACK_NOTICE =
            "AI is not available right now";

    private final AppConfig config;
    private final PromptBuilder promptBuilder;
    private final LlmClient llmClient;
    private final AiResponseParser responseParser;

    /** Creates the AI use case from its configured, injectable collaborators. */
    public AiAssistantService(AppConfig config, PromptBuilder promptBuilder,
            LlmClient llmClient, AiResponseParser responseParser) {
        if (config == null || promptBuilder == null || llmClient == null
                || responseParser == null) {
            throw new IllegalArgumentException(
                    "AI configuration and collaborators must not be null.");
        }
        this.config = config;
        this.promptBuilder = promptBuilder;
        this.llmClient = llmClient;
        this.responseParser = responseParser;
    }

    /** @return true when AI is enabled and a provider key is configured */
    public boolean isConfigured() {
        String apiKey = config.aiApiKey();
        return config.aiEnabled() && apiKey != null && !apiKey.trim().isEmpty();
    }

    /**
     * Interprets a request, returning a typed-request fallback on AI failures.
     *
     * @param text the customer's original request
     * @return SEARCH, UNSUPPORTED, or FALLBACK outcome
     */
    public AiOutcome interpret(String text) {
        try {
            if (!isConfigured()) {
                return AiOutcome.fallback(FALLBACK_NOTICE, text);
            }
            String systemPrompt = promptBuilder.build();
            String response = llmClient.complete(systemPrompt, text);
            return responseParser.parse(response);
        } catch (AiServiceException e) {
            return AiOutcome.fallback(FALLBACK_NOTICE, text);
        }
    }
}
