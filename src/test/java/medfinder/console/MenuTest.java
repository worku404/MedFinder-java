package medfinder.console;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class MenuTest {

    @Test
    void displaysMenuBeforeWaitingForInteractiveInput() throws Exception {
        PipedInputStream input = new PipedInputStream();
        PipedOutputStream inputWriter = new PipedOutputStream(input);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOutput = System.out;
        PrintStream capturedOutput = new PrintStream(
                output, true, StandardCharsets.UTF_8);
        ConsoleHelper consoleHelper = new ConsoleHelper(
                new Scanner(input, StandardCharsets.UTF_8));
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<?> menuRun = null;

        try {
            System.setOut(capturedOutput);
            menuRun = executor.submit(new TestMenu(consoleHelper)::run);

            assertTrue(waitForOutput(output, "Test menu"),
                    "The menu should display before waiting for the first choice.");

            inputWriter.write("0\n".getBytes(StandardCharsets.UTF_8));
            inputWriter.flush();
            menuRun.get(2, TimeUnit.SECONDS);
        } finally {
            inputWriter.close();
            consoleHelper.close();
            executor.shutdownNow();
            executor.awaitTermination(2, TimeUnit.SECONDS);
            System.setOut(originalOutput);
            capturedOutput.close();
        }
    }

    @Test
    void exitsCleanlyWhenInputReachesEndOfFile() {
        ConsoleHelper consoleHelper = new ConsoleHelper(new Scanner(""));
        TestMenu menu = new TestMenu(consoleHelper);

        menu.run();

        assertTrue(consoleHelper.isInputClosed());
        consoleHelper.close();
    }

    private boolean waitForOutput(ByteArrayOutputStream output, String text)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (System.nanoTime() < deadline) {
            if (output.toString(StandardCharsets.UTF_8).contains(text)) {
                return true;
            }
            Thread.sleep(10);
        }
        return output.toString(StandardCharsets.UTF_8).contains(text);
    }

    private static final class TestMenu extends Menu {

        private TestMenu(ConsoleHelper consoleHelper) {
            super(consoleHelper, false);
        }

        @Override
        protected String title() {
            return "Test menu";
        }

        @Override
        protected void showOptions() {
            System.out.println("0. Exit");
        }

        @Override
        protected boolean handle(int choice) {
            return false;
        }
    }
}
