package com.example.library.cli;

import com.example.library.service.Library;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Replays the official acceptance script (copied verbatim from the requirements into
 * src/test/resources/acceptance/library-scenario.txt) and checks the output of every
 * command exactly. Lines starting with "$ " are input; "#" lines are section markers.
 */
class AcceptanceScenarioTest {

    private static final String SCENARIO = "/acceptance/library-scenario.txt";

    private record Step(int lineNumber, String command, List<String> expected) {
    }

    @Test
    void outputMatchesTheAcceptanceScriptExactly() throws IOException {
        List<Step> steps = loadSteps();
        assertFalse(steps.isEmpty(), "scenario must contain commands");

        CommandProcessor cli = new CommandProcessor(new Library());
        for (Step step : steps) {
            assertEquals(String.join("\n", step.expected()),
                    String.join("\n", cli.execute(step.command()).lines()),
                    () -> "Output mismatch for '$ " + step.command() + "' (scenario line " + step.lineNumber() + ")");
        }
    }

    private static List<Step> loadSteps() throws IOException {
        List<Step> steps = new ArrayList<>();
        try (InputStream in = AcceptanceScenarioTest.class.getResourceAsStream(SCENARIO)) {
            assertNotNull(in, "missing " + SCENARIO);
            String[] lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n");
            int commandLine = 0;
            String command = null;
            List<String> expected = new ArrayList<>();
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].stripTrailing();
                if (line.startsWith("$ ")) {
                    if (command != null) {
                        steps.add(new Step(commandLine, command, expected));
                    }
                    command = line.substring(2);
                    commandLine = i + 1;
                    expected = new ArrayList<>();
                } else if (!line.startsWith("#") && !line.isEmpty() && command != null) {
                    expected.add(line);
                }
            }
            if (command != null) {
                steps.add(new Step(commandLine, command, expected));
            }
        }
        return steps;
    }
}
