package medfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import medfinder.exception.NotFoundException;
import medfinder.model.Medicine;
import medfinder.repository.MedicineRepository;
import org.junit.jupiter.api.Test;

/** Local tests for catalogue sorting and id lookup. */
class CatalogueServiceTest {

    @Test
    void listActiveReturnsSortedDefensiveCopy() {
        Medicine zMedicine = medicine(1, "Zinc");
        Medicine aMedicine = medicine(2, "Aspirin");
        CatalogueService service = new CatalogueService(
                new CatalogueTestRepository(Arrays.asList(zMedicine, aMedicine)));

        List<Medicine> result = service.listActive();

        assertEquals(Arrays.asList(aMedicine, zMedicine), result);
        result.clear();
        assertEquals(2, service.listActive().size());
    }

    @Test
    void findByIdReturnsMedicineFromRepository() {
        Medicine expected = medicine(7, "Paracetamol");
        CatalogueService service = new CatalogueService(
                new CatalogueTestRepository(Arrays.asList(expected)));

        assertEquals(expected, service.findById(7));
    }

    @Test
    void findByIdThrowsForUnknownMedicine() {
        CatalogueService service = new CatalogueService(
                new CatalogueTestRepository(new ArrayList<Medicine>()));

        try {
            service.findById(99);
            fail("Expected unknown medicine to be rejected");
        } catch (NotFoundException e) {
            assertTrue(e.getMessage().contains("99"));
        }
    }

    private Medicine medicine(int id, String name) {
        return new Medicine(id, name, "Test", "Tablet", "10mg", false, true);
    }
}

class CatalogueTestRepository implements MedicineRepository {

    private final List<Medicine> medicines;

    CatalogueTestRepository(List<Medicine> medicines) {
        this.medicines = new ArrayList<>(medicines);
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
        return new ArrayList<>(medicines);
    }
}
