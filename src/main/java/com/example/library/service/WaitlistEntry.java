package com.example.library.service;

import com.example.library.domain.Book;

/** A user's current place in a book's waitlist (position is 1-based). */
public record WaitlistEntry(Book book, int position) {
}
