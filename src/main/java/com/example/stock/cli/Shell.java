package com.example.stock.cli;

import com.example.stock.service.BusinessRuleException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.List;

public class Shell {

    private final CommandRegistry registry;
    private final BufferedReader reader;
    private final PrintStream out;
    private final PrintStream err;

    public Shell(CommandRegistry registry, InputStream in, PrintStream out, PrintStream err) {
        this.registry = registry;
        // stdin.encoding is the console's encoding, so letters like ğ, ş and ı arrive correctly
        Charset charset = Charset.forName(System.getProperty("stdin.encoding", "UTF-8"));
        this.reader = new BufferedReader(new InputStreamReader(in, charset));
        this.out = out;
        this.err = err;
    }

    public void run() {
        out.println("Stock control. Type 'help' for commands, 'exit' to quit.");
        while (true) {
            out.print("stock> ");
            out.flush();
            String line;
            try {
                line = reader.readLine();
            } catch (IOException e) {
                err.println("Error: cannot read input");
                break;
            }
            if (line == null) {
                break; // end of input
            }
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.equals("exit") || line.equals("quit")) {
                break;
            }
            handle(line);
        }
    }

    private void handle(String line) {
        try {
            List<String> tokens = Args.tokenize(line);
            if (tokens.isEmpty()) {
                return;
            }
            if (tokens.get(0).equals("help")) {
                out.println(registry.help());
                return;
            }
            String result = registry.execute(tokens);
            if (result != null && !result.isEmpty()) {
                out.println(result);
            }
        } catch (UsageException e) {
            err.println("Usage error: " + e.getMessage());
        } catch (BusinessRuleException | IllegalArgumentException e) {
            err.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            err.println("Unexpected error: " + e);
        }
    }
}