
package medfinder.console;

import medfinder.exception.MedFinderException;
import medfinder.exception.ValidationException;

/**
 * Provides the common structure for all MedFinder menus.
 * Uses the Template Method pattern to control the menu loop.
 */
public abstract class Menu {

    protected final ConsoleHelper consoleHelper;

    private final boolean debug;

    /**
     * Creates a menu using the supplied console helper.
     *
     * @param consoleHelper the helper used for console input and output
     * @param debug true to print stack traces for unexpected errors
     */
    protected Menu(ConsoleHelper consoleHelper, boolean debug) {
        if (consoleHelper == null) {
            throw new IllegalArgumentException(
                    "ConsoleHelper cannot be null.");
        }

        this.consoleHelper = consoleHelper;
        this.debug = debug;
    }

    /**
     * Displays and handles the menu until a choice requests exit.
     */
    public final void run() {
        boolean keepRunning;

        do {
            keepRunning = true;

            try {
                System.out.println();
                System.out.println(title());
                showOptions();

                int choice = consoleHelper.readInt("Enter your choice: ");
                keepRunning = handle(choice);

            } catch (ConsoleHelper.InputClosedException e) {
                keepRunning = false;

            } catch (ValidationException e) {
                System.out.println("Please check: " + e.getMessage());

            } catch (MedFinderException e) {
                System.out.println(e.getMessage());

            } catch (RuntimeException e) {
                System.out.println(
                        "Something went wrong, returning to the menu.");

                if (debug) {
                    e.printStackTrace();
                }
            }

        } while (keepRunning && !consoleHelper.isInputClosed());
    }

    /**
     * Returns the title displayed at the top of this menu.
     *
     * @return the menu title
     */
    protected abstract String title();

    /**
     * Displays the options available in this menu.
     */
    protected abstract void showOptions();

    /**
     * Handles the selected option.
     *
     * @param choice the option selected by the user
     * @return true to continue displaying this menu, false to exit
     */
    protected abstract boolean handle(int choice);
}
