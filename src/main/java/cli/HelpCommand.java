package cli;

import java.util.Collection;

public class HelpCommand implements Command {
    private final Collection<Command> commands;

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
