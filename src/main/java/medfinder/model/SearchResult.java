package medfinder.model;

/**
 * Immutable result row for a medicine search.
 */
public final class SearchResult implements Comparable<SearchResult> {

    private final Medicine medicine;
    private final Pharmacy pharmacy;
    private final double price;
    private final int quantity;
    private final MatchLevel matchLevel;
    private final Freshness freshness;
    private final double score;

    /**
     * Creates a search result with its ordering and display data.
     *
     * @param medicine the matched medicine
     * @param pharmacy the pharmacy reporting the stock
     * @param price the reported price
     * @param quantity the reported quantity
     * @param matchLevel the location match, or null when no customer location is set
     * @param freshness the computed freshness of the stock record
     * @param score the combined relevance and freshness score
     */
    public SearchResult(Medicine medicine, Pharmacy pharmacy, double price,
            int quantity, MatchLevel matchLevel, Freshness freshness, double score) {
        this.medicine = medicine;
        this.pharmacy = pharmacy;
        this.price = price;
        this.quantity = quantity;
        this.matchLevel = matchLevel;
        this.freshness = freshness;
        this.score = score;
    }

    /** @return the matched medicine */
    public Medicine getMedicine() {
        return medicine;
    }

    /** @return the pharmacy reporting the stock */
    public Pharmacy getPharmacy() {
        return pharmacy;
    }

    /** @return the reported price */
    public double getPrice() {
        return price;
    }

    /** @return the reported quantity */
    public int getQuantity() {
        return quantity;
    }

    /** @return the location match, or null when no customer location is set */
    public MatchLevel getMatchLevel() {
        return matchLevel;
    }

    /** @return the computed freshness */
    public Freshness getFreshness() {
        return freshness;
    }

    /** @return the combined relevance and freshness score */
    public double getScore() {
        return score;
    }

    /**
     * Compares results using the BR-10 ordering keys.
     *
     * @param other the result to compare with this result
     * @return a negative value when this result should appear first, zero when
     *         the ordering keys are equal, or a positive value when it should
     *         appear later
     */
    @Override
    public int compareTo(SearchResult other) {
        boolean thisHasStock = quantity > 0;
        boolean otherHasStock = other.quantity > 0;
        if (thisHasStock != otherHasStock) {
            return thisHasStock ? -1 : 1;
        }

        if (matchLevel != null && other.matchLevel != null
                && matchLevel != other.matchLevel) {
            return matchLevel == MatchLevel.SAME_DISTRICT ? -1 : 1;
        }

        if (score > other.score) {
            return -1;
        }
        if (score < other.score) {
            return 1;
        }

        if (price < other.price) {
            return -1;
        }
        if (price > other.price) {
            return 1;
        }

        return pharmacy.getName().compareToIgnoreCase(other.pharmacy.getName());
    }
}
