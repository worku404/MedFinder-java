package medfinder.exception;

/** Reports a failure while calling the AI provider or validating its response. */
public class AiServiceException extends MedFinderException {

    private static final long serialVersionUID = 1L;

    /** Creates an AI service failure with a user-facing message. */
    public AiServiceException(String message) {
        super(message);
    }

    /** Creates an AI service failure while preserving its original cause. */
    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    /** Wraps the original AI service failure. */
    public AiServiceException(Throwable cause) {
        super(cause);
    }
}
