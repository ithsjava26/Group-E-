package cli;

import config.AppConfig;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class App {
    public static void main(String[] args) {
        AppConfig config = AppConfig.fromEnvironment(System.getenv());
        Repl repl = new Repl(new BufferedReader(new InputStreamReader(System.in)), System.out);
        repl.register(new HelpCommand(repl.commands()));
        repl.start();
    }
}
