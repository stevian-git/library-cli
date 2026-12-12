package com.example.library.service;

import com.example.library.domain.Book;
import com.example.library.domain.User;
import com.example.library.service.LibraryException.Reason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryTest {

    private Library library;
    private User admin;
    private User david;
    private User emma;
    private User fiona;

    @BeforeEach
    void setUp() {
        library = new Library();
        admin = library.login("admin");
        david = library.login("David");
        emma = library.login("Emma");
        fiona = library.login("Fiona");
        library.addBook(admin, "1984");
    }

    private static void assertRejected(Reason reason, Runnable action) {
        LibraryException e = assertThrows(LibraryException.class, action::run);
        assertEquals(reason, e.reason());
    }

    @Nested
    class Authentication {

        @Test
        void loginWithNewNameRegistersAccount_andSameNameReturnsSameAccount() {
            User again = library.login("David");
            assertSame(david, again);
        }

        @Test
        void userNamesAreCaseInsensitive_keepingFirstSpelling() {
            User again = library.login("  dAVID ");
            assertSame(david, again);
            assertEquals("David", again.name());
        }

        @Test
        void onlyAdminCanAddBooks() {
            assertRejected(Reason.NOT_AUTHORIZED, () -> library.addBook(david, "Dune"));
            assertEquals(1, library.books().size());
        }

        @Test
        void adminRoleIsCaseInsensitive() {
            Library fresh = new Library();
            fresh.addBook(fresh.login("Admin"), "Dune");
            assertEquals(1, fresh.books().size());
        }
    }

    @Nested
    class Inventory {

        @Test
        void booksAreListedInRegistrationOrder() {
            library.addBook(admin, "The Great Gatsby");
            assertEquals(List.of("1984", "The Great Gatsby"),
                    library.books().stream().map(Book::title).toList());
        }

        @Test
        void duplicateTitleIsRejectedCaseInsensitively() {
            library.addBook(admin, "Dune");
            assertRejected(Reason.BOOK_ALREADY_REGISTERED, () -> library.addBook(admin, "DUNE"));
        }

        @Test
        void borrowAndReturnToggleAvailability() {
            Book book = library.borrow(david, "1984");
            assertFalse(book.isAvailable());
            assertEquals(List.of(book), david.borrowedBooks());

            library.returnBook(david, "1984");
            assertTrue(book.isAvailable());
            assertTrue(david.borrowedBooks().isEmpty());
        }

        @Test
        void titleLookupIsCaseInsensitive() {
            assertEquals("1984", library.borrow(david, " 1984 ").title());
        }

        @Test
        void unregisteredTitlesAreRejected() {
            assertRejected(Reason.BOOK_NOT_REGISTERED, () -> library.borrow(david, "1985"));
            assertRejected(Reason.BOOK_NOT_REGISTERED, () -> library.returnBook(david, "1985"));
            assertRejected(Reason.BOOK_NOT_REGISTERED, () -> library.joinWaitlist(david, "1985"));
        }

        @Test
        void borrowingABorrowedBookIsRejected() {
            library.borrow(david, "1984");
            assertRejected(Reason.BOOK_NOT_AVAILABLE, () -> library.borrow(emma, "1984"));
            assertRejected(Reason.ALREADY_BORROWED, () -> library.borrow(david, "1984"));
        }

        @Test
        void onlyTheBorrowerCanReturn() {
            assertRejected(Reason.NOT_BORROWER, () -> library.returnBook(david, "1984"));
            library.borrow(david, "1984");
            assertRejected(Reason.NOT_BORROWER, () -> library.returnBook(emma, "1984"));
        }
    }

    @Nested
    class Waitlist {

        @Test
        void positionsAreAssignedFirstInFirstOut() {
            library.borrow(david, "1984");
            assertEquals(1, library.joinWaitlist(emma, "1984").position());
            assertEquals(2, library.joinWaitlist(fiona, "1984").position());
        }

        @Test
        void cannotWaitlistAnAvailableBook() {
            assertRejected(Reason.BOOK_AVAILABLE, () -> library.joinWaitlist(emma, "1984"));
        }

        @Test
        void cannotWaitlistOwnBorrowedBook() {
            library.borrow(david, "1984");
            assertRejected(Reason.ALREADY_BORROWED, () -> library.joinWaitlist(david, "1984"));
        }

        @Test
        void cannotJoinTheSameWaitlistTwice() {
            library.borrow(david, "1984");
            library.joinWaitlist(emma, "1984");
            LibraryException e = assertThrows(LibraryException.class, () -> library.joinWaitlist(emma, "1984"));
            assertEquals(Reason.ALREADY_WAITLISTED, e.reason());
            assertEquals(1, e.position());
        }

        @Test
        void returnAssignsBookToFirstInLineAndShiftsTheQueue() {
            library.borrow(david, "1984");
            library.joinWaitlist(emma, "1984");
            library.joinWaitlist(fiona, "1984");

            Book book = library.returnBook(david, "1984");

            assertFalse(book.isAvailable(), "book must not be released to the available pool");
            assertTrue(book.isBorrowedBy(emma));
            assertEquals(List.of(book), emma.borrowedBooks());
            assertTrue(library.waitlistsOf(emma).isEmpty());
            assertEquals(List.of(new WaitlistEntry(book, 1)), library.waitlistsOf(fiona));
        }

        @Test
        void claimNotificationIsDeliveredOnlyOnce() {
            library.borrow(david, "1984");
            library.joinWaitlist(emma, "1984");
            Book book = library.returnBook(david, "1984");

            assertEquals(List.of(book), emma.takeClaimNotifications());
            assertTrue(emma.takeClaimNotifications().isEmpty());
        }

        @Test
        void returnWithEmptyWaitlistReleasesTheBook() {
            library.borrow(david, "1984");
            assertTrue(library.returnBook(david, "1984").isAvailable());
        }
    }
}
