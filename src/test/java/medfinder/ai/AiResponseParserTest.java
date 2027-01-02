package medfinder.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;

import medfinder.exception.AiServiceException;
import org.junit.jupiter.api.Test;

/** Local tests for validated AI response handling. */
class AiResponseParserTest {

    private final AiResponseParser parser = new AiResponseParser();

    @Test
    void parsesSearchWithSubCityAndTrimsValues() {
        AiOutcome outcome = parser.parse(
                "{\"intent\":\"SEARCH\",\"keywords\":[\" Amoxicillin \"],"
                        + "\"subCity\":\" Bole \","
                        + "\"message\":\" I will search in Bole. \"}");

        assertEquals(AiOutcome.Kind.SEARCH, outcome.kind());
        assertEquals(Arrays.asList("Amoxicillin"), outcome.keywords());
        assertEquals("Bole", outcome.subCity());
        assertEquals("I will search in Bole.", outcome.message());
    }

    @Test
    void parsesSearchWithoutSubCity() {
        AiOutcome outcome = parser.parse(
                "{\"intent\":\"SEARCH\",\"keywords\":[\"Paracetamol\"],"
                        + "\"message\":\"I will look for Paracetamol.\"}");

        assertEquals(AiOutcome.Kind.SEARCH, outcome.kind());
        assertEquals(Arrays.asList("Paracetamol"), outcome.keywords());
        assertNull(outcome.subCity());
    }

    @Test
    void parsesUnsupportedIntentAndItsMessage() {
        AiOutcome outcome = parser.parse(
                "{\"intent\":\"UNSUPPORTED\",\"keywords\":[],"
                        + "\"subCity\":null,"
                        + "\"message\":\"Hello! I can help find medicines.\"}");

        assertEquals(AiOutcome.Kind.UNSUPPORTED, outcome.kind());
        assertTrue(outcome.keywords().isEmpty());
        assertNull(outcome.subCity());
        assertEquals("Hello! I can help find medicines.", outcome.message());
    }

    @Test
    void removesJsonCodeFenceBeforeParsing() {
        AiOutcome outcome = parser.parse(
                "```json\n{\"intent\":\"SEARCH\","
                        + "\"keywords\":[\"Ibuprofen\"],\"subCity\":null,"
                        + "\"message\":\"I will search for Ibuprofen.\"}\n```");

        assertEquals(Arrays.asList("Ibuprofen"), outcome.keywords());
    }

    @Test
    void dropsKeywordsAfterTheFifth() {
        AiOutcome outcome = parser.parse(
                "{\"intent\":\"SEARCH\",\"keywords\":["
                        + "\"one\",\"two\",\"three\",\"four\",\"five\",\"six\"],"
                        + "\"message\":\"I will search for these medicines.\"}");

        assertEquals(Arrays.asList("one", "two", "three", "four", "five"),
                outcome.keywords());
    }

    @Test
    void rejectsInvalidJsonAndMissingSearchKeywords() {
        expectAiFailure("not json");
        expectAiFailure("{\"intent\":\"SEARCH\","
                + "\"message\":\"I will search.\"}");
    }

    @Test
    void rejectsInvalidKeywordAndSubCityLengths() {
        String longKeyword = repeat("x", 61);
        String longSubCity = repeat("y", 41);
        expectAiFailure("{\"intent\":\"SEARCH\",\"keywords\":[\""
                + longKeyword + "\"],\"message\":\"I will search.\"}");
        expectAiFailure("{\"intent\":\"SEARCH\",\"keywords\":[\"medicine\"],"
                + "\"subCity\":\"" + longSubCity + "\","
                + "\"message\":\"I will search.\"}");
    }

    @Test
    void rejectsMissingBlankAndOversizedMessages() {
        expectAiFailure("{\"intent\":\"SEARCH\",\"keywords\":[\"medicine\"]}");
        expectAiFailure("{\"intent\":\"SEARCH\",\"keywords\":[\"medicine\"],"
                + "\"message\":\"  \"}");
        expectAiFailure("{\"intent\":\"UNSUPPORTED\",\"keywords\":[],"
                + "\"message\":\"" + repeat("x", 241) + "\"}");
    }

    private void expectAiFailure(String response) {
        try {
            parser.parse(response);
            fail("Expected an invalid AI response to be rejected");
        } catch (AiServiceException expected) {
            assertTrue(expected.getMessage().contains("AI response"));
        }
    }

    private String repeat(String value, int count) {
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < count; index++) {
            result.append(value);
        }
        return result.toString();
    }
}
