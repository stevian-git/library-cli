# Requirements

> Original assignment, reformatted for readability. The wording is unchanged; see
> [`README.md`](../README.md) for the design decisions and assumptions built on it.

## Execution environment

The `start.sh` script will be executed in an environment configured as follows:

- Java, with the `java` executable available in the `PATH` and `JAVA_HOME` set;
- Full internet access, so that standard package managers may download project dependencies
  during execution (for example `./gradlew build`, `./mvnw package`, `npm install` or
  `dart pub get`).

Each execution of `start.sh` must start a completely isolated and fresh environment. No data may
be persisted or reused from previous runs. For example, if users are created during a session,
stopping the process and executing `start.sh` again must start the application with no user data
and no administrative changes from the previous session.

## Functional requirements

| Command                | Description |
|------------------------|-------------|
| `login [name]`         | Logs in as the specified user. If the username does not yet exist in the current session, a new user account is created automatically |
| `add [book_name]`      | Adds a new book to the library stock. This action is restricted to the authorised user admin. |
| `list`                 | Displays an indexed list of all registered books together with their current status (available or borrowed). |
| `borrow [book_name]`   | Borrows a book for the currently logged-in user. Once borrowed, the book is marked as unavailable and is flagged accordingly in the general listing. |
| `return [book_name]`   | Returns a previously borrowed book to the library, making it available to other users or automatically assigning it to the first user on its waitlist. |
| `waitlist [book_name]` | Adds the currently logged-in user to the chronological waitlist of a book that is currently borrowed by another user. |
| `status`               | Displays an overview of all books currently borrowed by the active user, together with the user's active waitlist positions, if any. |
| `logout`               | Logs out the current user and returns to an unauthenticated prompt. |

## Business rules and test scenarios

The integration test validates the following business rules and data isolation policies:

### 5.1 Authentication and Role-Based Access Control

- **Dynamic user provisioning:** logging in with a new name registers the account within the
  session.
- **Administrative privilege:** the `add` operation is restricted to the admin user.

### 5.2 State and Inventory Management

- **Availability toggling:** a book's status changes immediately between available and borrowed
  during borrow and return operations.
- **Error resilience:** illegal operations, such as actions on unregistered titles or borrowing a
  book that is already borrowed, are handled with appropriate messages.

### 5.3 Queue Mechanics (Waitlist)

- **First-In, First-Out (FIFO):** waitlist positions are assigned in order (position 1,
  position 2, and so on).
- **Pre-emptive assignment:** when a book with a waitlist is returned, it is not released to the
  available pool. It is assigned to the first user on the waitlist, who receives it on their next
  login, and the remaining waitlist positions move up accordingly.

## Expected output

The application will be evaluated against the integration scenario below, which involves four
users: admin, David, Emma and Fiona. Lines beginning with `$` are commands entered by the user;
the lines that follow are the output the application is expected to produce. The output of the
candidate's application must match this script.

```text
$ login admin
Hello, admin!
You have access to library management.
$ list
No books are registered
$ add "The Great Gatsby"
Book "The Great Gatsby" has been added to the library.
$ add "1984"
Book "1984" has been added to the library.
$ logout
Goodbye, admin!

# ---- Test User 1 (David): Normal Borrowing Flow ----
$ login David
Hello, David!
You don't have any books borrowed yet.
$ list
1. The Great Gatsby (available)
2. 1984 (available)
$ borrow "1984"
You borrowed "1984".
$ list
1. The Great Gatsby (available)
2. 1984 (borrowed)
$ status
Your borrowed books:
1. 1984
$ logout
Goodbye, David!

# ---- Test User 2 (Emma): Handling Conflicts & Waitlists ----
$ login Emma
Hello, Emma!
You don't have any books borrowed yet.
$ borrow "1985"
Sorry, "1985" is not registered.
$ borrow "1984"
Sorry, "1984" is currently not available.
$ waitlist "1985"
Sorry, "1985" is not registered.
$ waitlist "1984"
You are added to the wait list of "1984", your position is 1.
$ borrow "The Great Gatsby"
You borrowed "The Great Gatsby".
$ status
Your borrowed books:
1. The Great Gatsby
Your wait lists:
1. 1984 - position 1
$ logout
Goodbye, Emma!

# ---- Test User 3 (Fiona): Queue Accumulation ----
$ login Fiona
Hello, Fiona!
You don't have any books borrowed yet.
$ waitlist "1984"
You are added to the wait list of "1984", your position is 2.
$ status
You don't have any books borrowed yet.
Your wait lists:
1. 1984 - position 2
$ logout
Goodbye, Fiona!

# ---- Returning & Dynamic Resolution Verification ----
$ login David
Hello, David!
Your borrowed books:
1. 1984
$ return "1984"
You returned "1984".
$ list
1. The Great Gatsby (borrowed)
2. 1984 (borrowed)
$ logout
Goodbye, David!

# ---- Waitlist Claim Interception ----
$ login Emma
You got the book "1984" from your waitlist
Your borrowed books:
1. The Great Gatsby
2. 1984
$ logout
Goodbye, Emma!

# ---- Queue Shifting Verification ----
$ login Fiona
Hello, Fiona!
You don't have any books borrowed yet.
Your wait lists:
1. 1984 - position 1
$ list
1. The Great Gatsby (borrowed)
2. 1984 (borrowed)
$ return "The Great Gatsby"
Sorry, you didn't borrow "The Great Gatsby"
```
