package medfinder.service;


import static medfinder.config.AppConfig.MATCH_THRESHOLD;
import static medfinder.config.AppConfig.MAX_RESULTS;
import static medfinder.config.AppConfig.WEIGHT_FRESHNESS;
import static medfinder.config.AppConfig.WEIGHT_RELEVANCE;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import medfinder.logic.FreshnessClassifier;
import medfinder.logic.TextSimilarity;
import medfinder.model.Freshness;
import medfinder.model.Location;
import medfinder.model.MatchLevel;
import medfinder.model.Medicine;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.SearchResult;
import medfinder.model.StockRecord;
import medfinder.repository.MedicineRepository;
import medfinder.repository.PharmacyRepository;
import medfinder.repository.StockRepository;

/** Searches active medicines in verified pharmacies and orders matching stock. */
public class SearchService implements Comparator<SearchResult> {

    private final MedicineRepository medicineRepository;
    private final StockRepository stockRepository;
    private final PharmacyRepository pharmacyRepository;
    private final Clock clock;
    private final String activeRegion;

    /**
     * Creates a search service with its repositories, clock and active region.
     *
     * @param medicineRepository source of active medicines
     * @param stockRepository source of pharmacy stock
     * @param pharmacyRepository source of pharmacy verification status
     * @param clock clock used to calculate freshness consistently
     * @param activeRegion region used to compare the customer's district
     */
    public SearchService(MedicineRepository medicineRepository,
            StockRepository stockRepository,
            PharmacyRepository pharmacyRepository,
            Clock clock, String activeRegion) {
        if (medicineRepository == null || stockRepository == null
                || pharmacyRepository == null || clock == null) {
            throw new IllegalArgumentException(
                    "SearchService dependencies must not be null.");
        }
        if (activeRegion == null || activeRegion.trim().isEmpty()) {
            throw new IllegalArgumentException("Active region must not be empty.");
        }

        this.medicineRepository = medicineRepository;
        this.stockRepository = stockRepository;
        this.pharmacyRepository = pharmacyRepository;
        this.clock = clock;
        this.activeRegion = activeRegion.trim();
    }

    /**
     * Finds and orders available records for a medicine-name query.
     *
     * @param text medicine text typed by the customer
     * @param district selected customer district, or null when not selected
     * @return at most MAX_RESULTS ordered results; never null
     */
    public List<SearchResult> searchByName(String text, String district) {
        List<SearchResult> results = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return results;
        }

        Location customerLocation = null;
        if (district != null && !district.trim().isEmpty()) {
            customerLocation = new Location(activeRegion, district);
        }

        Instant now = Instant.now(clock);
        List<Medicine> medicines = medicineRepository.findActive();
        if (medicines == null) {
            return results;
        }

        for (Medicine medicine : medicines) {
            addMedicineResults(results, medicine, text, customerLocation, now);
        }

        Collections.sort(results, this);
        if (results.size() > MAX_RESULTS) {
            return new ArrayList<>(results.subList(0, MAX_RESULTS));
        }
        return results;
    }

    /**
     * Compares results using BR-10: stock, location, score, price, pharmacy name.
     *
     * @param first first search result
     * @param second second search result
     * @return a negative number when first should appear earlier
     */
    @Override
    public int compare(SearchResult first, SearchResult second) {
        boolean firstInStock = first.getQuantity() > 0;
        boolean secondInStock = second.getQuantity() > 0;
        if (firstInStock != secondInStock) {
            return firstInStock ? -1 : 1;
        }

        MatchLevel firstMatch = first.getMatchLevel();
        MatchLevel secondMatch = second.getMatchLevel();
        if (firstMatch != null && secondMatch != null
                && firstMatch != secondMatch) {
            return firstMatch == MatchLevel.SAME_DISTRICT ? -1 : 1;
        }

        if (first.getScore() > second.getScore()) {
            return -1;
        }
        if (first.getScore() < second.getScore()) {
            return 1;
        }

        if (first.getPrice() < second.getPrice()) {
            return -1;
        }
        if (first.getPrice() > second.getPrice()) {
            return 1;
        }

        int nameOrder = first.getPharmacy().getName()
                .compareToIgnoreCase(second.getPharmacy().getName());
        if (nameOrder != 0) {
            return nameOrder;
        }
        return first.getPharmacy().getName()
                .compareTo(second.getPharmacy().getName());
    }

    private void addMedicineResults(List<SearchResult> results,
            Medicine medicine, String text, Location customerLocation,
            Instant now) {
        double relevance = TextSimilarity.relevance(text, medicine.getName());
        if (relevance < MATCH_THRESHOLD) {
            return;
        }

        List<StockRecord> stockRecords =
                stockRepository.findByMedicine(medicine.getId());
        if (stockRecords == null) {
            return;
        }

        for (StockRecord stock : stockRecords) {
            Pharmacy pharmacy = pharmacyRepository.findById(stock.getPharmacyId());
            if (pharmacy == null || pharmacy.getStatus() != PharmacyStatus.VERIFIED) {
                continue;
            }

            Freshness freshness = FreshnessClassifier.classify(
                    stock.getLastConfirmedAt(), now);
            MatchLevel matchLevel = null;
            if (customerLocation != null) {
                matchLevel = pharmacy.getLocation().matchLevel(customerLocation);
            }
            double score = score(relevance, freshness);
            results.add(new SearchResult(medicine, pharmacy,
                    stock.getPrice(), stock.getQuantity(), matchLevel,
                    freshness, score));
        }
    }

    private double score(double relevance, Freshness freshness) {
        return WEIGHT_RELEVANCE * relevance
                + WEIGHT_FRESHNESS * freshness.value();
    }
}
