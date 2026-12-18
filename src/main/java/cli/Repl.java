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
 */
public class Repl {

    private final BufferedReader reader;
    private final PrintStream output;
    private final Map<String, Command> commands = new LinkedHashMap<>();

    public Repl(BufferedReader reader, PrintStream output) {
        this.reader = reader;
        this.output = output;
    }

    /**
     * Makes a command available under its name.
     */
    public void register(Command command) {
        commands.put(command.name(), command);
    }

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