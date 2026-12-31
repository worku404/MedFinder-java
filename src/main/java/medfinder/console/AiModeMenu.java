package medfinder.console;

import java.util.ArrayList;
import java.util.List;

import medfinder.ai.AiAssistantService;
import medfinder.ai.AiOutcome;
import medfinder.service.LocalityService;
import medfinder.service.SearchService;
import medfinder.service.Session;

/** Interprets customer requests with AI, then delegates searches to MedFinder. */
public final class AiModeMenu extends Menu {

    private static final String UNSUPPORTED_MESSAGE =
            "AI mode only finds medicines in pharmacies. For questions about "
                    + "doses or treatment, please ask a pharmacist or doctor.";

    private final AiAssistantService aiAssistantService;
    private final SearchService searchService;
    private final LocalityService localityService;
    private final Session session;

    /** Creates AI mode with injected interpretation and search services. */
    public AiModeMenu(AiAssistantService aiAssistantService,
            SearchService searchService, LocalityService localityService,
            Session session, ConsoleHelper consoleHelper, boolean debug) {
        super(consoleHelper, debug);
        if (aiAssistantService == null || searchService == null
                || localityService == null || session == null) {
            throw new IllegalArgumentException(
                    "AI menu dependencies must not be null.");
        }
        this.aiAssistantService = aiAssistantService;
        this.searchService = searchService;
        this.localityService = localityService;
        this.session = session;
    }

    @Override
    protected String title() {
        return "AI Medicine Search";
    }

    @Override
    protected void showOptions() {
        System.out.println("1. Interpret a medicine request");
        System.out.println("0. Back to customer menu");
    }

    @Override
    protected boolean handle(int choice) {
        switch (choice) {
            case 1:
                interpretRequest();
                return true;
            case 0:
                return false;
            default:
                System.out.println("Choose one of the listed options.");
                return true;
        }
    }

    private void interpretRequest() {
        if (!aiAssistantService.isConfigured()) {
            System.out.println("AI mode is not configured.");
            if (consoleHelper.readYesNo(
                    "Would you like to search normally instead?")) {
                CustomerMenu.performSearch(consoleHelper, searchService, session);
            }
            return;
        }

        String typedText = consoleHelper.readText("Describe the medicines you need: ");
        System.out.println("Interpreting your request...");
        AiOutcome outcome = aiAssistantService.interpret(typedText);
        if (outcome.kind() == AiOutcome.Kind.SEARCH) {
            runInterpretedSearch(outcome);
        } else if (outcome.kind() == AiOutcome.Kind.UNSUPPORTED) {
            System.out.println(UNSUPPORTED_MESSAGE);
        } else {
            System.out.println(outcome.notice());
            List<medfinder.model.SearchResult> results = searchService.searchByName(
                    typedText, session.district());
            CustomerMenu.printResults(
                    consoleHelper, results, session.district() != null);
        }
    }

    private void runInterpretedSearch(AiOutcome outcome) {
        System.out.println("Understood medicine names: "
                + joinKeywords(outcome.keywords()));

        String district = session.district();
        if (outcome.subCity() != null) {
            System.out.println("Sub-city mentioned: " + outcome.subCity());
            String matchedDistrict = localityService.matchDistrict(outcome.subCity());
            if (matchedDistrict != null) {
                session.setDistrict(matchedDistrict);
                district = matchedDistrict;
                System.out.println("Using sub-city: " + matchedDistrict);
            } else {
                district = chooseDistrictOrKeepCurrent();
            }
        }

        for (String keyword : outcome.keywords()) {
            System.out.println();
            System.out.println("Results for " + keyword + ":");
            List<medfinder.model.SearchResult> results =
                    searchService.searchByName(keyword, district);
            CustomerMenu.printResults(
                    consoleHelper, results, district != null);
        }
    }

    private String chooseDistrictOrKeepCurrent() {
        List<String> districts = localityService.districts();
        if (districts.isEmpty()) {
            System.out.println("No sub-cities are available; keeping your current location.");
            return session.district();
        }

        List<String> options = new ArrayList<>();
        options.add("Skip and keep current location");
        options.addAll(districts);
        int selected = consoleHelper.chooseFromList(
                "That sub-city was not recognized. Choose one or skip:", options);
        if (selected == 0) {
            return session.district();
        }

        String district = districts.get(selected - 1);
        session.setDistrict(district);
        return district;
    }

    private String joinKeywords(List<String> keywords) {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < keywords.size(); index++) {
            if (index > 0) {
                text.append(", ");
            }
            text.append(keywords.get(index));
        }
        return text.toString();
    }
}
