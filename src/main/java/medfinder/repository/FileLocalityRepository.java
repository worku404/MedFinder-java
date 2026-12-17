
package medfinder.repository;

import medfinder.exception.DataStorageException;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads region and district data from a CSV file.
 */
public class FileLocalityRepository implements LocalityRepository {

    private final Path filePath;
    private final LocalityRowMapper rowMapper;

    /**
     * Uses the default seed data file.
     */
    public FileLocalityRepository() {
        this(Paths.get("src/main/resources/seed/localities.csv"));
    }

    /**
     * Uses the supplied CSV file path.
     */
    public FileLocalityRepository(Path filePath) {
        if (filePath == null) {
            throw new IllegalArgumentException(
                    "Locality CSV file path cannot be null."
            );
        }

        this.filePath = filePath;
        this.rowMapper = new LocalityRowMapper();
    }

    /**
     * Lists all districts belonging to a region.
     */
    @Override
    public List<String> findDistricts(String region) {
        List<String> districts = new ArrayList<>();

        if (region == null || region.trim().isEmpty()) {
            return districts;
        }

        for (String[] locality : readAll()) {
            if (locality[0].equalsIgnoreCase(region.trim())) {
                districts.add(locality[1]);
            }
        }

        return districts;
    }

    /**
     * Checks whether a district exists in a region.
     */
    @Override
    public boolean exists(String region, String district) {

        if (region == null || district == null
                || region.trim().isEmpty()
                || district.trim().isEmpty()) {
            return false;
        }

        for (String[] locality : readAll()) {
            if (locality[0].equalsIgnoreCase(region.trim())
                    && locality[1].equalsIgnoreCase(district.trim())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Reads all locality records from the CSV file.
     */
    private List<String[]> readAll() {
        List<String[]> localities = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(
                filePath, StandardCharsets.UTF_8)) {

            // Skip the CSV header.
            String line = reader.readLine();

            if (line == null) {
                return localities;
            }

            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] columns = line.split(",", -1);

                try {
                    localities.add(rowMapper.map(columns));
                } catch (DataStorageException e) {
                    throw new DataStorageException(
                            "Invalid locality data at line "
                                    + lineNumber + ".", e
                    );
                }
            }

        } catch (IOException e) {
            throw new DataStorageException(
                    "Unable to read locality CSV file: "
                            + filePath, e
            );
        }

        return localities;
    }
}
