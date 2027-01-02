package medfinder.model;

import medfinder.exception.ValidationException;

/** Immutable row of medicine availability and ranking information. */
public final class SearchResult {

    private final Medicine medicine;
    private final Pharmacy pharmacy;
    private final double price;
    private final int quantity;
    private final MatchLevel matchLevel;
    private final Freshness freshness;
    private final double score;

    /**
     * Creates one validated search result.
     *
     * @param medicine medicine that matched the request
     * @param pharmacy verified pharmacy holding the stock
     * @param price stock price in Birr
     * @param quantity available quantity
     * @param matchLevel location match, or null when no district was selected
     * @param freshness freshness of the stock confirmation
     * @param score relevance and freshness score
     */
    public SearchResult(Medicine medicine, Pharmacy pharmacy, double price,
            int quantity, MatchLevel matchLevel, Freshness freshness,
            double score) {
        if (medicine == null || pharmacy == null || freshness == null) {
            throw new ValidationException(
                    "Medicine, pharmacy and freshness are required for a search result.");
        }
        if (!(price > 0.0)) {
            throw new ValidationException("Search result price must be more than zero.");
        }
        if (quantity < 0) {
            throw new ValidationException("Search result quantity must be zero or more.");
        }
        if (Double.isNaN(score) || score < 0.0 || score > 1.0) {
            throw new ValidationException("Search result score must be between zero and one.");
        }

        this.medicine = medicine;
        this.pharmacy = pharmacy;
        this.price = price;
        this.quantity = quantity;
        this.matchLevel = matchLevel;
        this.freshness = freshness;
        this.score = score;
    }

    /** @return the matching medicine */
    public Medicine getMedicine() {
        return medicine;
    }

    /** @return the verified pharmacy holding this stock */
    public Pharmacy getPharmacy() {
        return pharmacy;
    }

    /** @return the stock price in Birr */
    public double getPrice() {
        return price;
    }

    /** @return the available quantity */
    public int getQuantity() {
        return quantity;
    }

    /** @return the location match, or null when no district was selected */
    public MatchLevel getMatchLevel() {
        return matchLevel;
    }

    /** @return the stock freshness at search time */
    public Freshness getFreshness() {
        return freshness;
    }

    /** @return the computed relevance and freshness score */
    public double getScore() {
        return score;
    }
}
