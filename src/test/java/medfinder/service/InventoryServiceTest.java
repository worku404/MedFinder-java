
package medfinder.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import medfinder.exception.AuthorizationException;
import medfinder.exception.NotFoundException;
import medfinder.exception.ValidationException;
import medfinder.model.Location;
import medfinder.model.Medicine;
import medfinder.model.Pharmacist;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.StockRecord;
import medfinder.model.User;
import medfinder.repository.MedicineRepository;
import medfinder.repository.PharmacyRepository;
import medfinder.repository.StockRepository;
import medfinder.repository.UserRepository;

class InventoryServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-12-25T10:00:00Z");

    private FakeStockRepository stockRepository;
    private FakePharmacyRepository pharmacyRepository;
    private FakeMedicineRepository medicineRepository;
    private Session session;
    private InventoryService service;

    @BeforeEach
    void setUp() {
        stockRepository = new FakeStockRepository();
        pharmacyRepository = new FakePharmacyRepository();
        medicineRepository = new FakeMedicineRepository();

        FakeUserRepository userRepository = new FakeUserRepository();
        session = new Session();

        Pharmacist pharmacist = new Pharmacist(
                7, "Test Pharmacist", "test@example.com", "hash");
        session.setUser(pharmacist);

        AuthService authService =
                new AuthService(userRepository, session);

        Pharmacy pharmacy = new Pharmacy(
                10,
                "Test Pharmacy",
                "LIC-100",
                new Location("Addis Ababa", "Bole"),
                "Bole Road",
                PharmacyStatus.VERIFIED,
                null,
                7);

        pharmacyRepository.save(pharmacy);

        medicineRepository.add(new Medicine(
                1, "Paracetamol", "Pain relief",
                "Tablet", "500mg", false, true));

        medicineRepository.add(new Medicine(
                2, "Inactive Medicine", "Other",
                "Tablet", "250mg", false, false));

        service = new InventoryService(
                stockRepository,
                pharmacyRepository,
                medicineRepository,
                authService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void listStockReturnsPharmacyRecords() {
        StockRecord record = record(1, 10, 1, 20, 5.0);
        stockRepository.save(record);

        List<StockRecord> result = service.listStock();

        assertEquals(1, result.size());
        assertSame(record, result.get(0));
    }

    @Test
    void addStockSavesNewRecordWithCurrentTime() {
        service.addStock(1, 20, 5.0);

        StockRecord saved = stockRepository.find(10, 1);

        assertNotNull(saved);
        assertEquals(20, saved.getQuantity());
        assertEquals(5.0, saved.getPrice());
        assertEquals(NOW, saved.getLastConfirmedAt());
    }

    @Test
    void addStockRejectsDuplicateMedicine() {
        stockRepository.save(record(1, 10, 1, 10, 4.0));

        assertThrows(
                ValidationException.class,
                () -> service.addStock(1, 20, 5.0));
    }

    @Test
    void addStockRejectsInactiveMedicine() {
        assertThrows(
                NotFoundException.class,
                () -> service.addStock(2, 20, 5.0));
    }

    @Test
    void addStockRejectsUnknownMedicine() {
        assertThrows(
                NotFoundException.class,
                () -> service.addStock(99, 20, 5.0));
    }

    @Test
    void editStockUpdatesQuantityPriceAndTime() {
        stockRepository.save(record(1, 10, 1, 10, 4.0));

        service.editStock(1, 30, 8.5);

        StockRecord updated = stockRepository.find(10, 1);

        assertEquals(30, updated.getQuantity());
        assertEquals(8.5, updated.getPrice());
        assertEquals(NOW, updated.getLastConfirmedAt());
    }

    @Test
    void editStockRejectsMissingRecord() {
        assertThrows(
                NotFoundException.class,
                () -> service.editStock(1, 30, 8.5));
    }

    @Test
    void editStockRejectsInvalidQuantity() {
        stockRepository.save(record(1, 10, 1, 10, 4.0));

        assertThrows(
                ValidationException.class,
                () -> service.editStock(1, -1, 8.5));
    }

    @Test
    void editStockRejectsInvalidPrice() {
        stockRepository.save(record(1, 10, 1, 10, 4.0));

        assertThrows(
                ValidationException.class,
                () -> service.editStock(1, 20, 0));
    }

    @Test
    void removeStockDeletesExistingRecord() {
        stockRepository.save(record(1, 10, 1, 10, 4.0));

        service.removeStock(1);

        assertNull(stockRepository.find(10, 1));
    }

    @Test
    void removeStockRejectsMissingRecord() {
        assertThrows(
                NotFoundException.class,
                () -> service.removeStock(1));
    }

    @Test
    void reconfirmUpdatesTimestampWithoutChangingStockDetails() {
        StockRecord record = record(1, 10, 1, 15, 6.0);
        stockRepository.save(record);

        service.reconfirm(Arrays.asList(1));

        StockRecord updated = stockRepository.find(10, 1);

        assertEquals(15, updated.getQuantity());
        assertEquals(6.0, updated.getPrice());
        assertEquals(NOW, updated.getLastConfirmedAt());
    }

    @Test
    void reconfirmRejectsNullList() {
        assertThrows(
                ValidationException.class,
                () -> service.reconfirm(null));
    }

    @Test
    void reconfirmRejectsNullMedicineId() {
        List<Integer> ids = new ArrayList<Integer>();
        ids.add(null);

        assertThrows(
                ValidationException.class,
                () -> service.reconfirm(ids));
    }

    @Test
    void reconfirmRejectsMissingRecordWithoutUpdatingOtherRecords() {
        StockRecord existing = record(
                1, 10, 1, 15, 6.0);
        stockRepository.save(existing);

        assertThrows(
                NotFoundException.class,
                () -> service.reconfirm(Arrays.asList(1, 99)));

        assertEquals(
                Instant.parse("2026-12-20T10:00:00Z"),
                existing.getLastConfirmedAt());
    }

    @Test
    void reconfirmAllUpdatesEveryRecord() {
        StockRecord first = record(1, 10, 1, 10, 4.0);
        StockRecord second = record(2, 10, 2, 20, 7.0);

        stockRepository.save(first);
        stockRepository.save(second);

        service.reconfirmAll();

        assertEquals(NOW, first.getLastConfirmedAt());
        assertEquals(NOW, second.getLastConfirmedAt());
    }

    @Test
    void pharmacistWithoutVerifiedPharmacyCannotListStock() {
        Pharmacy pendingPharmacy = new Pharmacy(
                10,
                "Test Pharmacy",
                "LIC-100",
                new Location("Addis Ababa", "Bole"),
                "Bole Road",
                PharmacyStatus.PENDING,
                null,
                7);

        pharmacyRepository.save(pendingPharmacy);

        Pharmacy storedPharmacy = pharmacyRepository.findByOwner(7);

        assertNotNull(storedPharmacy);
        assertEquals(PharmacyStatus.PENDING, storedPharmacy.getStatus());
        assertNotEquals(PharmacyStatus.VERIFIED, storedPharmacy.getStatus());

        assertThrows(
                AuthorizationException.class,
                () -> service.listStock());
    }

    @Test
    void unauthenticatedUserCannotManageStock() {
        session.clear();

        assertThrows(
                AuthorizationException.class,
                () -> service.listStock());
    }

    private StockRecord record(
            int id, int pharmacyId, int medicineId,
            int quantity, double price) {
        return new StockRecord(
                pharmacyId,
                medicineId,
                quantity,
                price,
                Instant.parse("2026-12-20T10:00:00Z"));
    }
}

class FakeStockRepository implements StockRepository {

    private final List<StockRecord> records =
            new ArrayList<StockRecord>();

    public List<StockRecord> findByPharmacy(int pharmacyId) {
        List<StockRecord> result = new ArrayList<StockRecord>();

        for (StockRecord record : records) {
            if (record.getPharmacyId() == pharmacyId) {
                result.add(record);
            }
        }
        return result;
    }

    public List<StockRecord> findByMedicine(int medicineId) {
        List<StockRecord> result = new ArrayList<StockRecord>();

        for (StockRecord record : records) {
            if (record.getMedicineId() == medicineId) {
                result.add(record);
            }
        }
        return result;
    }

    public StockRecord find(int pharmacyId, int medicineId) {
        for (StockRecord record : records) {
            if (record.getPharmacyId() == pharmacyId
                    && record.getMedicineId() == medicineId) {
                return record;
            }
        }
        return null;
    }

    public void save(StockRecord record) {
        StockRecord existing = find(
                record.getPharmacyId(), record.getMedicineId());

        if (existing != null) {
            records.remove(existing);
        }
        records.add(record);
    }

    public void delete(int pharmacyId, int medicineId) {
        StockRecord existing = find(pharmacyId, medicineId);
        if (existing != null) {
            records.remove(existing);
        }
    }

    public void saveAll(List<StockRecord> newRecords) {
        for (StockRecord record : newRecords) {
            save(record);
        }
    }
}

class FakeMedicineRepository implements MedicineRepository {

    private final List<Medicine> medicines =
            new ArrayList<Medicine>();

    void add(Medicine medicine) {
        medicines.add(medicine);
    }

    public Medicine findById(int id) {
        for (Medicine medicine : medicines) {
            if (medicine.getId() == id) {
                return medicine;
            }
        }
        return null;
    }

    public List<Medicine> findActive() {
        List<Medicine> result = new ArrayList<Medicine>();

        for (Medicine medicine : medicines) {
            if (medicine.isActive()) {
                result.add(medicine);
            }
        }
        return result;
    }
}

class FakePharmacyRepository implements PharmacyRepository {

    private final List<Pharmacy> pharmacies =
            new ArrayList<Pharmacy>();

    public Pharmacy findById(int id) {
        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getId() == id) {
                return pharmacy;
            }
        }
        return null;
    }

    public Pharmacy findByOwner(int ownerUserId) {
        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getOwnerUserId() == ownerUserId) {
                return pharmacy;
            }
        }
        return null;
    }

    public Pharmacy findByLicence(String licenceNumber) {
        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getLicenceNumber().equals(licenceNumber)) {
                return pharmacy;
            }
        }
        return null;
    }

    public List<Pharmacy> findByStatus(PharmacyStatus status) {
        List<Pharmacy> result = new ArrayList<Pharmacy>();

        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getStatus() == status) {
                result.add(pharmacy);
            }
        }
        return result;
    }

    public void save(Pharmacy pharmacy) {
        Pharmacy existing = findById(pharmacy.getId());

        if (existing != null) {
            pharmacies.remove(existing);
        }

        pharmacies.add(pharmacy);
    }

    public int nextId() {
        return pharmacies.size() + 1;
    }
}

class FakeUserRepository implements UserRepository {

    public User findById(int id) {
        return null;
    }

    public User findByEmail(String email) {
        return null;
    }

    public List<User> findAll() {
        return new ArrayList<User>();
    }

    public void save(User user) {
    }

    public int nextId() {
        return 1;
    }
}
