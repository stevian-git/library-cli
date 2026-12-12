package com.example.library.cli;

import com.example.library.service.Library;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReplTest {

    /**
     * Arrow keys arrive as ESC + prefix + letter. The prefix is "O" in application cursor
     * mode (which JLine enables) and "[" in normal mode (terminals that ignore the switch).
     */
    private static String arrow(String prefix, char direction) {
        return "\u001b" + prefix + direction;
    }

    @Test
    void pipedInputPrintsOnlyCommandOutput() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        InputSource input = new PlainInput(new BufferedReader(new StringReader("login admin\nlist\n")));

        new Repl(new CommandProcessor(new Library()), input, out).run();

        assertEquals("Hello, admin!\nYou have access to library management.\nNo books are registered\n",
                bytes.toString(StandardCharsets.UTF_8).replace(System.lineSeparator(), "\n"));
    }

    @ParameterizedTest(name = "arrow prefix ESC {0}")
    @ValueSource(strings = {"O", "["})
    void leftAndRightArrowsEditTheLineBeingTyped(String prefix) throws IOException {
        // Typo "brrow": move back 4, insert the missing "o", move to the end, finish the line.
        String keys = "brrow" + arrow(prefix, 'D').repeat(4) + "o" + arrow(prefix, 'C').repeat(4) + " 1984\r";
        try (TerminalInput input = terminalInput(keys)) {
            assertEquals("borrow 1984", input.readLine());
        }
    }

    @ParameterizedTest(name = "arrow prefix ESC {0}")
    @ValueSource(strings = {"O", "["})
    void upArrowRecallsPreviousCommand(String prefix) throws IOException {
        try (TerminalInput input = terminalInput("status\r" + arrow(prefix, 'A') + "\r")) {
            assertEquals("status", input.readLine());
            assertEquals("status", input.readLine());
        }
    }

    @Test
    void endOfInputEndsTheSession() throws IOException {
        try (TerminalInput input = terminalInput("")) {
            assertNull(input.readLine());
        }
    }

    private static TerminalInput terminalInput(String keystrokes) throws IOException {
        Terminal terminal = TerminalBuilder.builder()
                .system(false)
                .streams(new ByteArrayInputStream(keystrokes.getBytes(StandardCharsets.UTF_8)), new ByteArrayOutputStream())
                .type("xterm")
                .size(new org.jline.terminal.Size(80, 24))
                .build();
        return new TerminalInput(terminal);
    }
}
