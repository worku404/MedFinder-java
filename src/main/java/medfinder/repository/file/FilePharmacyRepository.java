
package medfinder.repository.file;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import medfinder.exception.DataStorageException;
import medfinder.model.Location;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.repository.PharmacyRepository;

public class FilePharmacyRepository
        implements PharmacyRepository, RowMapper<Pharmacy> {

    private final Path path;
    private final CsvFile csvFile;
    private final List<Pharmacy> pharmacies;

    public FilePharmacyRepository() {
        this(Paths.get("src/main/resources/seed/pharmacies.csv"),
                new CsvFile());
    }

    public FilePharmacyRepository(Path path) {
        this(path, new CsvFile());
    }

    public FilePharmacyRepository(Path path, CsvFile csvFile) {
        if (path == null || csvFile == null) {
            throw new IllegalArgumentException(
                    "Path and CsvFile must not be null.");
        }

        this.path = path;
        this.csvFile = csvFile;
        this.pharmacies = new ArrayList<>();

        try {
            this.pharmacies.addAll(mapAll(csvFile.read(path)));
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not read pharmacy data from " + path + ".", e);
        }
    }

    @Override
    public String[] headers() {
        return new String[] {
                "id", "name", "licenceNumber", "region", "district",
                "address", "status", "rejectionReason", "ownerUserId"
        };
    }

    @Override
    public Pharmacy fromRow(Map<String, String> row) {
        try {
            return new Pharmacy(
                    Integer.parseInt(requiredValue(row, "id")),
                    requiredValue(row, "name"),
                    requiredValue(row, "licenceNumber"),
                    new Location(
                            requiredValue(row, "region"),
                            requiredValue(row, "district")),
                    requiredValue(row, "address"),
                    PharmacyStatus.valueOf(
                            requiredValue(row, "status").toUpperCase()),
                    emptyToNull(row.get("rejectionReason")),
                    Integer.parseInt(requiredValue(row, "ownerUserId"))
            );
        } catch (RuntimeException e) {
            throw new DataStorageException(
                    "Invalid pharmacy CSV row: " + row, e);
        }
    }

    @Override
    public Map<String, String> toRow(Pharmacy pharmacy) {
        Map<String, String> row = new HashMap<>();

        row.put("id", String.valueOf(pharmacy.getId()));
        row.put("name", pharmacy.getName());
        row.put("licenceNumber", pharmacy.getLicenceNumber());
        row.put("region", pharmacy.getLocation().getRegion());
        row.put("district", pharmacy.getLocation().getDistrict());
        row.put("address", pharmacy.getAddress());
        row.put("status", pharmacy.getStatus().name());
        row.put("rejectionReason",
                pharmacy.getRejectionReason() == null
                        ? "" : pharmacy.getRejectionReason());
        row.put("ownerUserId",
                String.valueOf(pharmacy.getOwnerUserId()));

        return row;
    }

    @Override
    public Pharmacy findById(int id) {
        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getId() == id) {
                return pharmacy;
            }
        }
        return null;
    }

    @Override
    public Pharmacy findByOwner(int ownerUserId) {
        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getOwnerUserId() == ownerUserId) {
                return pharmacy;
            }
        }
        return null;
    }

    @Override
    public Pharmacy findByLicence(String licenceNumber) {
        if (licenceNumber == null) {
            return null;
        }

        String normalized = normalizeLicence(licenceNumber);

        for (Pharmacy pharmacy : pharmacies) {
            if (normalizeLicence(pharmacy.getLicenceNumber())
                    .equals(normalized)) {
                return pharmacy;
            }
        }
        return null;
    }

    @Override
    public List<Pharmacy> findByStatus(PharmacyStatus status) {
        List<Pharmacy> result = new ArrayList<>();

        if (status == null) {
            return result;
        }

        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getStatus() == status) {
                result.add(pharmacy);
            }
        }
        return result;
    }

    @Override
    public void save(Pharmacy pharmacy) {
        if (pharmacy == null) {
            throw new IllegalArgumentException(
                    "Pharmacy must not be null.");
        }

        List<Pharmacy> updated = new ArrayList<>(pharmacies);
        int index = indexOfId(updated, pharmacy.getId());

        if (index < 0) {
            updated.add(pharmacy);
        } else {
            updated.set(index, pharmacy);
        }

        writePharmacies(updated);
        pharmacies.clear();
        pharmacies.addAll(updated);
    }

    @Override
    public int nextId() {
        int largestId = 0;

        for (Pharmacy pharmacy : pharmacies) {
            largestId = Math.max(largestId, pharmacy.getId());
        }

        return largestId + 1;
    }

    private String requiredValue(
            Map<String, String> row, String column) {
        String value = row.get(column);

        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Missing value for " + column + ".");
        }

        return value.trim();
    }

    private String emptyToNull(String value) {
        return value == null || value.trim().isEmpty()
                ? null : value.trim();
    }

    private String normalizeLicence(String value) {
        return value.replaceAll("\\s+", "").toLowerCase();
    }

    private int indexOfId(List<Pharmacy> list, int id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }

    private void writePharmacies(List<Pharmacy> list) {
        List<Map<String, String>> rows = new ArrayList<>();

        for (Pharmacy pharmacy : list) {
            rows.add(toRow(pharmacy));
        }

        try {
            csvFile.write(path, headers(), rows);
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not write pharmacy data to " + path + ".", e);
        }
    }
}
