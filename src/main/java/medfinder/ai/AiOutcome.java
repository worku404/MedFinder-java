package medfinder.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable result of interpreting a customer's request in AI mode. */
public final class AiOutcome {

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

    private AiOutcome(Kind kind, List<String> keywords,
            String subCity, String notice) {
        this.kind = kind;
        this.keywords = Collections.unmodifiableList(
                new ArrayList<>(keywords));
        this.subCity = subCity;
        this.notice = notice;
    }

    /**
     * Creates a search outcome containing one to five medicine names.
     *
     * @param keywords medicine names extracted from the request
     * @param subCity extracted sub-city, or null when none was supplied
     * @return an immutable SEARCH outcome
     */
    public static AiOutcome search(List<String> keywords, String subCity) {
        if (keywords == null || keywords.isEmpty() || keywords.size() > 5) {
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

        return new AiOutcome(Kind.SEARCH, copiedKeywords, subCity, null);
    }

    /** Creates an UNSUPPORTED outcome with no keywords. */
    public static AiOutcome unsupported() {
        return new AiOutcome(Kind.UNSUPPORTED,
                Collections.<String>emptyList(), null, null);
    }

    /**
     * Creates a FALLBACK outcome that searches only the customer's typed text.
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
        return new AiOutcome(Kind.FALLBACK, keywords, null, notice.trim());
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
}
