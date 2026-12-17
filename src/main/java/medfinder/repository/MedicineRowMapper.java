
package medfinder.repository;

import medfinder.model.Medicine;
import medfinder.exception.DataStorageException;

/**
 * Converts a CSV row into a Medicine object.
 */
public class MedicineRowMapper {

    /**
     * Maps one CSV row to a Medicine object.
     *
     * Expected columns:
     * id,name,category,dosageForm,strength,prescriptionRequired,active
     */
    public Medicine map(String[] row) {

        if (row == null || row.length != 7) {
            throw new DataStorageException("Invalid medicine CSV row.");
        }

        try {
            int id = Integer.parseInt(row[0].trim());
            String name = row[1].trim();
            String category = row[2].trim();
            String dosageForm = row[3].trim();
            String strength = row[4].trim();

            boolean prescriptionRequired =
                    Boolean.parseBoolean(row[5].trim());

            boolean active =
                    Boolean.parseBoolean(row[6].trim());

            return new Medicine(
                    id,
                    name,
                    category,
                    dosageForm,
                    strength,
                    prescriptionRequired,
                    active
            );

        } catch (RuntimeException e) {
            throw new DataStorageException(
                    "Unable to read medicine CSV row.", e
            );
        }
    }
}
