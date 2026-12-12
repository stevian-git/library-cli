package com.example.library.cli;

import java.util.List;

/** The output lines produced by one command, and whether the session should end. */
public record Response(List<String> lines, boolean exit) {

    static Response of(String... lines) {
        return new Response(List.of(lines), false);
    }

    static Response of(List<String> lines) {
        return new Response(List.copyOf(lines), false);
    }

    static Response silent() {
        return new Response(List.of(), false);
    }

    static Response exitSession() {
        return new Response(List.of(), true);
    }
}
