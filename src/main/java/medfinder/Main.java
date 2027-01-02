package medfinder;

import java.util.Scanner;

import medfinder.console.ConsoleHelper;
import medfinder.exception.MedFinderException;

/** Starts MedFinder and always closes its console input. */
public final class Main {

    private Main() {
    }

    /** Creates the application context and runs the start menu. */
    public static void main(String[] args) {
        ConsoleHelper consoleHelper = new ConsoleHelper(new Scanner(System.in));
        try {
            AppContext appContext = new AppContext(consoleHelper);
            appContext.startMenu().run();
        } catch (MedFinderException e) {
            System.out.println(e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("MedFinder could not start: " + e.getMessage());
        } finally {
            System.out.println("Goodbye.");
            consoleHelper.close();
        }
    }
}
