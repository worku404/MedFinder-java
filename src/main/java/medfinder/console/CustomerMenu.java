package medfinder.console;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import medfinder.model.Medicine;
import medfinder.model.SearchResult;
import medfinder.service.CatalogueService;
import medfinder.service.LocalityService;
import medfinder.service.SearchService;
import medfinder.service.Session;

/** Public customer workflows: search, AI search, catalogue and sub-city choice. */
public final class CustomerMenu extends Menu {

    private final SearchService searchService;
    private final CatalogueService catalogueService;
    private final LocalityService localityService;
    private final Session session;
    private final AiModeMenu aiModeMenu;

    /** Creates the customer menu with public search and display services. */
    public CustomerMenu(SearchService searchService,
            CatalogueService catalogueService, LocalityService localityService,
            Session session, AiModeMenu aiModeMenu,
            ConsoleHelper consoleHelper, boolean debug) {
        super(consoleHelper, debug);
        if (searchService == null || catalogueService == null
                || localityService == null || session == null || aiModeMenu == null) {
            throw new IllegalArgumentException(
                    "Customer menu dependencies must not be null.");
        }
        this.searchService = searchService;
        this.catalogueService = catalogueService;
        this.localityService = localityService;
        this.session = session;
        this.aiModeMenu = aiModeMenu;
    }

    @Override
    protected String title() {
        return "Customer Menu";
    }

    @Override
    protected void showOptions() {
        System.out.println("1. Search by medicine name");
        System.out.println("2. AI mode");
        System.out.println("3. Browse medicine catalogue");
        System.out.println("4. Set sub-city");
        System.out.println("5. Clear sub-city");
        System.out.println("0. Back to start menu");
    }

    @Override
    protected boolean handle(int choice) {
        switch (choice) {
            case 1:
                performSearch(consoleHelper, searchService, session);
                return true;
            case 2:
                aiModeMenu.run();
                return true;
            case 3:
                showCatalogue(consoleHelper, catalogueService);
                return true;
            case 4:
                chooseDistrict(consoleHelper, localityService, session);
                return true;
            case 5:
                session.clearDistrict();
                System.out.println("Sub-city cleared.");
                return true;
            case 0:
                session.clearDistrict();
                return false;
            default:
                System.out.println("Choose one of the listed options.");
                return true;
        }
    }

    /** Runs a normal search and prints its results using the shared result table. */
    static void performSearch(ConsoleHelper consoleHelper,
            SearchService searchService, Session session) {
        String text = consoleHelper.readText("Medicine name: ");
        List<SearchResult> results = searchService.searchByName(
                text, session.district());
        printResults(consoleHelper, results, session.district() != null);
    }

    /** Prints search rows without exposing pharmacy licence numbers. */
    static void printResults(ConsoleHelper consoleHelper,
            List<SearchResult> results, boolean showMatchLevel) {
        if (results == null || results.isEmpty()) {
            System.out.println("No matching medicines were found. Try another name.");
            return;
        }

        String[] headers;
        if (showMatchLevel) {
            headers = new String[] {
                    "Medicine", "Pharmacy", "Sub-city", "Address",
                    "Price (Birr)", "Quantity", "Match", "Freshness"
            };
        } else {
            headers = new String[] {
                    "Medicine", "Pharmacy", "Sub-city", "Address",
                    "Price (Birr)", "Quantity", "Freshness"
            };
        }

        List<String[]> rows = new ArrayList<>();
        for (SearchResult result : results) {
            Medicine medicine = result.getMedicine();
            String medicineText = medicine.getName() + " "
                    + medicine.getStrength() + " (" + medicine.getDosageForm() + ")";
            String quantity = result.getQuantity() == 0
                    ? "Out of stock (0)" : Integer.toString(result.getQuantity());
            String price = String.format(Locale.ROOT, "%.2f", result.getPrice());
            if (showMatchLevel) {
                rows.add(new String[] {
                        medicineText,
                        result.getPharmacy().getName(),
                        result.getPharmacy().getLocation().getDistrict(),
                        result.getPharmacy().getAddress(),
                        price,
                        quantity,
                        result.getMatchLevel() == null
                                ? "" : result.getMatchLevel().label(),
                        result.getFreshness().label()
                });
            } else {
                rows.add(new String[] {
                        medicineText,
                        result.getPharmacy().getName(),
                        result.getPharmacy().getLocation().getDistrict(),
                        result.getPharmacy().getAddress(),
                        price,
                        quantity,
                        result.getFreshness().label()
                });
            }
        }
        consoleHelper.printTable(headers, rows);
    }

    /** Prints the public, unfiltered active medicine catalogue. */
    static void showCatalogue(ConsoleHelper consoleHelper,
            CatalogueService catalogueService) {
        List<Medicine> medicines = catalogueService.listActive();
        if (medicines.isEmpty()) {
            System.out.println("The medicine catalogue is empty.");
            return;
        }

        List<String[]> rows = new ArrayList<>();
        for (Medicine medicine : medicines) {
            rows.add(new String[] {
                    medicine.getName(), medicine.getStrength(),
                    medicine.getDosageForm(), medicine.getCategory(),
                    medicine.isPrescriptionRequired() ? "Yes" : "No"
            });
        }
        consoleHelper.printTable(new String[] {
                "Medicine", "Strength", "Form", "Category", "Prescription"
        }, rows);
    }

    /** Lets the customer choose an official sub-city from a numbered list. */
    static void chooseDistrict(ConsoleHelper consoleHelper,
            LocalityService localityService, Session session) {
        List<String> districts = localityService.districts();
        if (districts.isEmpty()) {
            System.out.println("No sub-cities are configured for this region.");
            return;
        }
        int choice = consoleHelper.chooseFromList(
                "Choose your " + localityService.districtLabel() + ":", districts);
        session.setDistrict(districts.get(choice));
        System.out.println("Sub-city set to " + session.district() + ".");
    }
}
