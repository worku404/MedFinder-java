
package medfinder.console;

import java.util.List;
import java.util.Scanner;

/**
 * Provides reusable console input and output methods for MedFinder menus.
 * Wraps one Scanner supplied through the constructor.
 */
public class ConsoleHelper implements AutoCloseable {

    private final Scanner scanner;
    private boolean inputClosed;

    /**
     * Creates a ConsoleHelper using the supplied Scanner.
     *
     * @param scanner the Scanner used to read console input
     */
    public ConsoleHelper(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }

        this.scanner = scanner;
    }

    /**
     * Reads an integer and asks again when the input is invalid.
     *
     * @param prompt the message displayed to the user
     * @return the entered integer
     */
    public int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);

            String input = readLine();

            try {
                return Integer.parseInt(input.trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a whole number.");
            }
        }
    }

    /**
     * Reads an integer within the specified inclusive range.
     *
     * @param prompt the message displayed to the user
     * @param min the minimum accepted value
     * @param max the maximum accepted value
     * @return the entered integer
     */
    public int readInt(String prompt, int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException(
                    "Minimum value cannot be greater than maximum value.");
        }

        while (true) {
            int value = readInt(prompt);

            if (value >= min && value <= max) {
                return value;
            }

            System.out.println("Please enter a number between "
                    + min + " and " + max + ".");
        }
    }

    /**
     * Reads text, repeating when blank text is not allowed.
     *
     * @param prompt the message displayed to the user
     * @return the entered text
     */
    public String readText(String prompt) {
        return readText(prompt, false);
    }

    /**
     * Reads text with an option to allow an empty response.
     *
     * @param prompt the message displayed to the user
     * @param optional true if empty text is allowed
     * @return the entered text
     */
    public String readText(String prompt, boolean optional) {
        while (true) {
            System.out.print(prompt);

            String input = readLine().trim();

            if (optional || !input.isEmpty()) {
                return input;
            }

            System.out.println("This field cannot be empty. Please try again.");
        }
    }

    /**
     * Reads a yes/no answer. Accepts yes, y, no, or n.
     *
     * @param prompt the message displayed to the user
     * @return true for yes and false for no
     */
    public boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (yes/no): ");

            String answer = readLine().trim();

            if (answer.equalsIgnoreCase("yes")
                    || answer.equalsIgnoreCase("y")) {
                return true;
            }

            if (answer.equalsIgnoreCase("no")
                    || answer.equalsIgnoreCase("n")) {
                return false;
            }

            System.out.println("Please answer yes or no.");
        }
    }

    /**
     * Displays numbered options and reads a selection.
     *
     * @param prompt the message displayed before the options
     * @param options the available options
     * @return the selected option's zero-based index
     */
    public int chooseFromList(String prompt, List<String> options) {
        if (options == null || options.isEmpty()) {
            throw new IllegalArgumentException(
                    "Options cannot be null or empty.");
        }

        System.out.println(prompt);

        for (int i = 0; i < options.size(); i++) {
            System.out.println((i + 1) + ". " + options.get(i));
        }

        return readInt("Enter your choice: ", 1, options.size()) - 1;
    }

    /**
     * Prints a table with columns aligned to their longest values.
     *
     * @param headers the table column headings
     * @param rows the table data
     */
    public void printTable(String[] headers, List<String[]> rows) {
        if (headers == null || headers.length == 0 || rows == null) {
            throw new IllegalArgumentException(
                    "Headers and rows must not be null, and headers cannot be empty.");
        }

        int[] widths = new int[headers.length];

        for (int i = 0; i < headers.length; i++) {
            if (headers[i] == null) {
                throw new IllegalArgumentException(
                        "Table headers cannot contain null values.");
            }

            widths[i] = headers[i].length();
        }

        for (String[] row : rows) {
            if (row == null || row.length != headers.length) {
                throw new IllegalArgumentException(
                        "Each row must contain exactly one value per header.");
            }

            for (int i = 0; i < row.length; i++) {
                String value = row[i] == null ? "" : row[i];

                if (value.length() > widths[i]) {
                    widths[i] = value.length();
                }
            }
        }

        printTableRow(headers, widths);
        printTableSeparator(widths);

        for (String[] row : rows) {
            printTableRow(row, widths);
        }
    }

    /**
     * Prints one aligned table row.
     *
     * @param values the values in the row
     * @param widths the width of each column
     */
    private void printTableRow(String[] values, int[] widths) {
        for (int i = 0; i < values.length; i++) {
            String value = values[i] == null ? "" : values[i];

            System.out.printf("%-" + widths[i] + "s", value);

            if (i < values.length - 1) {
                System.out.print("  |  ");
            }
        }

        System.out.println();
    }

    /**
     * Prints a separator beneath the table headings.
     *
     * @param widths the width of each column
     */
    private void printTableSeparator(int[] widths) {
        for (int i = 0; i < widths.length; i++) {
            for (int j = 0; j < widths[i]; j++) {
                System.out.print("-");
            }

            if (i < widths.length - 1) {
                System.out.print("--+--");
            }
        }

        System.out.println();
    }

    /**
     * Reads the next input line or reports that no input remains.
     *
     * @return the next input line
     */
    private String readLine() {
        if (!scanner.hasNextLine()) {
            inputClosed = true;
            throw new InputClosedException();
        }

        return scanner.nextLine();
    }

    /** @return true after the input stream has reached end-of-file */
    public boolean isInputClosed() {
        return inputClosed;
    }

    /**
     * Closes the Scanner used by this helper.
     */
    @Override
    public void close() {
        scanner.close();
    }

    /** Signals normal end-of-input so menus can stop without looping. */
    public static final class InputClosedException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        private InputClosedException() {
            super("No more input available.");
        }
    }
}

