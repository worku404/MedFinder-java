package medfinder.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import medfinder.exception.ValidationException;
import medfinder.logic.TextSimilarity;
import medfinder.model.Location;
import medfinder.repository.LocalityRepository;

/**
 * Provides locality information and validates sub-city names.
 */
public class LocalityService {

    private static final String DEFAULT_REGION = "Addis Ababa";
    private static final String DEFAULT_DISTRICT_LABEL = "Sub-city";
    private static final double MATCH_THRESHOLD = 0.6;

    private final LocalityRepository localityRepository;
    private final String activeRegion;
    private final String districtLabel;

    public LocalityService(LocalityRepository localityRepository) {
        this(localityRepository, DEFAULT_REGION, DEFAULT_DISTRICT_LABEL);
    }

    public LocalityService(
            LocalityRepository localityRepository,
            String activeRegion,
            String districtLabel) {

        if (localityRepository == null) {
            throw new IllegalArgumentException(
                    "LocalityRepository cannot be null.");
        }

        this.localityRepository = localityRepository;
        this.activeRegion = activeRegion == null || activeRegion.trim().isEmpty()
                ? DEFAULT_REGION : activeRegion.trim();
        this.districtLabel = districtLabel == null || districtLabel.trim().isEmpty()
                ? DEFAULT_DISTRICT_LABEL : districtLabel.trim();
    }

    public String activeRegion() {
        return activeRegion;
    }

    public String districtLabel() {
        return districtLabel;
    }

    public List<String> districts() {
        List<String> result =
                new ArrayList<>(localityRepository.findDistricts(activeRegion));
        result.sort(String.CASE_INSENSITIVE_ORDER);
        return Collections.unmodifiableList(result);
    }

    public Location toLocation(String district) {
        if (district == null || district.trim().isEmpty()) {
            throw new ValidationException(districtLabel + " must not be empty.");
        }

        for (String available : districts()) {
            if (available.equalsIgnoreCase(district.trim())) {
                return new Location(activeRegion, available);
            }
        }

        throw new ValidationException(
                "Invalid " + districtLabel.toLowerCase() + ": " + district.trim());
    }

    public String matchDistrict(String text) {
        String normalized = TextSimilarity.normalize(text);

        if (normalized.isEmpty()) {
            return null;
        }

        List<String> available = districts();

        for (String district : available) {
            if (TextSimilarity.normalize(district).equals(normalized)) {
                return district;
            }
        }

        String bestMatch = null;
        double bestScore = -1.0;

        for (String district : available) {
            String candidate = TextSimilarity.normalize(district);
            int longerLength = Math.max(normalized.length(), candidate.length());

            if (longerLength == 0) {
                continue;
            }

            double score = 1.0
                    - (double) TextSimilarity.distance(normalized, candidate)
                    / longerLength;

            if (score > bestScore) {
                bestScore = score;
                bestMatch = district;
            }
        }

        return bestScore >= MATCH_THRESHOLD ? bestMatch : null;
    }
}
