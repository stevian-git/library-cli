package com.example.library.cli;

import com.example.library.service.Library;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers CLI behaviour that the acceptance script does not exercise. */
class CommandProcessorTest {

    private CommandProcessor cli;

    @BeforeEach
    void setUp() {
        cli = new CommandProcessor(new Library());
    }

    private List<String> run(String line) {
        return cli.execute(line).lines();
    }

    private void seed(String... titles) {
        run("login admin");
        for (String title : titles) {
            run("add \"" + title + "\"");
        }
        run("logout");
    }

    @Test
    void commandsThatNeedAUserRequireLogin() {
        for (String command : List.of("add \"X\"", "borrow \"X\"", "return \"X\"", "waitlist \"X\"", "status", "logout")) {
            assertEquals(List.of("Please login first."), run(command), command);
        }
    }

    @Test
    void listWorksWithoutLogin() {
        assertEquals(List.of("No books are registered"), run("list"));
    }

    @Test
    void loginWhileLoggedInIsRejected() {
        run("login David");
        assertEquals(List.of("Sorry, please logout first."), run("login Emma"));
    }

    @Test
    void missingArgumentsAreReported() {
        assertEquals(List.of("Sorry, please specify a user name."), run("login"));
        run("login David");
        assertEquals(List.of("Sorry, please specify a book title."), run("borrow"));
        assertEquals(List.of("Sorry, please specify a book title."), run("borrow \"\""));
    }

    @Test
    void nonAdminCannotAdd() {
        run("login David");
        assertEquals(List.of("Sorry, only admin can add books."), run("add \"Dune\""));
    }

    @Test
    void duplicateBookIsReported() {
        seed("Dune");
        run("login admin");
        assertEquals(List.of("Sorry, \"Dune\" is already registered."), run("add \"dune\""));
    }

    @Test
    void titlesWorkWithoutQuotesAndAnyCase() {
        seed("The Great Gatsby");
        run("login David");
        assertEquals(List.of("You borrowed \"The Great Gatsby\"."), run("BORROW the great gatsby"));
    }

    @Test
    void waitlistEdgeCasesHaveMessages() {
        seed("1984");
        run("login David");
        assertEquals(List.of("Sorry, \"1984\" is available, you can borrow it."), run("waitlist \"1984\""));
        run("borrow \"1984\"");
        assertEquals(List.of("Sorry, you already borrowed \"1984\"."), run("borrow \"1984\""));
        assertEquals(List.of("Sorry, you already borrowed \"1984\"."), run("waitlist \"1984\""));
        run("logout");
        run("login Emma");
        run("waitlist \"1984\"");
        assertEquals(List.of("Sorry, you are already on the wait list of \"1984\", your position is 1."),
                run("waitlist \"1984\""));
    }

    @Test
    void multipleClaimsAreAllAnnouncedOnceInsteadOfTheGreeting() {
        seed("A", "B");
        run("login David");
        run("borrow A");
        run("borrow B");
        run("logout");
        run("login Emma");
        run("waitlist A");
        run("waitlist B");
        run("logout");
        run("login David");
        run("return A");
        run("return B");
        run("logout");

        assertEquals(List.of(
                "You got the book \"A\" from your waitlist",
                "You got the book \"B\" from your waitlist",
                "Your borrowed books:",
                "1. A",
                "2. B"), run("login Emma"));
        run("logout");
        assertEquals("Hello, Emma!", run("login Emma").get(0));
    }

    @Test
    void adminLoginShowsStatusOnlyWhenThereIsSomething() {
        seed("Dune");
        run("login admin");
        run("borrow Dune");
        run("logout");
        assertEquals(List.of(
                "Hello, admin!",
                "You have access to library management.",
                "Your borrowed books:",
                "1. Dune"), run("login admin"));
    }

    @Test
    void blankLinesAndCommentsProduceNoOutput() {
        assertTrue(run("").isEmpty());
        assertTrue(run("   ").isEmpty());
        assertTrue(run("# ---- section ----").isEmpty());
    }

    @Test
    void unknownCommandIsReported() {
        assertEquals(List.of("Sorry, unknown command \"fly\". Type help to see available commands."), run("fly away"));
    }

    @Test
    void exitEndsTheSession() {
        assertTrue(cli.execute("exit").exit());
    }
}
