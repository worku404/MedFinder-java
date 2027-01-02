package medfinder.ai;

/** Sends a system prompt and user text to a language model and returns its raw response. */
public interface LlmClient {

    /**
     * Completes one request to the language model.
     *
     * @param systemPrompt fixed instructions for the model
     * @param userText the customer's request text
     * @return the raw model response
     * @throws medfinder.exception.AiServiceException if the request cannot be completed
     */
    String complete(String systemPrompt, String userText);
}
