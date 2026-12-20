package medfinder.logic;

import java.util.Locale;

/**
 * Provides normalized text comparison and medicine-name relevance scores.
 */
public final class TextSimilarity {

    private TextSimilarity() {
    }

    /**
     * Lowercases text, trims its ends, and replaces each run of whitespace
     * with one ordinary space.
     *
     * @param text the text to normalize; null is treated as empty text
     * @return the normalized text
     */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }

        String loweredText = text.toLowerCase(Locale.ROOT).trim();
        StringBuilder normalized = new StringBuilder();
        boolean previousWasWhitespace = false;

        for (int i = 0; i < loweredText.length(); i++) {
            char character = loweredText.charAt(i);
            if (Character.isWhitespace(character)) {
                if (!previousWasWhitespace && normalized.length() > 0) {
                    normalized.append(' ');
                }
                previousWasWhitespace = true;
            } else {
                normalized.append(character);
                previousWasWhitespace = false;
            }
        }

        return normalized.toString();
    }

    /**
     * Calculates the Levenshtein edit distance between normalized texts.
     *
     * @param a the first text; null is treated as empty text
     * @param b the second text; null is treated as empty text
     * @return the minimum number of single-character edits between the texts
     */
    public static int distance(String a, String b) {
        String first = normalize(a);
        String second = normalize(b);
        int[][] distances = new int[first.length() + 1][second.length() + 1];

        for (int i = 0; i <= first.length(); i++) {
            distances[i][0] = i;
        }
        for (int j = 0; j <= second.length(); j++) {
            distances[0][j] = j;
        }

        for (int i = 1; i <= first.length(); i++) {
            for (int j = 1; j <= second.length(); j++) {
                int substitutionCost = first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1;
                int deletion = distances[i - 1][j] + 1;
                int insertion = distances[i][j - 1] + 1;
                int substitution = distances[i - 1][j - 1] + substitutionCost;
                distances[i][j] = Math.min(Math.min(deletion, insertion), substitution);
            }
        }

        return distances[first.length()][second.length()];
    }

    /**
     * Scores how closely a typed medicine name matches a catalogue name.
     * Exact normalized matches score 1.0; prefixes of at least three
     * characters receive a minimum of 0.85, and contained text receives a
     * minimum of 0.75.
     *
     * @param typed the name typed by the customer; null is treated as empty text
     * @param name the catalogue name; null is treated as empty text
     * @return a relevance score from 0.0 to 1.0
     */
    public static double relevance(String typed, String name) {
        String normalizedTyped = normalize(typed);
        String normalizedName = normalize(name);
        if (normalizedTyped.equals(normalizedName)) {
            return 1.0;
        }

        double score = similarity(normalizedTyped, normalizedName);
        if (normalizedTyped.length() >= 3 && normalizedName.startsWith(normalizedTyped)) {
            return Math.max(score, 0.85);
        }
        if (normalizedName.contains(normalizedTyped)) {
            return Math.max(score, 0.75);
        }
        return score;
    }

    private static double similarity(String first, String second) {
        int longerLength = Math.max(first.length(), second.length());
        if (longerLength == 0) {
            return 1.0;
        }
        return 1.0 - (double) distance(first, second) / longerLength;
    }
}
