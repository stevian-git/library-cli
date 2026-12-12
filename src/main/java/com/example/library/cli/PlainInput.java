package com.example.library.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;

/**
 * Reads lines from a plain stream. Used when input is piped (no prompt, so stdout holds only
 * command output) and as a fallback when no interactive terminal can be created.
 */
public final class PlainInput implements InputSource {

    private final BufferedReader in;
    private final PrintStream promptOut;

    /** Reads without printing a prompt. */
    public PlainInput(BufferedReader in) {
        this(in, null);
    }

    /** Reads, printing {@value Repl#PROMPT} to {@code promptOut} before each line. */
    public PlainInput(BufferedReader in, PrintStream promptOut) {
        this.in = in;
        this.promptOut = promptOut;
    }

    @Override
    public String readLine() throws IOException {
        if (promptOut != null) {
            promptOut.print(Repl.PROMPT);
            promptOut.flush();
        }
        return in.readLine();
    }
}
