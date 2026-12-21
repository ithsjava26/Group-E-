package cli;

import java.util.Collection;
/**
 * Lists every registered command with its description, followed by the
 * built-in {@code exit} line. Reads from the live command collection of the
 * {@link Repl}, so commands registered later are included too.
 */
public class HelpCommand implements Command {
    private final Collection<Command> commands;

    /**
     * @param commands the commands to list, normally {@link Repl#commands()}
     */
    public HelpCommand(Collection<Command> commands) {
        this.commands = commands;
    }

    @Override
    public String name() {
        return "help";
    }

    @Override
    public String description() {
        return "Show list of commands";
    }

    @Override
    public String run(String input) {
        StringBuilder sb = new StringBuilder();
        sb.append("Commands:\n");
        for (Command command : commands) {
            sb.append("  " + command.name() + ": " + command.description() + "\n");
        }
        sb.append("  exit: Quit the program\n");
        return sb.toString();
    }
}
