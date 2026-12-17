
package medfinder.repository;

import medfinder.exception.DataStorageException;
import medfinder.model.Medicine;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads medicine data from a CSV file.
 */
public class FileMedicineRepository implements MedicineRepository {

    private final Path filePath;
    private final MedicineRowMapper rowMapper;

    /**
     * Uses the default seed data file.
     */
    public FileMedicineRepository() {
        this(Paths.get("src/main/resources/seed/medicines.csv"));
    }

    /**
     * Uses the supplied CSV file path.
     */
    public FileMedicineRepository(Path filePath) {
        if (filePath == null) {
            throw new IllegalArgumentException(
                    "Medicine CSV file path cannot be null."
            );
        }

        this.filePath = filePath;
        this.rowMapper = new MedicineRowMapper();
    }

    /**
     * Finds a medicine by its ID.
     */
    @Override
    public Medicine findById(int id) {
        for (Medicine medicine : readAll()) {
            if (medicine.getId() == id) {
                return medicine;
            }
        }

        return null;
    }

    /**
     * Returns all active medicines.
     */
    @Override
    public List<Medicine> findActive() {
        List<Medicine> activeMedicines = new ArrayList<>();

        for (Medicine medicine : readAll()) {
            if (medicine.isActive()) {
                activeMedicines.add(medicine);
            }
        }

        return activeMedicines;
    }

    /**
     * Reads all medicine records from the CSV file.
     */
    private List<Medicine> readAll() {
        List<Medicine> medicines = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(
                filePath, StandardCharsets.UTF_8)) {

            // Skip the CSV header.
            String line = reader.readLine();

            if (line == null) {
                return medicines;
            }

            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] columns = line.split(",", -1);

                try {
                    medicines.add(rowMapper.map(columns));
                } catch (DataStorageException e) {
                    throw new DataStorageException(
                            "Invalid medicine data at line "
                                    + lineNumber + ".", e
                    );
                }
            }

        } catch (IOException e) {
            throw new DataStorageException(
                    "Unable to read medicine CSV file: "
                            + filePath, e
            );
        }

        return medicines;
    }
}
