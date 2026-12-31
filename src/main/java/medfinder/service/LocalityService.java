package medfinder.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import medfinder.config.AppConfig;
import medfinder.exception.ValidationException;
import medfinder.logic.TextSimilarity;
import medfinder.model.Location;
import medfinder.repository.LocalityRepository;

/** Lists, validates and matches sub-cities in the configured active region. */
public class LocalityService {

    private final LocalityRepository localityRepository;
    private final String activeRegion;
    private final String districtLabel;

    /**
     * Creates the service using the locality repository and settings values.
     *
     * @param localityRepository source of official region and district names
     * @param activeRegion configured region to serve
     * @param districtLabel user-facing label for a district
     */
    public LocalityService(LocalityRepository localityRepository,
            String activeRegion, String districtLabel) {
        if (localityRepository == null) {
            throw new IllegalArgumentException(
                    "LocalityRepository must not be null.");
        }
        if (activeRegion == null || activeRegion.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Active region must not be empty.");
        }
        if (districtLabel == null || districtLabel.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "District label must not be empty.");
        }

        this.localityRepository = localityRepository;
        this.activeRegion = activeRegion.trim();
        this.districtLabel = districtLabel.trim();
    }

    /** @return the configured region */
    public String activeRegion() {
        return activeRegion;
    }

    /**
     * Returns the sub-cities of the active region in alphabetical order.
     *
     * @return a new sorted list; never null
     */
    public List<String> districts() {
        List<String> districts = localityRepository.findDistricts(activeRegion);
        if (districts == null) {
            return new ArrayList<>();
        }

        List<String> sortedDistricts = new ArrayList<>(districts);
        Collections.sort(sortedDistricts, String.CASE_INSENSITIVE_ORDER);
        return sortedDistricts;
    }

    /** @return the configured user-facing district label */
    public String districtLabel() {
        return districtLabel;
    }

    /**
     * Builds a Location using the official district spelling.
     *
     * @param district supplied district name
     * @return the location in the active region
     * @throws ValidationException if the district is unknown
     */
    public Location toLocation(String district) {
        if (district == null || district.trim().isEmpty()) {
            throw new ValidationException("Choose a valid sub-city.");
        }

        String normalizedDistrict = TextSimilarity.normalize(district);
        for (String officialDistrict : districts()) {
            if (TextSimilarity.normalize(officialDistrict)
                    .equals(normalizedDistrict)) {
                return new Location(activeRegion, officialDistrict);
            }
        }

        throw new ValidationException(
                "Unknown sub-city: " + district.trim());
    }

    /**
     * Resolves an AI-provided district spelling to an official district name.
     *
     * @param text possible district name
     * @return official district name, or null when no close match exists
     */
    public String matchDistrict(String text) {
        String normalizedText = TextSimilarity.normalize(text);
        if (normalizedText.isEmpty()) {
            return null;
        }

        List<String> officialDistricts = districts();
        for (String district : officialDistricts) {
            if (TextSimilarity.normalize(district).equals(normalizedText)) {
                return district;
            }
        }

        String bestMatch = null;
        double bestRelevance = 0.0;
        for (String district : officialDistricts) {
            double relevance = TextSimilarity.relevance(text, district);
            if (relevance >= AppConfig.MATCH_THRESHOLD
                    && relevance > bestRelevance) {
                bestMatch = district;
                bestRelevance = relevance;
            }
        }
        return bestMatch;
    }
}
