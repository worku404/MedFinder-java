
package medfinder.repository;

import medfinder.exception.DataStorageException;

/**
 * Converts a locality CSV row into region and district values.
 */
public class LocalityRowMapper {

    /**
     * Expected CSV columns:
     * region,district
     *
     * @param row CSV columns
     * @return an array containing region and district
     */
    public String[] map(String[] row) {

        if (row == null || row.length != 2) {
            throw new DataStorageException(
                    "Invalid locality CSV row."
            );
        }

        String region = row[0].trim();
        String district = row[1].trim();

        if (region.isEmpty() || district.isEmpty()) {
            throw new DataStorageException(
                    "Region and district must not be empty."
            );
        }

        return new String[]{region, district};
    }
}
