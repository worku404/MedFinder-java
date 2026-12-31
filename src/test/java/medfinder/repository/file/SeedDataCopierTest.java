package medfinder.repository.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import medfinder.logic.FreshnessClassifier;
import medfinder.model.Freshness;
import medfinder.model.StockRecord;
import org.junit.jupiter.api.Test;

/** Local checks for first-run seed copying and stock age conversion. */
class SeedDataCopierTest {

    @Test
    void copiesSeedFilesAndConvertsAgesUsingTheInjectedClock() throws IOException {
        Path dataDirectory = Files.createTempDirectory("medfinder-seed-copy");
        Instant copiedAt = Instant.parse("2026-12-28T12:00:00Z");
        Clock clock = Clock.fixed(copiedAt, ZoneOffset.UTC);
        SeedDataCopier copier = new SeedDataCopier(dataDirectory, clock);

        copier.copyMissing();

        assertTrue(Files.isRegularFile(dataDirectory.resolve("users.csv")));
        assertTrue(Files.isRegularFile(dataDirectory.resolve("pharmacies.csv")));
        assertTrue(Files.isRegularFile(dataDirectory.resolve("medicines.csv")));
        assertTrue(Files.isRegularFile(dataDirectory.resolve("localities.csv")));
        Path stockFile = dataDirectory.resolve("stock.csv");
        assertTrue(Files.isRegularFile(stockFile));

        List<String> stockLines = Files.readAllLines(stockFile, StandardCharsets.UTF_8);
        assertEquals("pharmacyId,medicineId,quantity,price,lastConfirmedAt",
                stockLines.get(0));
        assertFalse(stockLines.get(0).contains("ageHours"));

        FileStockRepository stockRepository = new FileStockRepository(
                stockFile, new CsvFile());
        StockRecord fresh = stockRepository.find(1, 1);
        StockRecord aging = stockRepository.find(1, 6);
        StockRecord stale = stockRepository.find(1, 13);
        assertEquals(copiedAt.minusSeconds(5 * 60 * 60),
                fresh.getLastConfirmedAt());
        assertEquals(copiedAt.minusSeconds(30 * 60 * 60),
                aging.getLastConfirmedAt());
        assertEquals(copiedAt.minusSeconds(60 * 60 * 60),
                stale.getLastConfirmedAt());
        assertEquals(Freshness.FRESH,
                FreshnessClassifier.classify(fresh.getLastConfirmedAt(), copiedAt));
        assertEquals(Freshness.AGING,
                FreshnessClassifier.classify(aging.getLastConfirmedAt(), copiedAt));
        assertEquals(Freshness.STALE,
                FreshnessClassifier.classify(stale.getLastConfirmedAt(), copiedAt));
    }

    @Test
    void doesNotReplaceWorkingFilesOnSubsequentStarts() throws IOException {
        Path dataDirectory = Files.createTempDirectory("medfinder-seed-preserve");
        SeedDataCopier copier = new SeedDataCopier(
                dataDirectory, Clock.systemUTC());
        copier.copyMissing();

        Path localities = dataDirectory.resolve("localities.csv");
        Files.write(localities, List.of("local user data"), StandardCharsets.UTF_8);
        copier.copyMissing();

        assertEquals("local user data",
                Files.readAllLines(localities, StandardCharsets.UTF_8).get(0));
    }
}
