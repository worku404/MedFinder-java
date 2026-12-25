package medfinder.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import medfinder.exception.AuthorizationException;
import medfinder.exception.NotFoundException;
import medfinder.exception.ValidationException;
import medfinder.model.Medicine;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.Pharmacist;
import medfinder.model.StockRecord;
import medfinder.repository.MedicineRepository;
import medfinder.repository.PharmacyRepository;
import medfinder.repository.StockRepository;

/**
 * Manages stock records belonging to a verified pharmacy.
 */
public class InventoryService {

    private final StockRepository stockRepository;
    private final PharmacyRepository pharmacyRepository;
    private final MedicineRepository medicineRepository;
    private final AuthService authService;
    private final Clock clock;

    /**
     * Creates the inventory service with its required dependencies.
     */
    public InventoryService(
            StockRepository stockRepository,
            PharmacyRepository pharmacyRepository,
            MedicineRepository medicineRepository,
            AuthService authService,
            Clock clock) {

        if (stockRepository == null
                || pharmacyRepository == null
                || medicineRepository == null
                || authService == null
                || clock == null) {
            throw new IllegalArgumentException(
                    "InventoryService dependencies cannot be null.");
        }

        this.stockRepository = stockRepository;
        this.pharmacyRepository = pharmacyRepository;
        this.medicineRepository = medicineRepository;
        this.authService = authService;
        this.clock = clock;
    }

    /**
     * Lists the stock records belonging to the current pharmacist.
     */
    public List<StockRecord> listStock() {
        Pharmacy pharmacy = requireVerifiedPharmacy();

        return stockRepository.findByPharmacy(pharmacy.getId());
    }

    /**
     * Adds a medicine to the current pharmacist's stock.
     */
    public void addStock(int medicineId, int quantity, double price) {
        Pharmacy pharmacy = requireVerifiedPharmacy();

        requireActiveMedicine(medicineId);

        if (stockRepository.find(pharmacy.getId(), medicineId) != null) {
            throw new ValidationException(
                    "This medicine is already in your stock.");
        }

        StockRecord record = new StockRecord(
                pharmacy.getId(),
                medicineId,
                quantity,
                price,
                Instant.now(clock));

        stockRepository.save(record);
    }

    /**
     * Updates the quantity and price of an existing stock record.
     */
    public void editStock(int medicineId, int quantity, double price) {
        Pharmacy pharmacy = requireVerifiedPharmacy();

        requireActiveMedicine(medicineId);

        StockRecord record =
                stockRepository.find(pharmacy.getId(), medicineId);

        if (record == null) {
            throw new NotFoundException(
                    "This medicine is not in your stock.");
        }

        record.update(quantity, price, Instant.now(clock));
        stockRepository.save(record);
    }

    /**
     * Removes a medicine from the current pharmacist's stock.
     */
    public void removeStock(int medicineId) {
        Pharmacy pharmacy = requireVerifiedPharmacy();

        StockRecord record =
                stockRepository.find(pharmacy.getId(), medicineId);

        if (record == null) {
            throw new NotFoundException(
                    "This medicine is not in your stock.");
        }

        stockRepository.delete(pharmacy.getId(), medicineId);
    }

    /**
     * Reconfirms selected stock records without changing quantity or price.
     */
    public void reconfirm(List<Integer> medicineIds) {
        Pharmacy pharmacy = requireVerifiedPharmacy();

        if (medicineIds == null) {
            throw new ValidationException(
                    "Medicine IDs must not be null.");
        }

        List<StockRecord> records = new ArrayList<StockRecord>();

        // Find every record before changing any of them.
        for (Integer medicineId : medicineIds) {
            if (medicineId == null) {
                throw new ValidationException(
                        "Medicine ID must not be null.");
            }

            StockRecord record =
                    stockRepository.find(pharmacy.getId(), medicineId);

            if (record == null) {
                throw new NotFoundException(
                        "Medicine is not in your stock: " + medicineId);
            }

            records.add(record);
        }

        Instant now = Instant.now(clock);

        for (StockRecord record : records) {
            record.reconfirm(now);
        }

        stockRepository.saveAll(records);
    }

    /**
     * Reconfirms every stock record belonging to the current pharmacist.
     */
    public void reconfirmAll() {
        Pharmacy pharmacy = requireVerifiedPharmacy();

        List<StockRecord> records =
                stockRepository.findByPharmacy(pharmacy.getId());

        Instant now = Instant.now(clock);

        for (StockRecord record : records) {
            record.reconfirm(now);
        }

        stockRepository.saveAll(records);
    }

    /**
     * Checks that the current pharmacist owns a verified pharmacy.
     */
    private Pharmacy requireVerifiedPharmacy() {
        Pharmacist pharmacist = authService.requirePharmacist();

        Pharmacy pharmacy =
                pharmacyRepository.findByOwner(pharmacist.getId());

        if (pharmacy == null
                || pharmacy.getStatus() != PharmacyStatus.VERIFIED) {
            throw new AuthorizationException(
                    "You must have a verified pharmacy to manage stock.");
        }

        return pharmacy;
    }

    /**
     * Checks that a medicine exists and is active.
     */
    private void requireActiveMedicine(int medicineId) {
        Medicine medicine = medicineRepository.findById(medicineId);

        if (medicine == null || !medicine.isActive()) {
            throw new NotFoundException(
                    "Medicine not found or inactive: " + medicineId);
        }
    }
}