
package medfinder.service;

import java.util.List;

import medfinder.model.Location;
import medfinder.exception.NotFoundException;
import medfinder.exception.ValidationException;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.Pharmacist;
import medfinder.repository.PharmacyRepository;

/**
 * Handles pharmacy registration, updates and administrator verification.
 */
public class PharmacyService {

    private final PharmacyRepository pharmacyRepository;
    private final AuthService authService;
    private final LocalityService localityService;

    /**
     * Creates the pharmacy service with its required dependencies.
     */
    public PharmacyService(
            PharmacyRepository pharmacyRepository,
            AuthService authService,
            LocalityService localityService) {

        if (pharmacyRepository == null
                || authService == null
                || localityService == null) {
            throw new IllegalArgumentException(
                    "PharmacyService dependencies cannot be null.");
        }

        this.pharmacyRepository = pharmacyRepository;
        this.authService = authService;
        this.localityService = localityService;
    }

    /**
     * Registers one pharmacy for the currently logged-in pharmacist.
     */
    public Pharmacy registerPharmacy(
            String name,
            String licenceNumber,
            String district,
            String address) {

        Pharmacist pharmacist = authService.requirePharmacist();

        if (pharmacyRepository.findByOwner(pharmacist.getId()) != null) {
            throw new ValidationException(
                    "You have already registered a pharmacy.");
        }

        if (licenceNumber == null || licenceNumber.trim().isEmpty()) {
            throw new ValidationException(
                    "Licence number cannot be empty.");
        }

        Pharmacy existing =
                pharmacyRepository.findByLicence(licenceNumber);

        if (existing != null) {
            throw new ValidationException(
                    "This pharmacy licence number is already registered.");
        }

        // Validates the district and creates its Location.
        Location location =
                localityService.toLocation(district);

        Pharmacy pharmacy = new Pharmacy(
                pharmacyRepository.nextId(),
                name,
                licenceNumber,
                location,
                address,
                pharmacist.getId());

        pharmacyRepository.save(pharmacy);

        return pharmacy;
    }

    /**
     * Updates the details of the current pharmacist's pharmacy.
     */
    public Pharmacy updatePharmacy(
            String name,
            String licenceNumber,
            String district,
            String address) {

        Pharmacist pharmacist = authService.requirePharmacist();

        Pharmacy pharmacy =
                pharmacyRepository.findByOwner(pharmacist.getId());

        if (pharmacy == null) {
            throw new NotFoundException(
                    "You have not registered a pharmacy.");
        }

        if (licenceNumber == null || licenceNumber.trim().isEmpty()) {
            throw new ValidationException(
                    "Licence number cannot be empty.");
        }

        Pharmacy existing =
                pharmacyRepository.findByLicence(licenceNumber);

        if (existing != null && existing.getId() != pharmacy.getId()) {
            throw new ValidationException(
                    "This pharmacy licence number is already registered.");
        }

        medfinder.model.Location location =
                localityService.toLocation(district);

        pharmacy.changeDetails(
                name, licenceNumber, location, address);

        pharmacyRepository.save(pharmacy);

        return pharmacy;
    }

    /**
     * Resubmits a rejected pharmacy for verification.
     */
    public Pharmacy resubmit() {

        Pharmacist pharmacist = authService.requirePharmacist();

        Pharmacy pharmacy =
                pharmacyRepository.findByOwner(pharmacist.getId());

        if (pharmacy == null) {
            throw new NotFoundException(
                    "You have not registered a pharmacy.");
        }

        pharmacy.resubmit();
        pharmacyRepository.save(pharmacy);

        return pharmacy;
    }

    /**
     * Returns the current pharmacist's pharmacy, or null if none exists.
     */
    public Pharmacy getMyPharmacy() {

        Pharmacist pharmacist = authService.requirePharmacist();

        return pharmacyRepository.findByOwner(pharmacist.getId());
    }

    /**
     * Lists pharmacies waiting for administrator verification.
     */
    public List<Pharmacy> listPending() {

        authService.requireAdministrator();

        return pharmacyRepository.findByStatus(
                PharmacyStatus.PENDING);
    }

    /**
     * Lists verified pharmacies.
     */
    public List<Pharmacy> listVerified() {

        authService.requireAdministrator();

        return pharmacyRepository.findByStatus(
                PharmacyStatus.VERIFIED);
    }

    /**
     * Approves a pending pharmacy.
     */
    public void approve(int pharmacyId) {

        authService.requireAdministrator();

        Pharmacy pharmacy = findPharmacy(pharmacyId);

        pharmacy.approve();
        pharmacyRepository.save(pharmacy);
    }

    /**
     * Rejects a pending pharmacy with a reason.
     */
    public void reject(int pharmacyId, String reason) {

        authService.requireAdministrator();

        Pharmacy pharmacy = findPharmacy(pharmacyId);

        pharmacy.reject(reason);
        pharmacyRepository.save(pharmacy);
    }

    /**
     * Withdraws a verified pharmacy with a reason.
     */
    public void withdraw(int pharmacyId, String reason) {

        authService.requireAdministrator();

        Pharmacy pharmacy = findPharmacy(pharmacyId);

        if (pharmacy.getStatus() != PharmacyStatus.VERIFIED) {
            throw new ValidationException(
                    "Only a verified pharmacy can be withdrawn.");
        }

        pharmacy.reject(reason);
        pharmacyRepository.save(pharmacy);
    }

    /**
     * Finds a pharmacy or throws an exception when it does not exist.
     */
    private Pharmacy findPharmacy(int pharmacyId) {

        Pharmacy pharmacy =
                pharmacyRepository.findById(pharmacyId);

        if (pharmacy == null) {
            throw new NotFoundException(
                    "Pharmacy not found: " + pharmacyId);
        }

        return pharmacy;
    }
}
