package medfinder.console;

import java.util.ArrayList;
import java.util.List;

import medfinder.model.Pharmacy;
import medfinder.model.User;
import medfinder.service.AuthService;
import medfinder.service.PharmacyService;

/** Administrator workflows for verification, withdrawal and account review. */
public final class AdministratorMenu extends Menu {

    private final PharmacyService pharmacyService;
    private final AuthService authService;

    /** Creates the administrator menu with protected services. */
    public AdministratorMenu(PharmacyService pharmacyService,
            AuthService authService, ConsoleHelper consoleHelper, boolean debug) {
        super(consoleHelper, debug);
        if (pharmacyService == null || authService == null) {
            throw new IllegalArgumentException(
                    "Administrator menu dependencies must not be null.");
        }
        this.pharmacyService = pharmacyService;
        this.authService = authService;
    }

    @Override
    protected String title() {
        return "Administrator Menu";
    }

    @Override
    protected void showOptions() {
        System.out.println("1. Review pending pharmacies");
        System.out.println("2. Withdraw a verified pharmacy");
        System.out.println("3. List user accounts");
        System.out.println("0. Logout");
    }

    @Override
    protected boolean handle(int choice) {
        switch (choice) {
            case 1:
                reviewPending();
                return true;
            case 2:
                withdrawVerified();
                return true;
            case 3:
                listUsers();
                return true;
            case 0:
                return false;
            default:
                System.out.println("Choose one of the listed options.");
                return true;
        }
    }

    private void reviewPending() {
        List<Pharmacy> pending = pharmacyService.listPending();
        if (pending.isEmpty()) {
            System.out.println("There are no pending pharmacies.");
            return;
        }

        List<String> options = pharmacyNames(pending);
        int selected = consoleHelper.chooseFromList(
                "Choose a pending pharmacy to review:", options);
        Pharmacy pharmacy = pending.get(selected);
        showPharmacy(pharmacy);

        int action = consoleHelper.readInt(
                "1. Approve  2. Reject  0. Back: ", 0, 2);
        if (action == 1) {
            pharmacyService.approve(pharmacy.getId());
            System.out.println("Pharmacy approved.");
        } else if (action == 2) {
            String reason = consoleHelper.readText("Reason for rejection: ");
            pharmacyService.reject(pharmacy.getId(), reason);
            System.out.println("Pharmacy rejected.");
        }
    }

    private void withdrawVerified() {
        List<Pharmacy> verified = pharmacyService.listVerified();
        if (verified.isEmpty()) {
            System.out.println("There are no verified pharmacies to withdraw.");
            return;
        }

        int selected = consoleHelper.chooseFromList(
                "Choose a verified pharmacy to withdraw:", pharmacyNames(verified));
        Pharmacy pharmacy = verified.get(selected);
        showPharmacy(pharmacy);
        System.out.println("Withdrawing this pharmacy hides its stock from customer search.");
        if (!consoleHelper.readYesNo("Continue with withdrawal?")) {
            return;
        }

        String reason = consoleHelper.readText("Reason for withdrawal: ");
        pharmacyService.withdraw(pharmacy.getId(), reason);
        System.out.println("Pharmacy withdrawn.");
    }

    private void listUsers() {
        List<User> users = authService.listUsers();
        if (users.isEmpty()) {
            System.out.println("No user accounts were found.");
            return;
        }

        List<String[]> rows = new ArrayList<>();
        for (User user : users) {
            rows.add(new String[] {
                    Integer.toString(user.getId()), user.getFullName(),
                    user.getEmail(), user.role().label()
            });
        }
        consoleHelper.printTable(
                new String[] {"ID", "Name", "Email", "Role"}, rows);
    }

    private List<String> pharmacyNames(List<Pharmacy> pharmacies) {
        List<String> names = new ArrayList<>();
        for (Pharmacy pharmacy : pharmacies) {
            names.add(pharmacy.getName() + " — "
                    + pharmacy.getLocation().getDistrict());
        }
        return names;
    }

    private void showPharmacy(Pharmacy pharmacy) {
        System.out.println("Name: " + pharmacy.getName());
        System.out.println("Licence: " + pharmacy.getLicenceNumber());
        System.out.println("Sub-city: " + pharmacy.getLocation().getDistrict());
        System.out.println("Address: " + pharmacy.getAddress());
        System.out.println("Status: " + pharmacy.getStatus().label());
        if (pharmacy.getRejectionReason() != null) {
            System.out.println("Reason: " + pharmacy.getRejectionReason());
        }
    }
}
