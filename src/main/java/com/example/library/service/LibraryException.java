package com.example.library.service;

/**
 * A business-rule violation. Carries a machine-readable {@link Reason} so the CLI layer
 * decides the exact wording; the service never formats user-facing text.
 */
public final class LibraryException extends RuntimeException {

    public enum Reason {
        NOT_AUTHORIZED,
        BOOK_NOT_REGISTERED,
        BOOK_ALREADY_REGISTERED,
        BOOK_NOT_AVAILABLE,
        BOOK_AVAILABLE,
        ALREADY_BORROWED,
        NOT_BORROWER,
        ALREADY_WAITLISTED
    }

    private final Reason reason;
    private final String title;
    private final int position;

    public LibraryException(Reason reason, String title) {
        this(reason, title, 0);
    }

    public LibraryException(Reason reason, String title, int position) {
        super(reason + ": " + title);
        this.reason = reason;
        this.title = title;
        this.position = position;
    }

    public Reason reason() {
        return reason;
    }

    public String title() {
        return title;
    }

    /** Waitlist position, only meaningful for {@link Reason#ALREADY_WAITLISTED}. */
    public int position() {
        return position;
    }
}
