package medfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import medfinder.model.Freshness;
import medfinder.model.Location;
import medfinder.model.MatchLevel;
import medfinder.model.Medicine;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.SearchResult;
import medfinder.model.StockRecord;
import medfinder.repository.MedicineRepository;
import medfinder.repository.PharmacyRepository;
import medfinder.repository.StockRepository;
import org.junit.jupiter.api.Test;

/** Local tests for search filtering, BR-10 ordering and result limits. */
class SearchServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-28T12:00:00Z");

    @Test
    void excludesInactiveAndUnverifiedRecordsAndOrdersByLocationBeforeScore() {
        Medicine activeMedicine = medicine(1, "Amoxicillin", true);
        Medicine inactiveMedicine = medicine(2, "Amoxicillin Plus", false);

        SearchTestMedicineRepository medicines = new SearchTestMedicineRepository();
        medicines.add(activeMedicine);
        medicines.add(inactiveMedicine);

        SearchTestPharmacyRepository pharmacies = new SearchTestPharmacyRepository();
        pharmacies.add(pharmacy(1, "Bole Pharmacy", "Bole", PharmacyStatus.VERIFIED));
        pharmacies.add(pharmacy(2, "Arada Pharmacy", "Arada", PharmacyStatus.VERIFIED));
        pharmacies.add(pharmacy(3, "Pending Pharmacy", "Bole", PharmacyStatus.PENDING));
        pharmacies.add(pharmacy(4, "Out Pharmacy", "Bole", PharmacyStatus.VERIFIED));

        SearchTestStockRepository stock = new SearchTestStockRepository();
        stock.add(record(1, 1, 4, 100.0, NOW.minusSeconds(60 * 3600L)));
        stock.add(record(2, 1, 4, 1.0, NOW.minusSeconds(5 * 3600L)));
        stock.add(record(3, 1, 99, 0.5, NOW.minusSeconds(5 * 3600L)));
        stock.add(record(4, 1, 0, 2.0, NOW.minusSeconds(5 * 3600L)));
        stock.add(record(1, 2, 8, 3.0, NOW.minusSeconds(5 * 3600L)));

        SearchService service = service(medicines, stock, pharmacies);
        List<SearchResult> results = service.searchByName("amoxcillin", "Bole");

        assertEquals(3, results.size());
        assertEquals("Bole Pharmacy", results.get(0).getPharmacy().getName());
        assertEquals(Freshness.STALE, results.get(0).getFreshness());
        assertEquals("Arada Pharmacy", results.get(1).getPharmacy().getName());
        assertEquals(Freshness.FRESH, results.get(1).getFreshness());
        assertEquals("Out Pharmacy", results.get(2).getPharmacy().getName());
        assertEquals(0, results.get(2).getQuantity());
        assertEquals(MatchLevel.SAME_DISTRICT, results.get(0).getMatchLevel());
    }

    @Test
    void sortsEqualScoresByPriceThenPharmacyName() {
        SearchTestMedicineRepository medicines = new SearchTestMedicineRepository();
        medicines.add(medicine(1, "Paracetamol", true));

        SearchTestPharmacyRepository pharmacies = new SearchTestPharmacyRepository();
        pharmacies.add(pharmacy(1, "Zeta Pharmacy", "Bole", PharmacyStatus.VERIFIED));
        pharmacies.add(pharmacy(2, "Beta Pharmacy", "Arada", PharmacyStatus.VERIFIED));
        pharmacies.add(pharmacy(3, "Alpha Pharmacy", "Kirkos", PharmacyStatus.VERIFIED));

        SearchTestStockRepository stock = new SearchTestStockRepository();
        stock.add(record(1, 1, 5, 10.0, NOW.minusSeconds(2 * 3600L)));
        stock.add(record(2, 1, 5, 5.0, NOW.minusSeconds(2 * 3600L)));
        stock.add(record(3, 1, 5, 10.0, NOW.minusSeconds(2 * 3600L)));

        List<SearchResult> results = service(medicines, stock, pharmacies)
                .searchByName("Paracetamol", null);

        assertEquals("Beta Pharmacy", results.get(0).getPharmacy().getName());
        assertEquals("Alpha Pharmacy", results.get(1).getPharmacy().getName());
        assertEquals("Zeta Pharmacy", results.get(2).getPharmacy().getName());
        assertNull(results.get(0).getMatchLevel());
    }

    @Test
    void returnsAtMostTwentyResults() {
        SearchTestMedicineRepository medicines = new SearchTestMedicineRepository();
        medicines.add(medicine(1, "Ibuprofen", true));

        SearchTestPharmacyRepository pharmacies = new SearchTestPharmacyRepository();
        SearchTestStockRepository stock = new SearchTestStockRepository();
        for (int id = 1; id <= 21; id++) {
            pharmacies.add(pharmacy(id, "Pharmacy " + id, "Bole",
                    PharmacyStatus.VERIFIED));
            stock.add(record(id, 1, 1, 10.0, NOW.minusSeconds(3600)));
        }

        List<SearchResult> results = service(medicines, stock, pharmacies)
                .searchByName("Ibuprofen", null);

        assertEquals(20, results.size());
    }

    @Test
    void blankQueryReturnsNoResults() {
        SearchTestMedicineRepository medicines = new SearchTestMedicineRepository();
        SearchTestPharmacyRepository pharmacies = new SearchTestPharmacyRepository();
        SearchTestStockRepository stock = new SearchTestStockRepository();

        assertEquals(0, service(medicines, stock, pharmacies)
                .searchByName("  ", null).size());
    }

    private SearchService service(SearchTestMedicineRepository medicines,
            SearchTestStockRepository stock,
            SearchTestPharmacyRepository pharmacies) {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        return new SearchService(medicines, stock, pharmacies, clock, "Addis Ababa");
    }

    private Medicine medicine(int id, String name, boolean active) {
        return new Medicine(id, name, "Test", "Tablet", "10mg", false, active);
    }

    private Pharmacy pharmacy(int id, String name, String district,
            PharmacyStatus status) {
        String rejectionReason = status == PharmacyStatus.REJECTED ? "Test" : null;
        return new Pharmacy(id, name, "LIC-" + id,
                new Location("Addis Ababa", district), "Test address",
                status, rejectionReason, id);
    }

    private StockRecord record(int pharmacyId, int medicineId,
            int quantity, double price, Instant confirmedAt) {
        return new StockRecord(pharmacyId, medicineId, quantity, price, confirmedAt);
    }
}

class SearchTestMedicineRepository implements MedicineRepository {

    private final List<Medicine> medicines = new ArrayList<>();

    void add(Medicine medicine) {
        medicines.add(medicine);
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

class SearchTestStockRepository implements StockRepository {

    private final List<StockRecord> records = new ArrayList<>();

    void add(StockRecord record) {
        records.add(record);
    }

    @Override
    public List<StockRecord> findByPharmacy(int pharmacyId) {
        List<StockRecord> result = new ArrayList<>();
        for (StockRecord record : records) {
            if (record.getPharmacyId() == pharmacyId) {
                result.add(record);
            }
        }
        return result;
    }

    @Override
    public List<StockRecord> findByMedicine(int medicineId) {
        List<StockRecord> result = new ArrayList<>();
        for (StockRecord record : records) {
            if (record.getMedicineId() == medicineId) {
                result.add(record);
            }
        }
        return result;
    }

    @Override
    public StockRecord find(int pharmacyId, int medicineId) {
        for (StockRecord record : records) {
            if (record.getPharmacyId() == pharmacyId
                    && record.getMedicineId() == medicineId) {
                return record;
            }
        }
        return null;
    }

    @Override
    public void save(StockRecord record) {
        delete(record.getPharmacyId(), record.getMedicineId());
        records.add(record);
    }

    @Override
    public void delete(int pharmacyId, int medicineId) {
        List<StockRecord> remaining = new ArrayList<>();
        for (StockRecord record : records) {
            if (record.getPharmacyId() != pharmacyId
                    || record.getMedicineId() != medicineId) {
                remaining.add(record);
            }
        }
        records.clear();
        records.addAll(remaining);
    }

    @Override
    public void saveAll(List<StockRecord> savedRecords) {
        for (StockRecord record : savedRecords) {
            save(record);
        }
    }
}

class SearchTestPharmacyRepository implements PharmacyRepository {

    private final List<Pharmacy> pharmacies = new ArrayList<>();

    void add(Pharmacy pharmacy) {
        pharmacies.add(pharmacy);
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
        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getLicenceNumber().equalsIgnoreCase(licenceNumber)) {
                return pharmacy;
            }
        }
        return null;
    }

    @Override
    public List<Pharmacy> findByStatus(PharmacyStatus status) {
        List<Pharmacy> result = new ArrayList<>();
        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getStatus() == status) {
                result.add(pharmacy);
            }
        }
        return result;
    }

    @Override
    public void save(Pharmacy pharmacy) {
        for (int i = 0; i < pharmacies.size(); i++) {
            if (pharmacies.get(i).getId() == pharmacy.getId()) {
                pharmacies.set(i, pharmacy);
                return;
            }
        }
        pharmacies.add(pharmacy);
    }

    @Override
    public int nextId() {
        int largestId = 0;
        for (Pharmacy pharmacy : pharmacies) {
            largestId = Math.max(largestId, pharmacy.getId());
        }
        return largestId + 1;
    }
}
