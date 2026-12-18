package cli;

import exception.ImportException;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplTest {

    /** A tiny command whose behaviour is given by the test. */
    private record TestCommand(String name, Function<String, String> action) implements Command {
        @Override
        public String description() {
            return "test command";
        }

        @Override
        public String run(String input) {
            return action.apply(input);
        }
    }

    private static final Command ECHO = new TestCommand("echo", input -> input);

    /** Feeds the given lines to a Repl with the given commands and returns everything it printed. */
    private static String run(String input, Command... commands) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        Repl repl = new Repl(new BufferedReader(new StringReader(input)), output);
        for (Command command : commands) {
            repl.register(command);
        }
        repl.start();
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void unknownCommandPrintsHintWithTheTypedName() {
        String result = run("foo\nexit\n");

        assertTrue(result.contains("Unknown command 'foo'"));
    }

    @Test
    void blankLinesAreIgnored() {
        String result = run("\n   \nexit\n");

        assertEquals("", result);
    }

    @Test
    void exitStopsTheLoop() {
        String result = run("exit\necho should not run\n", ECHO);

        assertFalse(result.contains("should not run"));
    }

    @Test
    void endOfInputStopsTheLoop() {
        String result = run("echo hi\n", ECHO);

        assertTrue(result.contains("hi"));
    }

    @Test
    void argumentsArePassedToTheCommand() {
        String result = run("echo hello world\nexit\n", ECHO);

        assertTrue(result.contains("hello world"));
    }

    @Test
    void leadingSpacesAreIgnored() {
        String result = run("   echo hi\nexit\n", ECHO);

        assertTrue(result.contains("hi"));
    }

    @Test
    void errorFromCommandIsPrintedAndLoopContinues() {
        Command failing = new TestCommand("fail", input -> {
            throw new ImportException("boom");
        });

        String result = run("fail\necho still alive\nexit\n", failing, ECHO);

        assertTrue(result.contains("Error: boom"));
        assertTrue(result.contains("still alive"));
    }

    @Test
    void unexpectedErrorIsPrintedAndLoopContinues() {
        Command crashing = new TestCommand("crash", input -> {
            throw new IllegalArgumentException("bad");
        });

        String result = run("crash\necho still alive\nexit\n", crashing, ECHO);

        assertTrue(result.contains("Unexpected error: bad"));
        assertTrue(result.contains("still alive"));
    }

    @Test
    void helpListsRegisteredCommandsAndExit() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        Repl repl = new Repl(new BufferedReader(new StringReader("help\nexit\n")), output);
        repl.register(ECHO);
        repl.register(new HelpCommand(repl.commands()));

        repl.start();
        String result = bytes.toString(StandardCharsets.UTF_8);

        assertTrue(result.contains("echo"));
        assertTrue(result.contains("help"));
        assertTrue(result.contains("exit"));
    }
}