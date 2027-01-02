package medfinder.repository.file;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import medfinder.exception.DataStorageException;

/** Copies bundled seed files into the working data directory on first run. */
public final class SeedDataCopier {

    private static final String[] SEED_FILES = {
            "localities.csv", "medicines.csv", "pharmacies.csv", "users.csv"
    };
    private static final String STOCK_FILE = "stock.csv";

    private final Path dataDirectory;
    private final Clock clock;

    /** Creates a seed copier with the target directory and clock. */
    public SeedDataCopier(Path dataDirectory, Clock clock) {
        if (dataDirectory == null || clock == null) {
            throw new IllegalArgumentException(
                    "Data directory and clock must not be null.");
        }
        this.dataDirectory = dataDirectory;
        this.clock = clock;
    }

    /** Copies only missing files and converts stock age hours to UTC timestamps. */
    public void copyMissing() {
        try {
            Files.createDirectories(dataDirectory);
            for (String fileName : SEED_FILES) {
                Path target = dataDirectory.resolve(fileName);
                if (!Files.exists(target)) {
                    copySeedFile(fileName, target);
                }
            }

            Path stockTarget = dataDirectory.resolve(STOCK_FILE);
            if (!Files.exists(stockTarget)) {
                copyStockFile(stockTarget);
            }
        } catch (IOException e) {
            throw new DataStorageException(
                    "Could not prepare working data in " + dataDirectory + ".", e);
        }
    }

    private void copySeedFile(String fileName, Path target) throws IOException {
        Path temporary = Files.createTempFile(dataDirectory, "medfinder-", ".tmp");
        try {
            InputStream seed = openSeed(fileName);
            if (seed == null) {
                throw new IOException("Bundled seed file is missing: " + fileName);
            }
            try (InputStream input = seed) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            moveIntoPlace(temporary, target);
        } catch (IOException e) {
            deleteTemporary(temporary, e);
            throw e;
        }
    }

    private void copyStockFile(Path target) throws IOException {
        Path temporary = Files.createTempFile(dataDirectory, "medfinder-stock-", ".tmp");
        try {
            InputStream seed = openSeed(STOCK_FILE);
            if (seed == null) {
                throw new IOException("Bundled seed file is missing: " + STOCK_FILE);
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(seed, StandardCharsets.UTF_8));
                    BufferedWriter writer = Files.newBufferedWriter(
                            temporary, StandardCharsets.UTF_8)) {
                writeConvertedStock(reader, writer);
            }
            moveIntoPlace(temporary, target);
        } catch (IOException e) {
            deleteTemporary(temporary, e);
            throw e;
        }
    }

    private void writeConvertedStock(BufferedReader reader, BufferedWriter writer)
            throws IOException {
        String header = reader.readLine();
        if (!"pharmacyId,medicineId,quantity,price,ageHours".equals(header)) {
            throw new IOException(
                    "Bundled stock.csv must use the ageHours seed format.");
        }

        writer.write("pharmacyId,medicineId,quantity,price,lastConfirmedAt");
        writer.newLine();
        Instant copiedAt = Instant.now(clock);
        String line;
        int lineNumber = 1;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.trim().isEmpty()) {
                continue;
            }
            String[] fields = line.split(",", -1);
            if (fields.length != 5) {
                throw new IOException(
                        "Invalid stock seed row at line " + lineNumber + ".");
            }

            long ageHours;
            Instant lastConfirmedAt;
            try {
                ageHours = Long.parseLong(fields[4].trim());
                if (ageHours < 0) {
                    throw new IllegalArgumentException(
                            "Stock age cannot be negative.");
                }
                lastConfirmedAt = copiedAt.minus(Duration.ofHours(ageHours));
            } catch (RuntimeException e) {
                throw new IOException(
                        "Invalid ageHours in stock seed row at line "
                                + lineNumber + ".", e);
            }

            writer.write(fields[0].trim());
            writer.write(',');
            writer.write(fields[1].trim());
            writer.write(',');
            writer.write(fields[2].trim());
            writer.write(',');
            writer.write(fields[3].trim());
            writer.write(',');
            writer.write(lastConfirmedAt.toString());
            writer.newLine();
        }
    }

    private InputStream openSeed(String fileName) {
        return SeedDataCopier.class.getClassLoader()
                .getResourceAsStream("seed/" + fileName);
    }

    private void moveIntoPlace(Path temporary, Path target) throws IOException {
        try {
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, target);
        }
    }

    private void deleteTemporary(Path temporary, IOException failure)
            throws IOException {
        try {
            Files.deleteIfExists(temporary);
        } catch (IOException cleanupFailure) {
            failure.addSuppressed(cleanupFailure);
        }
    }
}
