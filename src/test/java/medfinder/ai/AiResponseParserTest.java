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
                        + "\"subCity\":\" Bole \"}");

        assertEquals(AiOutcome.Kind.SEARCH, outcome.kind());
        assertEquals(Arrays.asList("Amoxicillin"), outcome.keywords());
        assertEquals("Bole", outcome.subCity());
    }

    @Test
    void parsesSearchWithoutSubCity() {
        AiOutcome outcome = parser.parse(
                "{\"intent\":\"SEARCH\",\"keywords\":[\"Paracetamol\"]}");

        assertEquals(AiOutcome.Kind.SEARCH, outcome.kind());
        assertEquals(Arrays.asList("Paracetamol"), outcome.keywords());
        assertNull(outcome.subCity());
    }

    @Test
    void parsesUnsupportedIntentWithoutShowingProviderText() {
        AiOutcome outcome = parser.parse(
                "{\"intent\":\"UNSUPPORTED\",\"keywords\":[],"
                        + "\"subCity\":null}");

        assertEquals(AiOutcome.Kind.UNSUPPORTED, outcome.kind());
        assertTrue(outcome.keywords().isEmpty());
        assertNull(outcome.subCity());
    }

    @Test
    void removesJsonCodeFenceBeforeParsing() {
        AiOutcome outcome = parser.parse(
                "```json\n{\"intent\":\"SEARCH\","
                        + "\"keywords\":[\"Ibuprofen\"],\"subCity\":null}\n```");

        assertEquals(Arrays.asList("Ibuprofen"), outcome.keywords());
    }

    @Test
    void dropsKeywordsAfterTheFifth() {
        AiOutcome outcome = parser.parse(
                "{\"intent\":\"SEARCH\",\"keywords\":["
                        + "\"one\",\"two\",\"three\",\"four\",\"five\",\"six\"]}");

        assertEquals(Arrays.asList("one", "two", "three", "four", "five"),
                outcome.keywords());
    }

    @Test
    void rejectsInvalidJsonAndMissingSearchKeywords() {
        expectAiFailure("not json");
        expectAiFailure("{\"intent\":\"SEARCH\"}");
    }

    @Test
    void rejectsInvalidKeywordAndSubCityLengths() {
        String longKeyword = repeat("x", 61);
        String longSubCity = repeat("y", 41);
        expectAiFailure("{\"intent\":\"SEARCH\",\"keywords\":[\""
                + longKeyword + "\"]}");
        expectAiFailure("{\"intent\":\"SEARCH\",\"keywords\":[\"medicine\"],"
                + "\"subCity\":\"" + longSubCity + "\"}");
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
