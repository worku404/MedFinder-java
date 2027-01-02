package medfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import medfinder.exception.ValidationException;
import medfinder.model.Location;
import medfinder.repository.LocalityRepository;
import org.junit.jupiter.api.Test;

/** Local tests for locality listing, validation and fuzzy matching. */
class LocalityServiceTest {

    @Test
    void districtsAreSortedAndUseConfiguredRegion() {
        LocalityService service = service();

        assertEquals("Addis Ababa", service.activeRegion());
        assertEquals("Sub-city", service.districtLabel());
        assertEquals(Arrays.asList("Bole", "Kirkos", "Yeka"), service.districts());
    }

    @Test
    void toLocationReturnsOfficialSpelling() {
        LocalityService service = service();
        Location location = service.toLocation("  bOLE  ");

        assertEquals("Addis Ababa", location.getRegion());
        assertEquals("Bole", location.getDistrict());
    }

    @Test
    void toLocationRejectsUnknownDistrict() {
        try {
            service().toLocation("Unknown Place");
            fail("Expected unknown district to be rejected");
        } catch (ValidationException e) {
            assertTrue(e.getMessage().contains("Unknown"));
        }
    }

    @Test
    void matchDistrictFindsExactAndSimilarSpellings() {
        LocalityService service = service();

        assertEquals("Bole", service.matchDistrict("bole"));
        assertEquals("Bole", service.matchDistrict("Bolle"));
        assertNull(service.matchDistrict("faraway"));
        assertNull(service.matchDistrict("  "));
    }

    private LocalityService service() {
        List<String> districts = Arrays.asList("Yeka", "Bole", "Kirkos");
        return new LocalityService(
                new LocalityTestRepository(districts), "Addis Ababa", "Sub-city");
    }
}

class LocalityTestRepository implements LocalityRepository {

    private final List<String> districts;

    LocalityTestRepository(List<String> districts) {
        this.districts = new ArrayList<>(districts);
    }

    @Override
    public List<String> findDistricts(String region) {
        if (!"Addis Ababa".equalsIgnoreCase(region)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(districts);
    }

    @Override
    public boolean exists(String region, String district) {
        for (String savedDistrict : districts) {
            if (savedDistrict.equalsIgnoreCase(district)) {
                return "Addis Ababa".equalsIgnoreCase(region);
            }
        }
        return false;
    }
}
