package medfinder.console;

import medfinder.exception.ValidationException;
import medfinder.model.Role;
import medfinder.model.User;
import medfinder.service.AuthService;

/** Routes anonymous customers, registered users and new pharmacist applicants. */
public final class StartMenu extends Menu {

    private final AuthService authService;
    private final CustomerMenu customerMenu;
    private final PharmacistMenu pharmacistMenu;
    private final AdministratorMenu administratorMenu;

    /** Creates the start menu and its role-specific destinations. */
    public StartMenu(AuthService authService, CustomerMenu customerMenu,
            PharmacistMenu pharmacistMenu, AdministratorMenu administratorMenu,
            ConsoleHelper consoleHelper, boolean debug) {
        super(consoleHelper, debug);
        if (authService == null || customerMenu == null || pharmacistMenu == null
                || administratorMenu == null) {
            throw new IllegalArgumentException(
                    "Start menu dependencies must not be null.");
        }
        this.authService = authService;
        this.customerMenu = customerMenu;
        this.pharmacistMenu = pharmacistMenu;
        this.administratorMenu = administratorMenu;
    }

    @Override
    protected String title() {
        return "MedFinder";
    }

    @Override
    protected void showOptions() {
        System.out.println("1. Find medicines (no login required)");
        System.out.println("2. Login");
        System.out.println("3. Register as a pharmacist");
        System.out.println("0. Exit");
    }

    @Override
    protected boolean handle(int choice) {
        switch (choice) {
            case 1:
                customerMenu.run();
                return true;
            case 2:
                login();
                return true;
            case 3:
                registerPharmacist();
                return true;
            case 0:
                return false;
            default:
                System.out.println("Choose one of the listed options.");
                return true;
        }
    }

    private void login() {
        String email = consoleHelper.readText("Email: ");
        String password = consoleHelper.readText("Password: ");
        User user = authService.login(email, password);

        Menu nextMenu = null;
        switch (user.role()) {
            case PHARMACIST:
                nextMenu = pharmacistMenu;
                break;
            case ADMINISTRATOR:
                nextMenu = administratorMenu;
                break;
            default:
                throw new IllegalStateException("Unknown account role.");
        }

        try {
            nextMenu.run();
        } finally {
            authService.logout();
        }
    }

    private void registerPharmacist() {
        String fullName = consoleHelper.readText("Full name: ");
        String email = consoleHelper.readText("Email: ");
        String password = consoleHelper.readText("Password (at least 8 characters): ");
        String confirmation = consoleHelper.readText("Type the password again: ");
        if (!password.equals(confirmation)) {
            throw new ValidationException("The passwords do not match.");
        }

        User pharmacist = authService.registerPharmacist(
                fullName, email, password);
        System.out.println("Registration complete for "
                + pharmacist.getFullName() + ". You can now log in.");
    }
}
