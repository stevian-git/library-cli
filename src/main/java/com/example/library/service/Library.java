package com.example.library.service;

import com.example.library.domain.Book;
import com.example.library.domain.User;
import com.example.library.service.LibraryException.Reason;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Application service holding all in-memory state for one session of the program.
 * Validates business rules and delegates state transitions to the domain objects.
 * Lookups of users and titles are case-insensitive; display uses the original spelling.
 */
public final class Library {

    private final Map<String, Book> books = new LinkedHashMap<>();
    private final Map<String, User> users = new HashMap<>();

    /** Returns the existing account for this name, or registers a new one. */
    public User login(String name) {
        String displayName = name.strip();
        return users.computeIfAbsent(key(displayName), k -> new User(displayName));
    }

    public Book addBook(User actor, String title) {
        if (!actor.isAdmin()) {
            throw new LibraryException(Reason.NOT_AUTHORIZED, title);
        }
        String displayTitle = title.strip();
        Book existing = books.get(key(displayTitle));
        if (existing != null) {
            throw new LibraryException(Reason.BOOK_ALREADY_REGISTERED, existing.title());
        }
        Book book = new Book(displayTitle);
        books.put(key(displayTitle), book);
        return book;
    }

    /** All books in registration order. */
    public List<Book> books() {
        return List.copyOf(books.values());
    }

    public Book borrow(User user, String title) {
        Book book = find(title);
        if (book.isBorrowedBy(user)) {
            throw new LibraryException(Reason.ALREADY_BORROWED, book.title());
        }
        if (!book.isAvailable()) {
            throw new LibraryException(Reason.BOOK_NOT_AVAILABLE, book.title());
        }
        book.lendTo(user);
        return book;
    }

    public Book returnBook(User user, String title) {
        Book book = find(title);
        if (!book.isBorrowedBy(user)) {
            throw new LibraryException(Reason.NOT_BORROWER, book.title());
        }
        book.returnBy(user);
        return book;
    }

    /** @return the book joined and the 1-based position the user was given. */
    public WaitlistEntry joinWaitlist(User user, String title) {
        Book book = find(title);
        if (book.isBorrowedBy(user)) {
            throw new LibraryException(Reason.ALREADY_BORROWED, book.title());
        }
        if (book.isAvailable()) {
            throw new LibraryException(Reason.BOOK_AVAILABLE, book.title());
        }
        int currentPosition = book.waitlistPosition(user);
        if (currentPosition > 0) {
            throw new LibraryException(Reason.ALREADY_WAITLISTED, book.title(), currentPosition);
        }
        return new WaitlistEntry(book, book.addToWaitlist(user));
    }

    /** Waitlists the user is on, in the order they joined, with live positions. */
    public List<WaitlistEntry> waitlistsOf(User user) {
        return user.waitlistedBooks().stream()
                .map(book -> new WaitlistEntry(book, book.waitlistPosition(user)))
                .toList();
    }

    private Book find(String title) {
        Book book = books.get(key(title));
        if (book == null) {
            throw new LibraryException(Reason.BOOK_NOT_REGISTERED, title.strip());
        }
        return book;
    }

    private static String key(String text) {
        return text.strip().toLowerCase(Locale.ROOT);
    }
}
