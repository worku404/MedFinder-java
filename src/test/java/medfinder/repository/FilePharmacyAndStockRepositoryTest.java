
package medfinder.repository.file;

import medfinder.model.Location;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.StockRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class FilePharmacyAndStockRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadSaveAndReloadPharmacy() throws Exception {
        Path file = tempDir.resolve("pharmacies.csv");

        Files.writeString(file,
                "id,name,licenceNumber,region,district,address,"
                + "status,rejectionReason,ownerUserId\n"
                + "1,Test Pharmacy,AA-100,Addis Ababa,Bole,"
                + "Bole Road,VERIFIED,,2\n");

        FilePharmacyRepository repository =
                new FilePharmacyRepository(file, new CsvFile());

        // Check that the original pharmacy was loaded.
        assertNotNull(repository.findById(1));
        assertEquals("Test Pharmacy",
                repository.findById(1).getName());

        // Save a new pharmacy.
        Pharmacy newPharmacy = new Pharmacy(
                2,
                "New Pharmacy",
                "AA-200",
                new Location("Addis Ababa", "Kirkos"),
                "Kirkos Road",
                3
        );

        repository.save(newPharmacy);

        // Create a new repository to reload the CSV file.
        FilePharmacyRepository reloaded =
                new FilePharmacyRepository(file, new CsvFile());

        assertNotNull(reloaded.findById(2));
        assertEquals("New Pharmacy",
                reloaded.findById(2).getName());
        assertEquals(3,
                reloaded.findById(2).getOwnerUserId());
    }

    @Test
    void shouldLoadSaveAndReloadStockRecord() throws Exception {
        Path file = tempDir.resolve("stock.csv");

        Files.writeString(file,
                "pharmacyId,medicineId,quantity,price,lastConfirmedAt\n"
                + "1,1,50,15.00,2026-12-28T07:00:00Z\n");

        FileStockRepository repository =
                new FileStockRepository(file, new CsvFile());

        // Check that the original stock record was loaded.
        StockRecord original = repository.find(1, 1);

        assertNotNull(original);
        assertEquals(50, original.getQuantity());

        // Save a new stock record.
        Instant confirmedAt =
                Instant.parse("2026-12-28T10:00:00Z");

        StockRecord newRecord = new StockRecord(
                2, 3, 25, 45.00, confirmedAt
        );

        repository.save(newRecord);

        // Create a new repository to reload the CSV file.
        FileStockRepository reloaded =
                new FileStockRepository(file, new CsvFile());

        StockRecord saved = reloaded.find(2, 3);

        assertNotNull(saved);
        assertEquals(25, saved.getQuantity());
        assertEquals(45.00, saved.getPrice(), 0.001);
        assertEquals(confirmedAt, saved.getLastConfirmedAt());
    }
}
