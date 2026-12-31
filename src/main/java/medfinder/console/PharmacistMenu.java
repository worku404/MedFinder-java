package medfinder.console;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import medfinder.exception.ValidationException;
import medfinder.logic.FreshnessClassifier;
import medfinder.model.Freshness;
import medfinder.model.Medicine;
import medfinder.model.Pharmacy;
import medfinder.model.PharmacyStatus;
import medfinder.model.StockRecord;
import medfinder.service.CatalogueService;
import medfinder.service.InventoryService;
import medfinder.service.LocalityService;
import medfinder.service.PharmacyService;

/** Pharmacist workflows for pharmacy details, stock and catalogue access. */
public final class PharmacistMenu extends Menu {

    private final PharmacyService pharmacyService;
    private final InventoryService inventoryService;
    private final LocalityService localityService;
    private final CatalogueService catalogueService;
    private final Clock clock;
    private final DateTimeFormatter dateFormatter;

    /** Creates the pharmacist menu with its required services and display time zone. */
    public PharmacistMenu(PharmacyService pharmacyService,
            InventoryService inventoryService, LocalityService localityService,
            CatalogueService catalogueService, ConsoleHelper consoleHelper,
            boolean debug, Clock clock, ZoneId timeZone) {
        super(consoleHelper, debug);
        if (pharmacyService == null || inventoryService == null
                || localityService == null || catalogueService == null
                || clock == null || timeZone == null) {
            throw new IllegalArgumentException(
                    "Pharmacist menu dependencies must not be null.");
        }
        this.pharmacyService = pharmacyService;
        this.inventoryService = inventoryService;
        this.localityService = localityService;
        this.catalogueService = catalogueService;
        this.clock = clock;
        this.dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                .withZone(timeZone);
    }

    @Override
    protected String title() {
        return "Pharmacist Menu";
    }

    @Override
    protected void showOptions() {
        System.out.println("1. View pharmacy status and details");
        System.out.println("2. Register a pharmacy");
        System.out.println("3. Edit pharmacy details");
        System.out.println("4. Resubmit a rejected pharmacy");
        System.out.println("5. List stock");
        System.out.println("6. Add stock");
        System.out.println("7. Edit stock");
        System.out.println("8. Remove stock");
        System.out.println("9. Reconfirm selected stock or all stock");
        System.out.println("10. Browse active medicine catalogue");
        System.out.println("0. Logout");
    }

    @Override
    protected boolean handle(int choice) {
        switch (choice) {
            case 1:
                showMyPharmacy();
                return true;
            case 2:
                registerPharmacy();
                return true;
            case 3:
                editPharmacy();
                return true;
            case 4:
                pharmacyService.resubmit();
                System.out.println("Pharmacy resubmitted for review.");
                return true;
            case 5:
                listStock();
                return true;
            case 6:
                addStock();
                return true;
            case 7:
                editStock();
                return true;
            case 8:
                removeStock();
                return true;
            case 9:
                reconfirmStock();
                return true;
            case 10:
                CustomerMenu.showCatalogue(consoleHelper, catalogueService);
                return true;
            case 0:
                return false;
            default:
                System.out.println("Choose one of the listed options.");
                return true;
        }
    }

    private void showMyPharmacy() {
        Pharmacy pharmacy = pharmacyService.getMyPharmacy();
        if (pharmacy == null) {
            System.out.println("You have not registered a pharmacy.");
            return;
        }

        System.out.println("Name: " + pharmacy.getName());
        System.out.println("Licence: " + pharmacy.getLicenceNumber());
        System.out.println("Sub-city: " + pharmacy.getLocation().getDistrict());
        System.out.println("Address: " + pharmacy.getAddress());
        System.out.println("Status: " + pharmacy.getStatus().label());
        if (pharmacy.getRejectionReason() != null) {
            System.out.println("Reason: " + pharmacy.getRejectionReason());
        }
    }

    private void registerPharmacy() {
        String name = consoleHelper.readText("Pharmacy name: ");
        String licence = consoleHelper.readText("Licence number: ");
        String district = chooseDistrict();
        String address = consoleHelper.readText("Address or landmark: ");
        Pharmacy pharmacy = pharmacyService.registerPharmacy(
                name, licence, district, address);
        System.out.println("Pharmacy registered with status "
                + pharmacy.getStatus().label() + ".");
    }

    private void editPharmacy() {
        Pharmacy pharmacy = pharmacyService.getMyPharmacy();
        if (pharmacy == null) {
            System.out.println("Register a pharmacy before editing it.");
            return;
        }

        String name = optionalValue("Name", pharmacy.getName());
        String licence = optionalValue(
                "Licence number", pharmacy.getLicenceNumber());
        String address = optionalValue("Address", pharmacy.getAddress());
        String district = pharmacy.getLocation().getDistrict();
        if (consoleHelper.readYesNo("Change the sub-city?")) {
            district = chooseDistrict();
        }

        boolean licenceChanged = !normalizeLicence(licence)
                .equals(normalizeLicence(pharmacy.getLicenceNumber()));
        boolean districtChanged = !district.equalsIgnoreCase(
                pharmacy.getLocation().getDistrict());
        if (pharmacy.getStatus() == PharmacyStatus.VERIFIED
                && (licenceChanged || districtChanged)) {
            System.out.println(
                    "Changing the licence or sub-city returns the pharmacy to Pending.");
            if (!consoleHelper.readYesNo("Continue with this edit?")) {
                return;
            }
        }

        Pharmacy updated = pharmacyService.updatePharmacy(
                name, licence, district, address);
        System.out.println("Pharmacy updated. Status: "
                + updated.getStatus().label() + ".");
    }

    private String optionalValue(String label, String currentValue) {
        String value = consoleHelper.readText(
                label + " [press Enter to keep " + currentValue + "]: ", true);
        return value.isEmpty() ? currentValue : value;
    }

    private String chooseDistrict() {
        List<String> districts = localityService.districts();
        if (districts.isEmpty()) {
            throw new ValidationException(
                    "No sub-cities are configured for this region.");
        }
        int selected = consoleHelper.chooseFromList(
                "Choose a " + localityService.districtLabel() + ":", districts);
        return districts.get(selected);
    }

    private void listStock() {
        List<StockRecord> stock = inventoryService.listStock();
        if (stock.isEmpty()) {
            System.out.println("Your pharmacy has no stock records.");
            return;
        }

        Instant now = Instant.now(clock);
        List<String[]> rows = new ArrayList<>();
        for (StockRecord record : stock) {
            Medicine medicine = catalogueService.findById(record.getMedicineId());
            Freshness freshness = FreshnessClassifier.classify(
                    record.getLastConfirmedAt(), now);
            rows.add(new String[] {
                    Integer.toString(medicine.getId()), medicine.getName(),
                    Integer.toString(record.getQuantity()),
                    String.format(java.util.Locale.ROOT, "%.2f", record.getPrice()),
                    dateFormatter.format(record.getLastConfirmedAt()),
                    freshness.label()
            });
        }
        consoleHelper.printTable(new String[] {
                "Medicine ID", "Medicine", "Quantity", "Price (Birr)",
                "Last confirmed", "Freshness"
        }, rows);
    }

    private void addStock() {
        Medicine medicine = chooseActiveMedicine();
        int quantity = consoleHelper.readInt("Quantity: ", 0, Integer.MAX_VALUE);
        double price = readPrice();
        inventoryService.addStock(medicine.getId(), quantity, price);
        System.out.println("Stock added.");
    }

    private void editStock() {
        StockRecord record = chooseStockRecord();
        if (record == null) {
            return;
        }
        int quantity = consoleHelper.readInt("New quantity: ", 0, Integer.MAX_VALUE);
        double price = readPrice();
        inventoryService.editStock(record.getMedicineId(), quantity, price);
        System.out.println("Stock updated and confirmation time refreshed.");
    }

    private void removeStock() {
        StockRecord record = chooseStockRecord();
        if (record == null) {
            return;
        }
        Medicine medicine = catalogueService.findById(record.getMedicineId());
        if (consoleHelper.readYesNo(
                "Remove " + medicine.getName() + " from your stock?")) {
            inventoryService.removeStock(record.getMedicineId());
            System.out.println("Stock record removed.");
        }
    }

    private void reconfirmStock() {
        int choice = consoleHelper.readInt(
                "1. Reconfirm all  2. Reconfirm selected  0. Back: ", 0, 2);
        if (choice == 1) {
            inventoryService.reconfirmAll();
            System.out.println("All stock records reconfirmed.");
        } else if (choice == 2) {
            List<StockRecord> stock = inventoryService.listStock();
            if (stock.isEmpty()) {
                System.out.println("There are no stock records to reconfirm.");
                return;
            }
            listStock();
            List<Integer> medicineIds = readMedicineIds();
            if (medicineIds != null && !medicineIds.isEmpty()) {
                inventoryService.reconfirm(medicineIds);
                System.out.println("Selected stock records reconfirmed.");
            }
        }
    }

    private List<Integer> readMedicineIds() {
        String text = consoleHelper.readText(
                "Medicine IDs separated by commas: ");
        String[] values = text.split(",");
        List<Integer> medicineIds = new ArrayList<>();
        for (String value : values) {
            try {
                medicineIds.add(Integer.parseInt(value.trim()));
            } catch (NumberFormatException e) {
                System.out.println("Enter valid medicine IDs separated by commas.");
                return null;
            }
        }
        return medicineIds;
    }

    private StockRecord chooseStockRecord() {
        List<StockRecord> stock = inventoryService.listStock();
        if (stock.isEmpty()) {
            System.out.println("There are no stock records to change.");
            return null;
        }

        List<String> options = new ArrayList<>();
        for (StockRecord record : stock) {
            Medicine medicine = catalogueService.findById(record.getMedicineId());
            options.add(medicine.getName() + " (ID "
                    + record.getMedicineId() + ")");
        }
        int selected = consoleHelper.chooseFromList(
                "Choose a stock record:", options);
        return stock.get(selected);
    }

    private Medicine chooseActiveMedicine() {
        List<Medicine> medicines = catalogueService.listActive();
        if (medicines.isEmpty()) {
            throw new ValidationException("No active medicines are available.");
        }

        List<String> options = new ArrayList<>();
        for (Medicine medicine : medicines) {
            options.add(medicine.getName() + " " + medicine.getStrength()
                    + " (" + medicine.getDosageForm() + ")");
        }
        int selected = consoleHelper.chooseFromList(
                "Choose a medicine:", options);
        return medicines.get(selected);
    }

    private double readPrice() {
        while (true) {
            String text = consoleHelper.readText("Price in Birr: ");
            try {
                double price = Double.parseDouble(text);
                if (price > 0.0 && !Double.isInfinite(price)
                        && !Double.isNaN(price)) {
                    return price;
                }
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid price greater than zero.");
                continue;
            }
            System.out.println("Enter a valid price greater than zero.");
        }
    }

    private String normalizeLicence(String value) {
        return value.replaceAll("\\s+", "").toLowerCase();
    }
}
