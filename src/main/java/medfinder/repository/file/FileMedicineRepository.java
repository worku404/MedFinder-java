
package medfinder.repository.file;

import medfinder.exception.DataStorageException;
import medfinder.model.Medicine;
import medfinder.repository.MedicineRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FileMedicineRepository
        implements MedicineRepository, RowMapper<Medicine> {

    private final Path filePath;
    private final List<Medicine> medicines;

    public FileMedicineRepository() {
        this(Paths.get("src/main/resources/seed/medicines.csv"), new CsvFile());
    }

    public FileMedicineRepository(Path filePath) {
        this(filePath, new CsvFile());
    }

    public FileMedicineRepository(Path filePath, CsvFile csvFile) {
        if (filePath == null || csvFile == null) {
            throw new IllegalArgumentException(
                    "Medicine path and CsvFile must not be null.");
        }

        this.filePath = filePath;

        try {
            this.medicines = mapAll(csvFile.read(filePath));
        } catch (IOException e) {
            throw new DataStorageException(
                    "Unable to read medicine CSV file: " + filePath, e);
        }
    }

    @Override
    public String[] headers() {
        return new String[]{
                "id", "name", "category", "dosageForm",
                "strength", "prescriptionRequired", "active"
        };
    }

    @Override
    public Medicine fromRow(Map<String, String> row) {
        try {
            return new Medicine(
                    Integer.parseInt(row.get("id").trim()),
                    row.get("name").trim(),
                    row.get("category").trim(),
                    row.get("dosageForm").trim(),
                    row.get("strength").trim(),
                    parseBoolean(row.get("prescriptionRequired"), "prescriptionRequired"),
                    parseBoolean(row.get("active"), "active")
            );
        } catch (RuntimeException e) {
            throw new DataStorageException(
                    "Invalid medicine CSV row: " + row, e);
        }
    }

    private boolean parseBoolean(String value, String column) {
        if (value == null || !(value.trim().equalsIgnoreCase("true")
                || value.trim().equalsIgnoreCase("false"))) {
            throw new IllegalArgumentException(
                    "Invalid boolean value for " + column + ".");
        }
        return Boolean.parseBoolean(value.trim());
    }

    @Override
    public Map<String, String> toRow(Medicine medicine) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("id", String.valueOf(medicine.getId()));
        row.put("name", medicine.getName());
        row.put("category", medicine.getCategory());
        row.put("dosageForm", medicine.getDosageForm());
        row.put("strength", medicine.getStrength());
        row.put("prescriptionRequired",
                String.valueOf(medicine.isPrescriptionRequired()));
        row.put("active", String.valueOf(medicine.isActive()));
        return row;
    }

    @Override
    public Medicine findById(int id) {
        for (Medicine medicine : medicines) {
            if (medicine.getId() == id) {
                return medicine;
            }
        }
        return null;
    }

    @Override
    public List<Medicine> findActive() {
        List<Medicine> activeMedicines = new ArrayList<>();
        for (Medicine medicine : medicines) {
            if (medicine.isActive()) {
                activeMedicines.add(medicine);
            }
        }
        return activeMedicines;
    }
}
