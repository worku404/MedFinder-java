
package medfinder.repository.file;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import medfinder.exception.DataStorageException;
import medfinder.model.StockRecord;
import medfinder.repository.StockRepository;

public class FileStockRepository
        implements StockRepository, RowMapper<StockRecord> {

    private final Path path;
    private final CsvFile csvFile;
    private final List<StockRecord> stockRecords;

    public FileStockRepository() {
        this(Paths.get("src/main/resources/seed/stock.csv"),
                new CsvFile());
    }

    public FileStockRepository(Path path) {
        this(path, new CsvFile());
    }

    public FileStockRepository(Path path, CsvFile csvFile) {
        if (path == null || csvFile == null) {
            throw new IllegalArgumentException(
                    "Path and CsvFile must not be null.");
        }

        this.path = path;
        this.csvFile = csvFile;
        this.stockRecords = new ArrayList<>();

        try {
            this.stockRecords.addAll(mapAll(csvFile.read(path)));
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not read stock data from " + path + ".", e);
        }
    }

    @Override
    public String[] headers() {
        return new String[] {
                "pharmacyId", "medicineId", "quantity",
                "price", "lastConfirmedAt"
        };
    }

    @Override
    public StockRecord fromRow(Map<String, String> row) {
        try {
            return new StockRecord(
                    Integer.parseInt(requiredValue(row, "pharmacyId")),
                    Integer.parseInt(requiredValue(row, "medicineId")),
                    Integer.parseInt(requiredValue(row, "quantity")),
                    Double.parseDouble(requiredValue(row, "price")),
                    Instant.parse(requiredValue(row, "lastConfirmedAt"))
            );
        } catch (RuntimeException e) {
            throw new DataStorageException(
                    "Invalid stock CSV row: " + row, e);
        }
    }

    @Override
    public Map<String, String> toRow(StockRecord record) {
        Map<String, String> row = new HashMap<>();

        row.put("pharmacyId",
                String.valueOf(record.getPharmacyId()));
        row.put("medicineId",
                String.valueOf(record.getMedicineId()));
        row.put("quantity",
                String.valueOf(record.getQuantity()));
        row.put("price",
                String.valueOf(record.getPrice()));
        row.put("lastConfirmedAt",
                record.getLastConfirmedAt().toString());

        return row;
    }

    @Override
    public List<StockRecord> findByPharmacy(int pharmacyId) {
        List<StockRecord> result = new ArrayList<>();

        for (StockRecord record : stockRecords) {
            if (record.getPharmacyId() == pharmacyId) {
                result.add(record);
            }
        }

        return result;
    }

    @Override
    public List<StockRecord> findByMedicine(int medicineId) {
        List<StockRecord> result = new ArrayList<>();

        for (StockRecord record : stockRecords) {
            if (record.getMedicineId() == medicineId) {
                result.add(record);
            }
        }

        return result;
    }

    @Override
    public StockRecord find(int pharmacyId, int medicineId) {
        for (StockRecord record : stockRecords) {
            if (record.getPharmacyId() == pharmacyId
                    && record.getMedicineId() == medicineId) {
                return record;
            }
        }

        return null;
    }

    @Override
    public void save(StockRecord record) {
        if (record == null) {
            throw new IllegalArgumentException(
                    "Stock record must not be null.");
        }

        List<StockRecord> updated = new ArrayList<>(stockRecords);
        replaceOrAdd(updated, record);

        writeStockRecords(updated);

        stockRecords.clear();
        stockRecords.addAll(updated);
    }

    @Override
    public void delete(int pharmacyId, int medicineId) {
        List<StockRecord> updated = new ArrayList<>(stockRecords);

        boolean removed = false;
        for (int index = updated.size() - 1; index >= 0; index--) {
            StockRecord record = updated.get(index);
            if (record.getPharmacyId() == pharmacyId
                    && record.getMedicineId() == medicineId) {
                updated.remove(index);
                removed = true;
            }
        }

        if (removed) {
            writeStockRecords(updated);

            stockRecords.clear();
            stockRecords.addAll(updated);
        }
    }

    @Override
    public void saveAll(List<StockRecord> records) {
        if (records == null) {
            throw new IllegalArgumentException(
                    "Stock records list must not be null.");
        }

        List<StockRecord> updated = new ArrayList<>(stockRecords);

        for (StockRecord record : records) {
            if (record == null) {
                throw new IllegalArgumentException(
                        "Stock records must not contain null.");
            }

            replaceOrAdd(updated, record);
        }

        if (!records.isEmpty()) {
            writeStockRecords(updated);

            stockRecords.clear();
            stockRecords.addAll(updated);
        }
    }

    private void replaceOrAdd(
            List<StockRecord> list, StockRecord record) {

        for (int i = 0; i < list.size(); i++) {
            StockRecord existing = list.get(i);

            if (existing.getPharmacyId() == record.getPharmacyId()
                    && existing.getMedicineId() == record.getMedicineId()) {
                list.set(i, record);
                return;
            }
        }

        list.add(record);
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

    private void writeStockRecords(List<StockRecord> records) {
        List<Map<String, String>> rows = new ArrayList<>();

        for (StockRecord record : records) {
            rows.add(toRow(record));
        }

        try {
            csvFile.write(path, headers(), rows);
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not write stock data to " + path + ".", e);
        }
    }
}
