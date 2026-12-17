package cli;

/**
 * A command that can be typed in the CLI, such as "help" or "search".
 */
public interface Command {

    /**
     * The word that triggers the command, for example "search".
     */
    String name();

    /**
     * A short description shown by the help command.
     */
    String description();

    /**
     * Runs the command.
     *
     * @param input everything typed after the command name, or an empty string
     * @return the text to print to the user
     */
    String run(String input);
}