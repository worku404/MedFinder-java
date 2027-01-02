
package medfinder.service;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import medfinder.exception.AuthorizationException;
import medfinder.exception.ValidationException;
import medfinder.model.Administrator;
import medfinder.model.Pharmacist;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.User;
import medfinder.repository.LocalityRepository;
import medfinder.repository.PharmacyRepository;
import medfinder.repository.UserRepository;

public class PharmacyServiceTest {

    private PharmacyServiceTestFakePharmacyRepository pharmacyRepository;
    private PharmacyServiceTestFakeUserRepository userRepository;
    private FakeLocalityRepository localityRepository;
    private Session session;
    private AuthService authService;
    private LocalityService localityService;
    private PharmacyService pharmacyService;

    private Pharmacist pharmacist;
    private Administrator administrator;

    @BeforeEach
    void setUp() {
        pharmacyRepository = new PharmacyServiceTestFakePharmacyRepository();
        userRepository = new PharmacyServiceTestFakeUserRepository();
        localityRepository = new FakeLocalityRepository();

        session = new Session();
        authService = new AuthService(userRepository, session);
        localityService = new LocalityService(
                localityRepository, "Addis Ababa", "Sub-city");

        pharmacyService = new PharmacyService(
                pharmacyRepository, authService, localityService);

        pharmacist = new Pharmacist(
                1, "Test Pharmacist", "pharmacist@test.com", "hash");

        administrator = new Administrator(
                2, "Test Admin", "admin@test.com", "hash");

        userRepository.save(pharmacist);
        userRepository.save(administrator);
    }

    private void loginAsPharmacist() {
        session.setUser(pharmacist);
    }

    private void loginAsAdministrator() {
        session.setUser(administrator);
    }

    private Pharmacy registerTestPharmacy() {
        loginAsPharmacist();

        return pharmacyService.registerPharmacy(
                "Test Pharmacy",
                "LIC-100",
                "Bole",
                "Near Bole Road");
    }

    @Test
    void registerPharmacyCreatesPendingPharmacy() {
        Pharmacy pharmacy = registerTestPharmacy();

        assertNotNull(pharmacy);
        assertEquals(PharmacyStatus.PENDING, pharmacy.getStatus());
        assertEquals(1, pharmacy.getOwnerUserId());
        assertEquals("Test Pharmacy", pharmacy.getName());
    }

    @Test
    void pharmacistCannotRegisterMoreThanOnePharmacy() {
        registerTestPharmacy();

        assertThrows(ValidationException.class, () ->
                pharmacyService.registerPharmacy(
                        "Second Pharmacy", "LIC-200",
                        "Bole", "Another address"));
    }

    @Test
    void duplicateLicenceIsRejectedIgnoringCaseAndSpaces() {
        registerTestPharmacy();

        Pharmacist secondPharmacist = new Pharmacist(
                3, "Second Pharmacist",
                "second@test.com", "hash");

        userRepository.save(secondPharmacist);
        session.setUser(secondPharmacist);

        assertThrows(ValidationException.class, () ->
                pharmacyService.registerPharmacy(
                        "Another Pharmacy",
                        " lic - 100 ",
                        "Bole",
                        "Another address"));
    }

    @Test
    void blankLicenceIsRejected() {
        loginAsPharmacist();

        assertThrows(ValidationException.class, () ->
                pharmacyService.registerPharmacy(
                        "Test Pharmacy", " ",
                        "Bole", "Address"));
    }

    @Test
    void invalidDistrictIsRejected() {
        loginAsPharmacist();

        assertThrows(ValidationException.class, () ->
                pharmacyService.registerPharmacy(
                        "Test Pharmacy", "LIC-200",
                        "Unknown District", "Address"));
    }

    @Test
    void getMyPharmacyReturnsPharmacistsPharmacy() {
        Pharmacy registered = registerTestPharmacy();

        assertEquals(registered, pharmacyService.getMyPharmacy());
    }

    @Test
    void pharmacistCannotListPendingPharmacies() {
        loginAsPharmacist();

        assertThrows(AuthorizationException.class, () ->
                pharmacyService.listPending());
    }

    @Test
    void administratorCanListPendingPharmacies() {
        registerTestPharmacy();
        loginAsAdministrator();

        List<Pharmacy> pending = pharmacyService.listPending();

        assertEquals(1, pending.size());
        assertEquals(PharmacyStatus.PENDING,
                pending.get(0).getStatus());
    }

    @Test
    void administratorCanApprovePharmacy() {
        Pharmacy pharmacy = registerTestPharmacy();
        loginAsAdministrator();

        pharmacyService.approve(pharmacy.getId());

        assertEquals(PharmacyStatus.VERIFIED, pharmacy.getStatus());
    }

    @Test
    void administratorCanRejectPharmacy() {
        Pharmacy pharmacy = registerTestPharmacy();
        loginAsAdministrator();

        pharmacyService.reject(pharmacy.getId(), "Invalid licence");

        assertEquals(PharmacyStatus.REJECTED, pharmacy.getStatus());
        assertEquals("Invalid licence", pharmacy.getRejectionReason());
    }

    @Test
    void pharmacistCanResubmitRejectedPharmacy() {
        Pharmacy pharmacy = registerTestPharmacy();

        loginAsAdministrator();
        pharmacyService.reject(pharmacy.getId(), "Incorrect details");

        loginAsPharmacist();
        pharmacyService.resubmit();

        assertEquals(PharmacyStatus.PENDING, pharmacy.getStatus());
        assertNull(pharmacy.getRejectionReason());
    }

    @Test
    void changingVerifiedPharmacyLicenceReturnsItToPending() {
        Pharmacy pharmacy = registerTestPharmacy();

        loginAsAdministrator();
        pharmacyService.approve(pharmacy.getId());

        loginAsPharmacist();
        pharmacyService.updatePharmacy(
                "Test Pharmacy", "LIC-101",
                "Bole", "Near Bole Road");

        assertEquals(PharmacyStatus.PENDING, pharmacy.getStatus());
    }

    @Test
    void changingOnlyNameKeepsPharmacyVerified() {
        Pharmacy pharmacy = registerTestPharmacy();

        loginAsAdministrator();
        pharmacyService.approve(pharmacy.getId());

        loginAsPharmacist();
        pharmacyService.updatePharmacy(
                "Updated Pharmacy", "LIC-100",
                "Bole", "Near Bole Road");

        assertEquals(PharmacyStatus.VERIFIED, pharmacy.getStatus());
    }

    @Test
    void administratorCanWithdrawVerifiedPharmacy() {
        Pharmacy pharmacy = registerTestPharmacy();

        loginAsAdministrator();
        pharmacyService.approve(pharmacy.getId());

        pharmacyService.withdraw(pharmacy.getId(), "Pharmacy closed");

        assertEquals(PharmacyStatus.REJECTED, pharmacy.getStatus());
        assertEquals("Pharmacy closed", pharmacy.getRejectionReason());
    }

    @Test
    void cannotWithdrawPendingPharmacy() {
        Pharmacy pharmacy = registerTestPharmacy();
        loginAsAdministrator();

        assertThrows(ValidationException.class, () ->
                pharmacyService.withdraw(
                        pharmacy.getId(), "Pharmacy closed"));
    }

    @Test
    void approvingUnknownPharmacyThrowsNotFoundException() {
        loginAsAdministrator();

        assertThrows(
                medfinder.exception.NotFoundException.class,
                () -> pharmacyService.approve(999));
    }
}

/* Test repository implementations */

class PharmacyServiceTestFakePharmacyRepository implements PharmacyRepository {

    private final List<Pharmacy> pharmacies = new ArrayList<>();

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
        if (licenceNumber == null) {
            return null;
        }

        String normalized = normalize(licenceNumber);

        for (Pharmacy pharmacy : pharmacies) {
            if (normalize(pharmacy.getLicenceNumber()).equals(normalized)) {
                return pharmacy;
            }
        }
        return null;
    }

    public List<Pharmacy> findByStatus(PharmacyStatus status) {
        List<Pharmacy> result = new ArrayList<>();

        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getStatus() == status) {
                result.add(pharmacy);
            }
        }
        return result;
    }

    public void save(Pharmacy pharmacy) {
        for (int i = 0; i < pharmacies.size(); i++) {
            if (pharmacies.get(i).getId() == pharmacy.getId()) {
                pharmacies.set(i, pharmacy);
                return;
            }
        }
        pharmacies.add(pharmacy);
    }

    public int nextId() {
        int largest = 0;

        for (Pharmacy pharmacy : pharmacies) {
            if (pharmacy.getId() > largest) {
                largest = pharmacy.getId();
            }
        }
        return largest + 1;
    }

    private String normalize(String value) {
        return value.replaceAll("\\s+", "").toLowerCase();
    }
}

class PharmacyServiceTestFakeUserRepository implements UserRepository {

    private final List<User> users = new ArrayList<>();

    public User findById(int id) {
        for (User user : users) {
            if (user.getId() == id) {
                return user;
            }
        }
        return null;
    }

    public User findByEmail(String email) {
        for (User user : users) {
            if (user.getEmail().equalsIgnoreCase(email.trim())) {
                return user;
            }
        }
        return null;
    }

    public List<User> findAll() {
        return new ArrayList<>(users);
    }

    public void save(User user) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getId() == user.getId()) {
                users.set(i, user);
                return;
            }
        }
        users.add(user);
    }

    public int nextId() {
        int largest = 0;

        for (User user : users) {
            if (user.getId() > largest) {
                largest = user.getId();
            }
        }
        return largest + 1;
    }
}

class FakeLocalityRepository implements LocalityRepository {

    public List<String> findDistricts(String region) {
        List<String> districts = new ArrayList<>();
        districts.add("Bole");
        districts.add("Yeka");
        districts.add("Kirkos");
        return districts;
    }

    public boolean exists(String region, String district) {
        for (String available : findDistricts(region)) {
            if (available.equalsIgnoreCase(district.trim())) {
                return true;
            }
        }
        return false;
    }
}

