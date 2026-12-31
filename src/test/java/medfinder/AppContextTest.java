package medfinder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

import medfinder.config.AppConfig;
import medfinder.console.ConsoleHelper;
import medfinder.model.Role;
import medfinder.model.User;
import medfinder.repository.file.CsvFile;
import medfinder.repository.file.FileUserRepository;
import medfinder.service.AuthService;
import medfinder.service.Session;
import org.junit.jupiter.api.Test;

/** Startup smoke tests using temporary data and scripted console input. */
class AppContextTest {

    @Test
    void buildsStartupAndOpensCustomerMenuWithoutLogin() throws IOException {
        Path dataDirectory = Files.createTempDirectory("medfinder-app-context");
        AppConfig config = config(dataDirectory);
        ConsoleHelper consoleHelper = new ConsoleHelper(
                new Scanner("1\n0\n0\n"));
        AppContext context = new AppContext(config, consoleHelper,
                Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC));

        try {
            assertNotNull(context.startMenu());
            context.startMenu().run();
        } finally {
            consoleHelper.close();
        }

        assertTrueSeedFilesExist(dataDirectory);
    }

    @Test
    void seededAdministratorCredentialsResolveToAdministrator() throws IOException {
        Path dataDirectory = Files.createTempDirectory("medfinder-seed-login");
        ConsoleHelper consoleHelper = new ConsoleHelper(new Scanner("0\n"));
        try {
            new AppContext(config(dataDirectory), consoleHelper,
                    Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC));
        } finally {
            consoleHelper.close();
        }

        FileUserRepository userRepository = new FileUserRepository(
                dataDirectory.resolve("users.csv"), new CsvFile());
        AuthService authService = new AuthService(userRepository, new Session());
        User administrator = authService.login(
                "admin@medfinder.test", "Admin@2026");
        assertEquals(Role.ADMINISTRATOR, administrator.role());
    }

    private AppConfig config(Path dataDirectory) throws IOException {
        Path configDirectory = Files.createTempDirectory("medfinder-config-test");
        Map<String, String> environment = new HashMap<>();
        environment.put("MEDFINDER_DATA_DIRECTORY", dataDirectory.toString());
        return new AppConfig(configDirectory.resolve("missing.properties"), environment);
    }

    private void assertTrueSeedFilesExist(Path dataDirectory) {
        String[] files = {
                "users.csv", "pharmacies.csv", "medicines.csv",
                "stock.csv", "localities.csv"
        };
        for (String file : files) {
            if (!Files.isRegularFile(dataDirectory.resolve(file))) {
                throw new AssertionError("Missing seed file: " + file);
            }
        }
    }
}
