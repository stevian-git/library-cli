# Library CLI

An interactive command-line application that simulates a small library: users log in, borrow and
return books, and queue on a FIFO waitlist for books that are already borrowed. The admin user
manages the book stock.

The original assignment (functional requirements, business rules and the acceptance script) is
kept, reformatted but with its wording unchanged, in [`docs/REQUIREMENTS.md`](docs/REQUIREMENTS.md).

## Quick start

Requirements: a JDK 17 or newer (`java` on the `PATH`) and internet access for the first build.
Maven does not need to be installed, because the bundled Maven Wrapper (`./mvnw`) downloads it.

```bash
./start.sh
```

```text
$ login admin
Hello, admin!
You have access to library management.
$ add "The Great Gatsby"
Book "The Great Gatsby" has been added to the library.
$ list
1. The Great Gatsby (available)
```

| Command                | Description                                                        |
|------------------------|--------------------------------------------------------------------|
| `login [name]`         | Log in. A name that does not exist yet creates a new account.     |
| `logout`               | Log out and return to the unauthenticated prompt.                  |
| `list`                 | List all books with their status (`available` / `borrowed`).       |
| `add [book_name]`      | Add a book to the stock (admin only).                              |
| `borrow [book_name]`   | Borrow an available book.                                          |
| `return [book_name]`   | Return a borrowed book (given to the first user on its waitlist).  |
| `waitlist [book_name]` | Join the waitlist of a book that someone else has borrowed.        |
| `status`               | Show your borrowed books and your waitlist positions.              |
| `help` / `exit`        | Show the command list / quit (end of input also quits).            |

Interactive sessions support line editing: ←/→ to move the cursor, Home/End (or Ctrl+A/Ctrl+E),
and ↑/↓ to recall earlier commands. Ctrl+D or Ctrl+C quits.

## Project structure

```text
.
├── start.sh                         # Builds quietly, then starts a fresh session
├── mvnw, mvnw.cmd, .mvn/            # Maven Wrapper (pins Maven 3.9.9)
├── pom.xml                          # Java 17, JLine (bundled into the jar), JUnit 5 for tests
├── docs/REQUIREMENTS.md             # Original assignment, verbatim
├── scripts/e2e-test.sh              # End-to-end test that drives ./start.sh
└── src
    ├── main/java/com/example/library
    │   ├── Main.java                # Entry point: wires Library → CommandProcessor → Repl
    │   ├── cli/                     # Presentation layer (all text and I/O)
    │   │   ├── Repl.java            # Read-eval-print loop
    │   │   ├── InputSource.java     # Where lines come from:
    │   │   ├── TerminalInput.java   #   interactive terminal, with line editing and history (JLine)
    │   │   ├── PlainInput.java      #   piped stdin, no prompt (also the fallback)
    │   │   ├── CommandProcessor.java# One input line → service call → output lines; holds the session
    │   │   ├── ParsedCommand.java   # Splits a line into command + argument, strips quotes
    │   │   ├── Messages.java        # Every user-facing string, in one place
    │   │   └── Response.java        # Output lines + "end session" flag
    │   ├── service/                 # Application layer (business rules)
    │   │   ├── Library.java         # In-memory state, validation, use cases
    │   │   ├── LibraryException.java# Rule violation with a machine-readable Reason
    │   │   └── WaitlistEntry.java   # (book, position) view
    │   └── domain/                  # Domain model (state transitions and invariants)
    │       ├── Book.java            # Loan state + FIFO waitlist, pre-emptive hand-over
    │       └── User.java            # Borrowed books, waitlists, pending claim notifications
    └── test
        ├── java/com/example/library
        │   ├── service/LibraryTest.java              # Business rules (unit)
        │   ├── cli/CommandProcessorTest.java         # Messages and edge cases outside the script
        │   ├── cli/ReplTest.java                     # Piped output, arrow-key editing, history
        │   └── cli/AcceptanceScenarioTest.java       # Replays the acceptance script
        └── resources/acceptance/library-scenario.txt # Acceptance script, verbatim
```

## Design decisions

1. **Layered design: `cli` → `service` → `domain`.** Dependencies point inward only. The domain
   and service layers never print or format text. The CLI layer never makes business decisions.
   This keeps the rules testable without I/O, and lets the output text change without
   touching the rules.

2. **The domain objects enforce the invariants.** `Book` owns its borrower and its waitlist, and
   it is the only place that changes them. It also updates the `User` side of each relationship,
   so "a book has at most one borrower" and "a book with a waitlist is never released to the
   available pool" are each guaranteed in one place. `User` mutators are package-private, so no
   other code can break that consistency.

3. **Waitlist positions are computed, not stored.** A position is the user's index in the
   book's queue. When the queue shifts, every remaining user moves up automatically, with no
   bookkeeping to keep in sync.

4. **Pre-emptive assignment hands the book over immediately.** On `return`, the first waiting
   user becomes the borrower right away, so `list` shows the book as `borrowed`, as the script
   requires. The user receives a one-time "You got the book ..." notification at their next
   login. This keeps the status a simple available/borrowed pair, instead of adding a third
   "reserved" state.

5. **Errors are typed, wording is centralised.** The service throws a `LibraryException` with a
   `Reason` enum. `Messages` maps each reason to text with an exhaustive `switch`, so a new
   reason without a message is a compile error. Every string lives in `Messages`, so it is the
   single place to check against the acceptance script.

6. **stdout carries only application output.** The integration test compares stdout with the
   script, so:
   - `start.sh` sends Maven's build output to stderr (`--quiet`, colors off).
   - On the first interactive run (no jar built yet), `start.sh` prints a one-line "Building…"
     notice to stderr, because downloading dependencies can take a minute. Piped runs never
     print it, so both stdout and stderr stay empty apart from application output.
   - The `$ ` prompt is shown only when both stdin and stdout are terminals. `start.sh` detects
     this with `[ -t 0 ] && [ -t 1 ]` and passes `-Dlibrary.interactive`. With piped input,
     the output is exactly the expected lines.
   - Output is written explicitly as UTF-8, independent of the platform default.

7. **A fresh environment on every run, by construction.** All state is held in in-memory
   collections created when the program starts. Nothing is written to disk, so each
   `./start.sh` starts with no users and no books.

8. **Line editing through JLine, interactive sessions only.** Reading stdin with a plain
   `BufferedReader` leaves the terminal in canonical mode, where arrow keys arrive as raw
   escape codes (`^[[D`) instead of moving the cursor. Interactive sessions therefore read
   through JLine 3, the library behind `jshell`. It provides cursor movement, Home/End and
   ↑/↓ history. History is kept in memory only, so rule 7 still holds.
   - Piped input (the integration test) never touches JLine. It is read by `PlainInput`, so the
     tested code path and its output are unchanged.
   - JLine uses its `exec` terminal provider (based on `stty`), which needs no native libraries
     and prints no native-access warnings on any JDK.
   - Arrow keys are bound in both encodings, application mode (`ESC O D`) and normal mode
     (`ESC [ D`), so editing works whichever one the terminal emulator sends.
   - If no terminal can be opened, the app falls back to `PlainInput` with a prompt, so
     editing degrades gracefully instead of failing.

9. **Self-contained jar, Java 17 target.** JLine is the only runtime dependency. The Maven
   Shade plugin bundles it into `target/library-cli.jar`, so the app still runs with a plain
   `java -jar`. Targeting Java 17 keeps it compatible with any modern JDK the evaluation
   machine may have. The Maven Wrapper pins the Maven version, so the build does not depend
   on what is installed.

10. **`CommandProcessor` is pure input → output.** It takes one line and returns the output
   lines, which makes it trivial to replay the acceptance script in a unit test. `Repl` is a
   thin I/O loop around it.

## Assumptions

The acceptance script is the source of truth for wording. These assumptions cover what the
assignment leaves open.

**Matching the acceptance script exactly**
- Output is reproduced verbatim, including the script's own inconsistencies: no trailing period
  on `No books are registered`, `You got the book "…" from your waitlist` and
  `Sorry, you didn't borrow "…"`, and the spelling "wait list" in messages but "waitlist" in
  the claim notification.
- When a user logs in after books were assigned to them from a waitlist, the claim
  notification(s) replace the `Hello, <name>!` greeting, one line per book, as in the script.
  The notification is shown only once.
- `$ ` in the script marks user input, and lines starting with `#` are section markers. Neither
  is printed by the application. Input lines starting with `#`, and blank lines, are ignored.

**Input handling**
- A book title is the rest of the line after the command. Surrounding double quotes are
  optional and removed (`borrow "1984"` is the same as `borrow 1984`).
- Commands, user names and book titles are matched case-insensitively and ignore surrounding
  whitespace. Names and titles are displayed as first entered. `Admin` is therefore the admin.
- End of input (EOF) ends the program cleanly. `exit` (or `quit`) does the same interactively.

**Users and access**
- There are no passwords. Logging in with any name creates or resumes that account, including
  `admin`.
- Only one user can be logged in at a time. `login` while logged in is rejected (log out
  first).
- `list` and `help` work without logging in. All other commands need a logged-in user.
- After login, a regular user sees their status (borrowed books and waitlists). The admin sees
  `You have access to library management.`, plus their status only if they have borrowed or
  waitlisted something.
- The admin is also a regular member and can borrow and join waitlists.

**Books, loans and waitlists**
- Each title is a single copy. Adding a title that already exists (case-insensitively) is
  rejected.
- `list` numbers books from 1 in the order they were added.
- There is no limit on how many books a user may borrow, and there are no due dates or fines.
- Only the borrower can return a book. Returning a book you did not borrow, including an
  available one, gives `Sorry, you didn't borrow "…"`.
- `waitlist` works only for a book borrowed by *someone else*. Joining for an available book,
  for your own borrowed book, or twice for the same book is rejected with a message. There is no
  command to leave a waitlist.
- `status` lists borrowed books in the order they were obtained, and waitlists in the order they
  were joined, each with its live position.

**Messages not covered by the script** (written in the script's `Sorry, …` style)

| Situation                                 | Message                                                          |
|-------------------------------------------|------------------------------------------------------------------|
| Command needs a logged-in user            | `Please login first.`                                            |
| `login` while already logged in           | `Sorry, please logout first.`                                    |
| `login` without a name                    | `Sorry, please specify a user name.`                             |
| Book command without a title              | `Sorry, please specify a book title.`                            |
| `add` by a non-admin                      | `Sorry, only admin can add books.`                               |
| `add` an existing title                   | `Sorry, "X" is already registered.`                              |
| `borrow` / `waitlist` your own book       | `Sorry, you already borrowed "X".`                               |
| `waitlist` an available book              | `Sorry, "X" is available, you can borrow it.`                    |
| `waitlist` twice                          | `Sorry, you are already on the wait list of "X", your position is N.` |
| Unknown command                           | `Sorry, unknown command "cmd". Type help to see available commands.` |

## Running the automated tests

**Unit and acceptance tests (JUnit 5):**

```bash
./mvnw test
```

This runs four suites:

| Suite                     | What it verifies                                                                 |
|---------------------------|----------------------------------------------------------------------------------|
| `LibraryTest`             | Business rules 5.1–5.3: provisioning, admin-only `add`, availability toggling, error cases, FIFO positions, pre-emptive assignment and queue shifting. |
| `CommandProcessorTest`    | CLI behaviour outside the script: login guards, argument parsing, edge-case messages, multiple claims, admin status, comments, `exit`. |
| `ReplTest`                | Piped input prints nothing but command output. On a simulated xterm, ←/→ fix a typo mid-line and ↑ recalls the previous command, for both arrow-key encodings. |
| `AcceptanceScenarioTest`  | Replays `src/test/resources/acceptance/library-scenario.txt` (the assignment's script, verbatim) and compares the output of **each command** exactly. A failure names the command and its line in the script. |

**End-to-end test (the real `start.sh`):**

```bash
./scripts/e2e-test.sh
```

This runs the app the same way the evaluator does. It feeds the script's commands to
`./start.sh` on stdin, diffs the full stdout against the expected output (any difference is
shown as a unified diff), and starts the app a second time to check that no data survived the
first run.

Run both before submitting:

```bash
./mvnw test && ./scripts/e2e-test.sh
```
