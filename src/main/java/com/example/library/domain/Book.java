package com.example.library.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A single physical copy of a title. Owns its loan state and its FIFO waitlist, so the
 * invariants "a book has at most one borrower" and "a book with a waitlist is never
 * released to the available pool" are enforced in one place.
 */
public final class Book {

    private final String title;
    private final List<User> waitlist = new ArrayList<>();
    private User borrower;

    public Book(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    public boolean isAvailable() {
        return borrower == null;
    }

    public boolean isBorrowedBy(User user) {
        return borrower == user;
    }

    /** @return the 1-based waitlist position of the user, or 0 when the user is not waiting. */
    public int waitlistPosition(User user) {
        return waitlist.indexOf(user) + 1;
    }

    public void lendTo(User user) {
        if (!isAvailable()) {
            throw new IllegalStateException("Book is not available: " + title);
        }
        assignTo(user);
    }

    /**
     * Returns the book. If someone is waiting, the book is handed straight to the first user
     * in line (pre-emptive assignment) and the remaining positions move up.
     *
     * @return the user the book was reassigned to, if any.
     */
    public Optional<User> returnBy(User user) {
        if (!isBorrowedBy(user)) {
            throw new IllegalStateException(user.name() + " did not borrow " + title);
        }
        user.onReturned(this);
        borrower = null;
        if (waitlist.isEmpty()) {
            return Optional.empty();
        }
        User next = waitlist.remove(0);
        next.onLeftWaitlist(this);
        assignTo(next);
        next.onClaimedFromWaitlist(this);
        return Optional.of(next);
    }

    /** @return the 1-based position the user was given. */
    public int addToWaitlist(User user) {
        if (isAvailable() || isBorrowedBy(user) || waitlist.contains(user)) {
            throw new IllegalStateException(user.name() + " cannot join the waitlist of " + title);
        }
        waitlist.add(user);
        user.onWaitlisted(this);
        return waitlist.size();
    }

    private void assignTo(User user) {
        borrower = user;
        user.onBorrowed(this);
    }
}
