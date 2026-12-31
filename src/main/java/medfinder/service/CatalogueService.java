package medfinder.service;

import java.util.ArrayList;
import java.util.List;

import medfinder.exception.NotFoundException;
import medfinder.model.Medicine;
import medfinder.repository.MedicineRepository;

/** Provides the active medicine catalogue to public and pharmacist workflows. */
public class CatalogueService {

    private final MedicineRepository medicineRepository;

    /** Creates the catalogue service with its read-only repository. */
    public CatalogueService(MedicineRepository medicineRepository) {
        if (medicineRepository == null) {
            throw new IllegalArgumentException(
                    "MedicineRepository must not be null.");
        }
        this.medicineRepository = medicineRepository;
    }

    /**
     * Returns active medicines sorted by name.
     *
     * @return a new sorted list; never null
     */
    public List<Medicine> listActive() {
        List<Medicine> medicines = medicineRepository.findActive();
        if (medicines == null) {
            return new ArrayList<>();
        }

        List<Medicine> sortedMedicines = new ArrayList<>(medicines);
        sortByName(sortedMedicines);
        return sortedMedicines;
    }

    /**
     * Finds a medicine by id.
     *
     * @param id the medicine id
     * @return the matching medicine
     * @throws NotFoundException if no medicine has the id
     */
    public Medicine findById(int id) {
        Medicine medicine = medicineRepository.findById(id);
        if (medicine == null) {
            throw new NotFoundException("Medicine not found: " + id);
        }
        return medicine;
    }

    private void sortByName(List<Medicine> medicines) {
        for (int i = 1; i < medicines.size(); i++) {
            Medicine current = medicines.get(i);
            int position = i - 1;

            while (position >= 0
                    && medicines.get(position).getName()
                            .compareToIgnoreCase(current.getName()) > 0) {
                medicines.set(position + 1, medicines.get(position));
                position--;
            }
            medicines.set(position + 1, current);
        }
    }
}
