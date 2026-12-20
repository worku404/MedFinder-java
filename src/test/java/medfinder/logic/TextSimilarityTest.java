package medfinder.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Local helper tests for text normalization and medicine-name similarity. */
public class TextSimilarityTest {

    @Test
    public void normalizeLowercasesTrimsAndCollapsesWhitespace() {
        assertEquals("amoxicillin 500 mg", TextSimilarity.normalize("  Amoxicillin   500\tmg  "));
    }

    @Test
    public void normalizeTreatsNullAsEmptyText() {
        assertEquals("", TextSimilarity.normalize(null));
    }

    @Test
    public void exactTextsHaveZeroDistanceAndFullRelevance() {
        assertEquals(0, TextSimilarity.distance("Amoxicillin", " amoxicillin "));
        assertEquals(1.0, TextSimilarity.relevance("Amoxicillin", "amoxicillin"), 0.000001);
    }

    @Test
    public void amoxcillinHasOneEditFromAmoxicillin() {
        assertEquals(1, TextSimilarity.distance("amoxcillin", "amoxicillin"));
        assertEquals(10.0 / 11.0,
                TextSimilarity.relevance("amoxcillin", "amoxicillin"), 0.000001);
    }

    @Test
    public void medicineNamePrefixHasMinimumRelevanceOfPointEightFive() {
        assertEquals(0.85, TextSimilarity.relevance("amox", "amoxicillin"), 0.000001);
    }

    @Test
    public void containedTextHasMinimumRelevanceOfPointSevenFive() {
        assertEquals(0.75, TextSimilarity.relevance("cillin", "amoxicillin"), 0.000001);
    }

    @Test
    public void unrelatedTextUsesEditSimilarityWithoutPrefixOrContainsBonus() {
        assertEquals(0.0, TextSimilarity.relevance("xyz", "abc"), 0.000001);
    }

    @Test
    public void emptyInputsHaveZeroDistance() {
        assertEquals(0, TextSimilarity.distance("", null));
    }
}
