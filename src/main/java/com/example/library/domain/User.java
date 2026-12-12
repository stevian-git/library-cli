package com.example.library.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A library member. Keeps per-user views (borrowed books, waitlists, unannounced claims) in
 * the order they happened, so status output is chronological. These views are only mutated
 * by {@link Book}, which keeps both sides of the relationship consistent.
 */
public final class User {

    private static final String ADMIN_NAME = "admin";

    private final String name;
    private final Set<Book> borrowed = new LinkedHashSet<>();
    private final Set<Book> waitlisted = new LinkedHashSet<>();
    private final List<Book> unannouncedClaims = new ArrayList<>();

    public User(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public boolean isAdmin() {
        return ADMIN_NAME.equalsIgnoreCase(name);
    }

    public List<Book> borrowedBooks() {
        return List.copyOf(borrowed);
    }

    public List<Book> waitlistedBooks() {
        return List.copyOf(waitlisted);
    }

    /** Returns books assigned from a waitlist since the last call, then forgets them. */
    public List<Book> takeClaimNotifications() {
        List<Book> claims = List.copyOf(unannouncedClaims);
        unannouncedClaims.clear();
        return claims;
    }

    void onBorrowed(Book book) {
        borrowed.add(book);
    }

    void onReturned(Book book) {
        borrowed.remove(book);
    }

    void onWaitlisted(Book book) {
        waitlisted.add(book);
    }

    void onLeftWaitlist(Book book) {
        waitlisted.remove(book);
    }

    void onClaimedFromWaitlist(Book book) {
        unannouncedClaims.add(book);
    }
}
