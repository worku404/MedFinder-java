package medfinder.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import medfinder.exception.AiServiceException;
import org.junit.jupiter.api.Test;

/** Local tests for the AI contracts and immutable outcome factories. */
class AiContractsTest {

    @Test
    void searchOutcomeDefensivelyCopiesItsKeywords() {
        List<String> original = new ArrayList<>(Arrays.asList("Amoxicillin"));
        AiOutcome outcome = AiOutcome.search(
                original, "Bole", "I will look for Amoxicillin in Bole.");
        original.add("Paracetamol");

        assertEquals(AiOutcome.Kind.SEARCH, outcome.kind());
        assertEquals(Arrays.asList("Amoxicillin"), outcome.keywords());
        assertEquals("Bole", outcome.subCity());
        assertEquals("I will look for Amoxicillin in Bole.", outcome.message());
        assertNull(outcome.notice());

        try {
            outcome.keywords().add("Ibuprofen");
            fail("Expected returned keywords to be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            assertTrue(true);
        }
    }

    @Test
    void unsupportedOutcomeHasNoKeywordsOrSubCity() {
        AiOutcome outcome = AiOutcome.unsupported(
                "Hello! I can help you search for medicines.");

        assertEquals(AiOutcome.Kind.UNSUPPORTED, outcome.kind());
        assertTrue(outcome.keywords().isEmpty());
        assertNull(outcome.subCity());
        assertEquals("Hello! I can help you search for medicines.",
                outcome.message());
        assertNull(outcome.notice());
    }

    @Test
    void fallbackSearchesOnlyTheCustomersTypedText() {
        AiOutcome outcome = AiOutcome.fallback(
                "AI is not available right now", "amoxcillin");

        assertEquals(AiOutcome.Kind.FALLBACK, outcome.kind());
        assertEquals(Arrays.asList("amoxcillin"), outcome.keywords());
        assertEquals("AI is not available right now", outcome.notice());
        assertNull(outcome.subCity());
        assertNull(outcome.message());
    }

    @Test
    void aiServiceExceptionKeepsItsCause() {
        IllegalStateException cause = new IllegalStateException("test cause");
        AiServiceException exception =
                new AiServiceException("AI call failed", cause);

        assertEquals("AI call failed", exception.getMessage());
        assertEquals(cause, exception.getCause());
    }
}
