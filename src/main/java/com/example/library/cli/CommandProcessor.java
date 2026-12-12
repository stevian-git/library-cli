package com.example.library.cli;

import com.example.library.domain.Book;
import com.example.library.domain.User;
import com.example.library.service.Library;
import com.example.library.service.LibraryException;
import com.example.library.service.WaitlistEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * Translates one line of user input into calls on {@link Library} and renders the result.
 * Holds the session state (who is logged in). Has no I/O, so it is tested directly.
 */
public final class CommandProcessor {

    private final Library library;
    private User currentUser;

    public CommandProcessor(Library library) {
        this.library = library;
    }

    public Response execute(String line) {
        String trimmed = line.strip();
        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            return Response.silent();
        }
        ParsedCommand command = ParsedCommand.parse(trimmed);
        String arg = command.argument();
        try {
            return switch (command.name()) {
                case "login" -> login(arg);
                case "logout" -> logout();
                case "list" -> list();
                case "add" -> withUserAndTitle(arg, this::add);
                case "borrow" -> withUserAndTitle(arg, this::borrow);
                case "return" -> withUserAndTitle(arg, this::returnBook);
                case "waitlist" -> withUserAndTitle(arg, this::waitlist);
                case "status" -> currentUser == null ? Response.of(Messages.LOGIN_REQUIRED) : Response.of(status(currentUser));
                case "help" -> Response.of(Messages.HELP);
                case "exit", "quit" -> Response.exitSession();
                default -> Response.of(Messages.unknownCommand(command.name()));
            };
        } catch (LibraryException e) {
            return Response.of(Messages.describe(e));
        }
    }

    private Response login(String name) {
        if (currentUser != null) {
            return Response.of(Messages.LOGOUT_FIRST);
        }
        if (name.isEmpty()) {
            return Response.of(Messages.MISSING_NAME);
        }
        currentUser = library.login(name);
        List<String> lines = new ArrayList<>();
        List<Book> claims = currentUser.takeClaimNotifications();
        if (claims.isEmpty()) {
            lines.add(Messages.hello(currentUser.name()));
        } else {
            // Per the acceptance script, waitlist notifications replace the greeting.
            claims.forEach(book -> lines.add(Messages.claimedFromWaitlist(book.title())));
        }
        if (currentUser.isAdmin()) {
            lines.add(Messages.ADMIN_ACCESS);
            if (hasActivity(currentUser)) {
                lines.addAll(status(currentUser));
            }
        } else {
            lines.addAll(status(currentUser));
        }
        return Response.of(lines);
    }

    private Response logout() {
        if (currentUser == null) {
            return Response.of(Messages.LOGIN_REQUIRED);
        }
        String name = currentUser.name();
        currentUser = null;
        return Response.of(Messages.goodbye(name));
    }

    private Response list() {
        List<Book> books = library.books();
        if (books.isEmpty()) {
            return Response.of(Messages.NO_BOOKS);
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < books.size(); i++) {
            Book book = books.get(i);
            lines.add(Messages.listItem(i + 1, book.title(), book.isAvailable()));
        }
        return Response.of(lines);
    }

    private Response add(User user, String title) {
        return Response.of(Messages.bookAdded(library.addBook(user, title).title()));
    }

    private Response borrow(User user, String title) {
        return Response.of(Messages.borrowed(library.borrow(user, title).title()));
    }

    private Response returnBook(User user, String title) {
        return Response.of(Messages.returned(library.returnBook(user, title).title()));
    }

    private Response waitlist(User user, String title) {
        WaitlistEntry entry = library.joinWaitlist(user, title);
        return Response.of(Messages.waitlistJoined(entry.book().title(), entry.position()));
    }

    private List<String> status(User user) {
        List<String> lines = new ArrayList<>();
        List<Book> borrowed = user.borrowedBooks();
        if (borrowed.isEmpty()) {
            lines.add(Messages.NO_BORROWED_BOOKS);
        } else {
            lines.add(Messages.BORROWED_HEADER);
            for (int i = 0; i < borrowed.size(); i++) {
                lines.add(Messages.numbered(i + 1, borrowed.get(i).title()));
            }
        }
        List<WaitlistEntry> waitlists = library.waitlistsOf(user);
        if (!waitlists.isEmpty()) {
            lines.add(Messages.WAITLIST_HEADER);
            for (int i = 0; i < waitlists.size(); i++) {
                WaitlistEntry entry = waitlists.get(i);
                lines.add(Messages.waitlistItem(i + 1, entry.book().title(), entry.position()));
            }
        }
        return lines;
    }

    private boolean hasActivity(User user) {
        return !user.borrowedBooks().isEmpty() || !user.waitlistedBooks().isEmpty();
    }

    private Response withUserAndTitle(String title, BiFunction<User, String, Response> action) {
        if (currentUser == null) {
            return Response.of(Messages.LOGIN_REQUIRED);
        }
        if (title.isEmpty()) {
            return Response.of(Messages.MISSING_TITLE);
        }
        return action.apply(currentUser, title);
    }
}
