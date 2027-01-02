package medfinder.support;

import medfinder.ai.LlmClient;
import medfinder.exception.AiServiceException;

/** Test double that returns a canned response or raises a canned failure. */
public final class FakeLlmClient implements LlmClient {

    private final String response;
    private final AiServiceException failure;
    private int callCount;
    private String lastSystemPrompt;
    private String lastUserText;

    /** Creates a fake provider that returns the supplied response. */
    public FakeLlmClient(String response) {
        this.response = response;
        this.failure = null;
    }

    /** Creates a fake provider that fails with the supplied AI exception. */
    public FakeLlmClient(AiServiceException failure) {
        if (failure == null) {
            throw new IllegalArgumentException("Failure must not be null.");
        }
        this.response = null;
        this.failure = failure;
    }

    /** @return the number of calls received by this fake */
    public int callCount() {
        return callCount;
    }

    /** @return the fixed prompt supplied by the service, or null before a call */
    public String lastSystemPrompt() {
        return lastSystemPrompt;
    }

    /** @return the typed request supplied by the service, or null before a call */
    public String lastUserText() {
        return lastUserText;
    }

    /** Returns the configured response or throws the configured failure. */
    @Override
    public String complete(String systemPrompt, String userText) {
        callCount++;
        lastSystemPrompt = systemPrompt;
        lastUserText = userText;
        if (failure != null) {
            throw failure;
        }
        return response;
    }
}
