package cli;

import exception.DocSearchException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Read-eval-print loop: reads a line, runs the matching command and prints the result.
 * Commands are kept in registration order, which is also the order {@code help} shows.
 * A {@link DocSearchException} is printed as an error message, and any other
 * {@link RuntimeException} is caught too, so a failing command never ends the program.
 */
public class Repl {

    private final BufferedReader reader;
    private final PrintStream output;
    private final Map<String, Command> commands = new LinkedHashMap<>();

    /**
     * @param reader where the input lines are read from
     * @param output where results and error messages are printed
     */
    public Repl(BufferedReader reader, PrintStream output) {
        this.reader = reader;
        this.output = output;
    }

    /**
     * Makes a command available under its name.
     *
     * @param command the command to register
     */
    public void register(Command command) {
        commands.put(command.name(), command);
    }

    /**
     * Returns the registered commands in registration order. The collection is a
     * live view, so commands registered later also show up in it.
     *
     * @return the registered commands
     */
    public Collection<Command> commands() {
        return commands.values();
    }

    /**
     * Runs the loop until the user types "exit" or the input ends.
     */
    public void start() {
        for (String line = readLine(); line != null; line = readLine()) {
            if (line.isBlank()) {
                continue;
            }

            String[] parts = line.trim().split("\\s+", 2);
            String name = parts[0];
            String input = parts.length > 1 ? parts[1] : "";

            if (name.equals("exit")) {
                break;
            }

            Command command = commands.get(name);
            if (command == null) {
                output.println("Unknown command '" + name + "', type help");
                continue;
            }

            try {
                output.println(command.run(input));
            } catch (DocSearchException e) {
                output.println("Error: " + e.getMessage());
            } catch (RuntimeException e) {
                output.println("Unexpected error: " + e.getMessage());
            }
        }
    }

    private String readLine() {
        try {
            return reader.readLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}