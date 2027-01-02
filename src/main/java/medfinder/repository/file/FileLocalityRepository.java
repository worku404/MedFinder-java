package medfinder.repository.file;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import medfinder.exception.DataStorageException;
import medfinder.repository.LocalityRepository;

/** Reads sub-city names from the locality CSV without a separate entity mapper. */
public class FileLocalityRepository implements LocalityRepository {

    private final List<String[]> localities;

    /** Loads localities from the bundled seed path for standalone use. */
    public FileLocalityRepository() {
        this(Paths.get("src/main/resources/seed/localities.csv"), new CsvFile());
    }

    /** Loads locality rows from the supplied file. */
    public FileLocalityRepository(Path filePath) {
        this(filePath, new CsvFile());
    }

    /** Loads locality rows using the supplied CSV component. */
    public FileLocalityRepository(Path filePath, CsvFile csvFile) {
        if (filePath == null || csvFile == null) {
            throw new IllegalArgumentException(
                    "Locality path and CsvFile must not be null.");
        }

        this.localities = new ArrayList<>();
        try {
            loadRows(csvFile.read(filePath));
        } catch (IOException e) {
            throw new DataStorageException(
                    "Unable to read locality CSV file: " + filePath, e);
        }
    }

    /** @return the districts for the requested region */
    @Override
    public List<String> findDistricts(String region) {
        List<String> districts = new ArrayList<>();
        if (region == null || region.trim().isEmpty()) {
            return districts;
        }

        String requestedRegion = normalize(region);
        for (String[] locality : localities) {
            if (normalize(locality[0]).equals(requestedRegion)) {
                districts.add(locality[1]);
            }
        }
        return districts;
    }

    /** @return true when the region contains the requested district */
    @Override
    public boolean exists(String region, String district) {
        if (region == null || district == null
                || region.trim().isEmpty() || district.trim().isEmpty()) {
            return false;
        }

        String requestedRegion = normalize(region);
        String requestedDistrict = normalize(district);
        for (String[] locality : localities) {
            if (normalize(locality[0]).equals(requestedRegion)
                    && normalize(locality[1]).equals(requestedDistrict)) {
                return true;
            }
        }
        return false;
    }

    private void loadRows(List<Map<String, String>> rows) {
        int rowNumber = 1;
        for (Map<String, String> row : rows) {
            rowNumber++;
            try {
                String region = requiredValue(row, "region");
                String district = requiredValue(row, "district");
                localities.add(new String[] {region, district});
            } catch (RuntimeException e) {
                System.err.println(
                        "Warning: skipped malformed locality row " + rowNumber + ".");
            }
        }
    }

    private String requiredValue(Map<String, String> row, String column) {
        String value = row.get(column);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Missing locality " + column + ".");
        }
        return value.trim();
    }

    private String normalize(String value) {
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
