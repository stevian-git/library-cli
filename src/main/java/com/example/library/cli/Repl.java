package com.example.library.cli;

import java.io.IOException;
import java.io.PrintStream;

/** Read-eval-print loop: reads a line, runs it, prints the output, until EOF or exit. */
public final class Repl {

    static final String PROMPT = "$ ";

    private final CommandProcessor processor;
    private final InputSource input;
    private final PrintStream out;

    public Repl(CommandProcessor processor, InputSource input, PrintStream out) {
        this.processor = processor;
        this.input = input;
        this.out = out;
    }

    public void run() throws IOException {
        String line;
        while ((line = input.readLine()) != null) {
            Response response = processor.execute(line);
            response.lines().forEach(out::println);
            out.flush();
            if (response.exit()) {
                return;
            }
        }
    }
}
