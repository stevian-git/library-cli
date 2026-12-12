package com.example.library.cli;

import com.example.library.service.LibraryException;

/**
 * Every user-facing string lives here. Wording, punctuation and spelling ("wait list" vs
 * "waitlist", missing trailing periods) intentionally match the acceptance script verbatim,
 * because the integration test compares output byte for byte.
 */
final class Messages {

    // --- Taken verbatim from the acceptance script -------------------------------------
    static final String ADMIN_ACCESS = "You have access to library management.";
    static final String NO_BOOKS = "No books are registered";
    static final String NO_BORROWED_BOOKS = "You don't have any books borrowed yet.";
    static final String BORROWED_HEADER = "Your borrowed books:";
    static final String WAITLIST_HEADER = "Your wait lists:";

    // --- Not covered by the script: wording follows the script's "Sorry, ..." style ----
    static final String LOGIN_REQUIRED = "Please login first.";
    static final String LOGOUT_FIRST = "Sorry, please logout first.";
    static final String MISSING_NAME = "Sorry, please specify a user name.";
    static final String MISSING_TITLE = "Sorry, please specify a book title.";

    static final String[] HELP = {
            "Available commands:",
            "  login [name]          Log in (a new name creates an account)",
            "  logout                Log out",
            "  list                  List all books and their status",
            "  add [book_name]       Add a book (admin only)",
            "  borrow [book_name]    Borrow a book",
            "  return [book_name]    Return a borrowed book",
            "  waitlist [book_name]  Join the wait list of a borrowed book",
            "  status                Show your borrowed books and wait lists",
            "  help                  Show this help",
            "  exit                  Quit the application",
            "Book titles containing spaces may be quoted, e.g. borrow \"The Great Gatsby\""
    };

    private Messages() {
    }

    static String hello(String name) {
        return "Hello, " + name + "!";
    }

    static String goodbye(String name) {
        return "Goodbye, " + name + "!";
    }

    static String bookAdded(String title) {
        return "Book \"" + title + "\" has been added to the library.";
    }

    static String listItem(int index, String title, boolean available) {
        return index + ". " + title + " (" + (available ? "available" : "borrowed") + ")";
    }

    static String borrowed(String title) {
        return "You borrowed \"" + title + "\".";
    }

    static String returned(String title) {
        return "You returned \"" + title + "\".";
    }

    static String waitlistJoined(String title, int position) {
        return "You are added to the wait list of \"" + title + "\", your position is " + position + ".";
    }

    static String claimedFromWaitlist(String title) {
        return "You got the book \"" + title + "\" from your waitlist";
    }

    static String numbered(int index, String text) {
        return index + ". " + text;
    }

    static String waitlistItem(int index, String title, int position) {
        return index + ". " + title + " - position " + position;
    }

    static String unknownCommand(String command) {
        return "Sorry, unknown command \"" + command + "\". Type help to see available commands.";
    }

    static String describe(LibraryException e) {
        String title = e.title();
        return switch (e.reason()) {
            case BOOK_NOT_REGISTERED -> "Sorry, \"" + title + "\" is not registered.";
            case BOOK_NOT_AVAILABLE -> "Sorry, \"" + title + "\" is currently not available.";
            case NOT_BORROWER -> "Sorry, you didn't borrow \"" + title + "\"";
            case NOT_AUTHORIZED -> "Sorry, only admin can add books.";
            case BOOK_ALREADY_REGISTERED -> "Sorry, \"" + title + "\" is already registered.";
            case ALREADY_BORROWED -> "Sorry, you already borrowed \"" + title + "\".";
            case BOOK_AVAILABLE -> "Sorry, \"" + title + "\" is available, you can borrow it.";
            case ALREADY_WAITLISTED -> "Sorry, you are already on the wait list of \"" + title
                    + "\", your position is " + e.position() + ".";
        };
    }
}
