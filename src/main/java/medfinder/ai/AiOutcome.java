package medfinder.ai;

import static medfinder.config.AppConfig.MAX_AI_KEYWORDS;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable result of interpreting a customer's request in AI mode. */
public final class AiOutcome {

    public static final int MAX_MESSAGE_LENGTH = 240;

    /** The action the AI-mode menu should take with this result. */
    public enum Kind {
        SEARCH,
        UNSUPPORTED,
        FALLBACK
    }

    private final Kind kind;
    private final List<String> keywords;
    private final String subCity;
    private final String notice;
    private final String message;

    private AiOutcome(Kind kind, List<String> keywords,
            String subCity, String notice, String message) {
        this.kind = kind;
        this.keywords = Collections.unmodifiableList(
                new ArrayList<>(keywords));
        this.subCity = subCity;
        this.notice = notice;
        this.message = message;
    }

    /**
     * Creates a search outcome containing medicine names and a short reply.
     *
     * @param keywords medicine names extracted from the request
     * @param subCity extracted sub-city, or null when none was supplied
     * @param message a short, user-facing acknowledgement
     * @return an immutable SEARCH outcome
     */
    public static AiOutcome search(
            List<String> keywords, String subCity, String message) {
        if (keywords == null || keywords.isEmpty()
                || keywords.size() > MAX_AI_KEYWORDS) {
            throw new IllegalArgumentException(
                    "A search outcome needs between one and five keywords.");
        }

        List<String> copiedKeywords = new ArrayList<>();
        for (String keyword : keywords) {
            if (keyword == null || keyword.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Search keywords must not be empty.");
            }
            copiedKeywords.add(keyword.trim());
        }

        return new AiOutcome(Kind.SEARCH, copiedKeywords, subCity, null,
                validatedMessage(message));
    }

    /** Creates an UNSUPPORTED outcome with a short, user-facing reply. */
    public static AiOutcome unsupported(String message) {
        return new AiOutcome(Kind.UNSUPPORTED,
                Collections.<String>emptyList(), null, null,
                validatedMessage(message));
    }

    /**
     * Creates a FALLBACK outcome that searches only the customer's typed text.
     * Its notice is authored by the application, not the language model.
     *
     * @param notice fixed Java-authored fallback message
     * @param typedText the customer's original request
     * @return an immutable FALLBACK outcome
     */
    public static AiOutcome fallback(String notice, String typedText) {
        if (notice == null || notice.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "A fallback outcome needs a notice.");
        }
        if (typedText == null || typedText.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "A fallback outcome needs the customer's text.");
        }

        List<String> keywords = new ArrayList<>();
        keywords.add(typedText.trim());
        return new AiOutcome(Kind.FALLBACK, keywords, null, notice.trim(), null);
    }

    /** @return the outcome kind */
    public Kind kind() {
        return kind;
    }

    /** @return a fresh, unmodifiable copy of the medicine keywords */
    public List<String> keywords() {
        return Collections.unmodifiableList(new ArrayList<>(keywords));
    }

    /** @return the extracted sub-city, or null when none was supplied */
    public String subCity() {
        return subCity;
    }

    /** @return a fixed notice for FALLBACK, or null for other outcomes */
    public String notice() {
        return notice;
    }

    /** @return the validated AI reply, or null for a local FALLBACK */
    public String message() {
        return message;
    }

    private static String validatedMessage(String message) {
        if (message == null || message.trim().isEmpty()
                || message.trim().length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    "An AI outcome needs a message of at most "
                            + MAX_MESSAGE_LENGTH + " characters.");
        }
        return message.trim();
    }
}
