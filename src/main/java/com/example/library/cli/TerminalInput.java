package com.example.library.cli;

import org.jline.keymap.KeyMap;
import org.jline.reader.Binding;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.Reference;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.io.IOException;

/**
 * Interactive input with line editing (left/right arrows, Home/End, Ctrl+A/E) and in-session
 * history (up/down arrows), backed by JLine. History is kept in memory only, so nothing
 * survives between runs. Ctrl+D and Ctrl+C end the session.
 */
public final class TerminalInput implements InputSource {

    private final Terminal terminal;
    private final LineReader reader;

    public TerminalInput(Terminal terminal) {
        this.terminal = terminal;
        this.reader = LineReaderBuilder.builder()
                .terminal(terminal)
                .appName("library-cli")
                .build();
        bindNormalModeKeys(reader.getKeyMaps().get(LineReader.MAIN));
    }

    /**
     * JLine binds the keys terminfo declares for "application" mode (e.g. ESC O D for left),
     * which xterm-compatible terminals send once JLine enables it. Some terminals ignore that
     * mode and keep sending the normal-mode sequences, so bind those too.
     */
    private static void bindNormalModeKeys(KeyMap<Binding> keys) {
        keys.bind(new Reference(LineReader.BACKWARD_CHAR), "\u001b[D");
        keys.bind(new Reference(LineReader.FORWARD_CHAR), "\u001b[C");
        keys.bind(new Reference(LineReader.UP_LINE_OR_HISTORY), "\u001b[A");
        keys.bind(new Reference(LineReader.DOWN_LINE_OR_HISTORY), "\u001b[B");
        keys.bind(new Reference(LineReader.BEGINNING_OF_LINE), "\u001b[H");
        keys.bind(new Reference(LineReader.END_OF_LINE), "\u001b[F");
    }

    /**
     * Opens the process's terminal. Uses JLine's "exec" provider (stty-based), which needs no
     * native libraries, so it works on any JDK without restricted-access warnings.
     */
    public static TerminalInput openSystemTerminal() throws IOException {
        return new TerminalInput(TerminalBuilder.builder()
                .system(true)
                .provider("exec")
                .build());
    }

    @Override
    public String readLine() {
        try {
            return reader.readLine(Repl.PROMPT);
        } catch (UserInterruptException | EndOfFileException e) {
            return null;
        }
    }

    @Override
    public void close() throws IOException {
        terminal.close();
    }
}
