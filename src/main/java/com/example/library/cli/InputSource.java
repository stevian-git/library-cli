package com.example.library.cli;

import java.io.IOException;

/** Where command lines come from: a plain stream (piped input) or an interactive terminal. */
public interface InputSource extends AutoCloseable {

    /** @return the next line, or {@code null} when input has ended. */
    String readLine() throws IOException;

    @Override
    default void close() throws IOException {
    }
}
