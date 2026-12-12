package com.example.library;

import com.example.library.cli.CommandProcessor;
import com.example.library.cli.InputSource;
import com.example.library.cli.PlainInput;
import com.example.library.cli.Repl;
import com.example.library.cli.TerminalInput;
import com.example.library.service.Library;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Entry point. Every run starts with an empty in-memory {@link Library}, so no data survives
 * between executions of start.sh.
 *
 * <p>start.sh passes {@code -Dlibrary.interactive=true} when stdin and stdout are terminals.
 * Interactive sessions get line editing and a prompt. Piped sessions read plain lines and
 * print nothing but command output.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), false, StandardCharsets.UTF_8);
        try (InputSource input = openInput(out)) {
            new Repl(new CommandProcessor(new Library()), input, out).run();
        }
        out.flush();
    }

    private static InputSource openInput(PrintStream out) {
        BufferedReader stdin = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        if (!Boolean.getBoolean("library.interactive")) {
            return new PlainInput(stdin);
        }
        try {
            return TerminalInput.openSystemTerminal();
        } catch (IOException | RuntimeException e) {
            // No usable terminal: still interactive, just without line editing.
            return new PlainInput(stdin, out);
        }
    }
}
