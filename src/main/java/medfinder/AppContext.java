package medfinder;

import java.time.Clock;

import medfinder.ai.AiAssistantService;
import medfinder.ai.AiResponseParser;
import medfinder.ai.HttpLlmClient;
import medfinder.ai.PromptBuilder;
import medfinder.config.AppConfig;
import medfinder.console.AdministratorMenu;
import medfinder.console.AiModeMenu;
import medfinder.console.ConsoleHelper;
import medfinder.console.CustomerMenu;
import medfinder.console.PharmacistMenu;
import medfinder.console.StartMenu;
import medfinder.repository.file.CsvFile;
import medfinder.repository.file.FileLocalityRepository;
import medfinder.repository.file.FileMedicineRepository;
import medfinder.repository.file.FilePharmacyRepository;
import medfinder.repository.file.FileStockRepository;
import medfinder.repository.file.FileUserRepository;
import medfinder.repository.file.SeedDataCopier;
import medfinder.service.AuthService;
import medfinder.service.CatalogueService;
import medfinder.service.InventoryService;
import medfinder.service.LocalityService;
import medfinder.service.PharmacyService;
import medfinder.service.SearchService;
import medfinder.service.Session;

/** Builds the application's repositories, services and menus once at startup. */
public final class AppContext {

    private final ConsoleHelper consoleHelper;
    private final StartMenu startMenu;

    /** Creates the application with the standard configuration and UTC clock. */
    public AppContext(ConsoleHelper consoleHelper) {
        this(new AppConfig(), consoleHelper, Clock.systemUTC());
    }

    /** Creates the application from injectable configuration, console and clock. */
    public AppContext(AppConfig config, ConsoleHelper consoleHelper, Clock clock) {
        if (config == null || consoleHelper == null || clock == null) {
            throw new IllegalArgumentException(
                    "Application configuration, console and clock are required.");
        }
        this.consoleHelper = consoleHelper;

        SeedDataCopier seedDataCopier = new SeedDataCopier(
                config.dataDirectory(), clock);
        seedDataCopier.copyMissing();

        CsvFile csvFile = new CsvFile();
        FileUserRepository userRepository = new FileUserRepository(
                config.dataDirectory().resolve("users.csv"), csvFile);
        FilePharmacyRepository pharmacyRepository = new FilePharmacyRepository(
                config.dataDirectory().resolve("pharmacies.csv"), csvFile);
        FileStockRepository stockRepository = new FileStockRepository(
                config.dataDirectory().resolve("stock.csv"), csvFile);
        FileMedicineRepository medicineRepository = new FileMedicineRepository(
                config.dataDirectory().resolve("medicines.csv"), csvFile);
        FileLocalityRepository localityRepository = new FileLocalityRepository(
                config.dataDirectory().resolve("localities.csv"), csvFile);

        Session session = new Session();
        AuthService authService = new AuthService(userRepository, session);
        LocalityService localityService = new LocalityService(
                localityRepository, config.activeRegion(), config.districtLabel());
        CatalogueService catalogueService = new CatalogueService(medicineRepository);
        PharmacyService pharmacyService = new PharmacyService(
                pharmacyRepository, authService, localityService);
        InventoryService inventoryService = new InventoryService(
                stockRepository, pharmacyRepository, medicineRepository,
                authService, clock);
        SearchService searchService = new SearchService(
                medicineRepository, stockRepository, pharmacyRepository,
                clock, config.activeRegion());

        AiAssistantService aiAssistantService = new AiAssistantService(
                config, new PromptBuilder(), new HttpLlmClient(config),
                new AiResponseParser());
        AiModeMenu aiModeMenu = new AiModeMenu(
                aiAssistantService, searchService, localityService,
                session, consoleHelper, config.debug());
        CustomerMenu customerMenu = new CustomerMenu(
                searchService, catalogueService, localityService, session,
                aiModeMenu, consoleHelper, config.debug());
        PharmacistMenu pharmacistMenu = new PharmacistMenu(
                pharmacyService, inventoryService, localityService,
                catalogueService, consoleHelper, config.debug(), clock,
                config.timeZone());
        AdministratorMenu administratorMenu = new AdministratorMenu(
                pharmacyService, authService, consoleHelper, config.debug());
        this.startMenu = new StartMenu(authService, customerMenu,
                pharmacistMenu, administratorMenu, consoleHelper, config.debug());
    }

    /** @return the shared console helper for shutdown */
    public ConsoleHelper consoleHelper() {
        return consoleHelper;
    }

    /** @return the fully wired start menu */
    public StartMenu startMenu() {
        return startMenu;
    }

}
