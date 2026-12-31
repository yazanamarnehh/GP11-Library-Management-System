# Use Cases — Library Management System (GP11)

Version: **v0.1.0-design** (Task C). Diagram: [`uml/use-case.puml`](../uml/use-case.puml)
(rendered in three pages: [1 — catalog and accounts](../uml/rendered/use-case.png),
[2 — circulation and reservations](../uml/rendered/use-case_001.png),
[3 — fines, notifications and reports](../uml/rendered/use-case_002.png)).

Requirement IDs (FR, NFR, BR) refer to [requirements.md](requirements.md). Names of actors,
classes and statuses follow the glossary in
[project_description.md](project_description.md#6-glossary-shared-vocabulary--use-these-exact-names-in-uml-and-code).

## 1. Actors

| Actor | Kind | Use cases |
|---|---|---|
| Guest | Primary, not logged in | UC-01, UC-02 |
| Member | Primary; specialises Guest (inherits UC-01, UC-02) | UC-07, UC-10, UC-13, UC-19, UC-20, UC-23, UC-28, UC-30 |
| Librarian | Primary | UC-01–UC-08, UC-11, UC-14, UC-15, UC-17, UC-18, UC-19, UC-27, UC-31 |
| Administrator | Primary | UC-07, UC-09, UC-10, UC-32 |
| Scheduler | System actor (timed job inside the application) | UC-16, UC-22, UC-29 |

## 2. Use case list

| ID | Use case | Primary actor | Requirements | Increment |
|---|---|---|---|---|
| UC-01 | Search catalog | Guest, Member, Librarian | FR-05, NFR-02 | v0.1.0 |
| UC-02 | View title details | Guest, Member, Librarian | FR-06 | v0.1.0 |
| UC-03 | Manage titles | Librarian | FR-01, FR-02 | v0.1.0 |
| UC-04 | Manage copies | Librarian | FR-03, FR-04 | v0.1.0 |
| UC-05 | Register member | Librarian | FR-07 | v0.2.0 |
| UC-06 | Manage member | Librarian | FR-08 | v0.2.0 |
| UC-07 | Log in / log out | Member, Librarian, Administrator | FR-09, NFR-01 | v0.2.0 |
| UC-08 | Search members | Librarian | FR-10 | v0.2.0 |
| UC-09 | Manage staff accounts | Administrator | FR-11 | v0.2.0 |
| UC-10 | Change password | Member, Librarian, Administrator | FR-12 | v0.2.0 |
| UC-11 | Check out copy | Librarian | FR-13, FR-14 | v0.3.0 |
| UC-12 | Verify member eligibility (included) | — | BR-02, BR-05, BR-07 | v0.3.0 |
| UC-13 | View my loans | Member | FR-15 | v0.3.0 |
| UC-14 | View member loans | Librarian | FR-16 | v0.3.0 |
| UC-15 | Return copy | Librarian | FR-17 | v0.4.0 |
| UC-16 | Detect overdue loans | Scheduler | FR-18 | v0.4.0 |
| UC-17 | View overdue loans | Librarian | FR-19 | v0.4.0 |
| UC-18 | Mark copy lost | Librarian | FR-20 | v0.4.0 |
| UC-19 | Renew loan | Member, Librarian | FR-21, BR-03 | v0.5.0 |
| UC-20 | Reserve title | Member | FR-22, BR-09 | v0.6.0 |
| UC-21 | Allocate hold (extends UC-15) | System | FR-23 | v0.6.0 |
| UC-22 | Expire holds | Scheduler | FR-24, BR-06 | v0.6.0 |
| UC-23 | Manage my reservations | Member | FR-25 | v0.6.0 |
| UC-24 | Check out held copy (extends UC-11) | Librarian | FR-26 | v0.6.0 |
| UC-25 | Calculate overdue fine (extends UC-15) | System | FR-27, BR-04 | v0.7.0 |
| UC-26 | Charge lost copy (included by UC-18) | System | FR-28, BR-08 | v0.7.0 |
| UC-27 | Record payment / waive fine | Librarian | FR-29 | v0.7.0 |
| UC-28 | View my fines | Member | FR-30 | v0.7.0 |
| UC-29 | Send notifications | Scheduler, System | FR-31, BR-10 | v0.8.0 |
| UC-30 | View borrowing history | Member | FR-32 | v0.8.0 |
| UC-31 | View reports | Librarian | FR-33 | v0.8.0 |
| UC-32 | Configure lending policy | Administrator | FR-34 | v0.8.0 |

### Why these relationships

- **Member → Guest (generalisation):** a member can do everything a guest can (search and view
  titles) plus more.
- **«include» UC-12 Verify member eligibility:** checkout, renewal and reservation *always* check
  the same member rules (suspended/expired — BR-07, fines over 5.000 JOD — BR-05, loan limit — BR-02),
  so the check is written once and reused.
- **«include» UC-26 Charge lost copy:** marking a copy lost *always* creates the replacement-price fine.
- **«include» UC-29 Send notifications:** allocating a hold *always* notifies the member.
- **«extend» UC-21 Allocate hold → UC-15 Return copy:** only *when* a `WAITING` reservation exists.
- **«extend» UC-25 Calculate overdue fine → UC-15 Return copy:** only *when* the loan is late.
- **«extend» UC-24 Check out held copy → UC-11 Check out copy:** only *when* the copy is `ON_HOLD`.

---

## 3. Detailed use case descriptions (important use cases)

### UC-01 Search catalog

| Field | Value |
|---|---|
| Actors | Guest (primary); Member, Librarian |
| Related requirements | FR-05, NFR-02, NFR-08 |
| Increment | v0.1.0 |
| Sequence diagram | [`uml/seq-catalog-search.puml`](../uml/seq-catalog-search.puml) |
| Preconditions | The catalog page is reachable (no login required). |
| Postconditions | The user sees the matching active titles with their number of `AVAILABLE` copies. Nothing is changed in the database. |

**Main success scenario**

1. The user opens the catalog search page.
2. The user chooses a search type (keyword in title/author, ISBN, or category) and enters a search term.
3. The system validates the input.
4. The system finds all **active** titles that match.
5. For each title, the system counts its copies with status `AVAILABLE`.
6. The system shows the results: title, authors, year, category and number of available copies.
7. The user may select a result to view its details (UC-02).

**Alternative / exception flows**

- 3a. The search term is empty → the system shows "Please enter a search term" and stays on step 2.
- 3b. The ISBN has an invalid format → the system shows "Invalid ISBN" and stays on step 2.
- 4a. No title matches → the system shows "No titles found" and suggests changing the search.
- 6a. A title has no available copies → it is still shown, with "0 available" (a member may reserve it — UC-20).

---

### UC-03 Manage titles

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-01, FR-02, NFR-01 |
| Increment | v0.1.0 |
| Preconditions | The librarian is logged in with role `LIBRARIAN` (from v0.2.0; in v0.1.0 the librarian pages are not yet protected). |
| Postconditions | The title is saved (added, edited or deactivated) and appears accordingly in search. |

**Main success scenario (add a title)**

1. The librarian opens "Add title".
2. The librarian enters ISBN, title, one or more authors, publisher, publication year, category,
   description and replacement price.
3. The system checks that all required fields are filled, that the ISBN is a valid ISBN-10 or ISBN-13,
   and that no other title has this ISBN.
4. The system saves the title as active.
5. The system shows the new title's details page with a success message.

**Alternative / exception flows**

- 3a. A required field is missing or invalid (e.g. negative price) → the system highlights the field and the librarian corrects it.
- 3b. The ISBN is invalid → "Invalid ISBN".
- 3c. The ISBN already exists → "A title with this ISBN already exists" with a link to that title.
- E1. **Edit title:** the librarian opens an existing title, changes details and saves; the same checks as step 3 apply.
- E2. **Deactivate title:** the librarian chooses "Deactivate". If any copy of the title is `ON_LOAN`
  or `ON_HOLD`, the system refuses: "Title has copies on loan or on hold" (FR-02). Otherwise the
  title is marked inactive and no longer appears in search.

---

### UC-04 Manage copies

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-03, FR-04 |
| Increment | v0.1.0 |
| Sequence diagram | [`uml/seq-catalog-add-copy.puml`](../uml/seq-catalog-add-copy.puml) |
| State diagram | `uml/state-book-copy.puml` (Task D) |
| Preconditions | The librarian is logged in; the title exists and is active. |
| Postconditions | The new copy exists with status `AVAILABLE`, or the copy's status is changed. |

**Main success scenario (add a copy)**

1. The librarian opens a title's details page and chooses "Add copy".
2. The librarian enters the copy's barcode and shelf location.
3. The system checks that the barcode is not used by any other copy.
4. The system saves the copy with status `AVAILABLE`, linked to the title.
5. The system shows the title's details with the new copy in the list and a success message.
6. To add more copies, the librarian repeats steps 1–5.

**Alternative / exception flows**

- 2a. Barcode or shelf location is empty → "Barcode and shelf location are required".
- 3a. The barcode already exists → the system does **not** save and shows "Barcode already in use"; the librarian enters another barcode.
- 1a. The title is not found or inactive → "Title not found".
- E1. **Change copy status:** the librarian selects a copy and sets it to `DAMAGED`, `LOST`, `WITHDRAWN`
  or back to `AVAILABLE`. If the copy is `ON_LOAN` or `ON_HOLD`, the system refuses:
  "Copy is on loan or on hold" (FR-04).

---

### UC-05 Register member

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-07, NFR-01 |
| Increment | v0.2.0 |
| Sequence diagram | [`uml/seq-member-register.puml`](../uml/seq-member-register.puml) |
| Preconditions | The librarian is logged in. |
| Postconditions | The member exists with a unique member number and an enabled `MEMBER` account. |

**Main success scenario**

1. The librarian opens "Register member".
2. The librarian enters name, email, phone (optional) and membership expiry date.
3. The system checks the form and that no account uses this email.
4. The system creates the account with a random temporary password, and the member with the next member number (`M-000001`, `M-000002`, …).
5. The system shows the member page with the member number and the temporary password. The password is shown only this once.
6. The librarian gives both to the member, who changes the password after logging in (UC-10).

**Alternative / exception flows**

- 3a. A field is missing or invalid, or the expiry date is not in the future → the system shows a message next to the field.
- 3b. The email is already used → "Email already in use"; nothing is saved.

---

### UC-06 Manage member

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-08 |
| Increment | v0.2.0 |
| Preconditions | The librarian is logged in and has opened a member's page (UC-08). |
| Postconditions | The member's details, expiry date or suspension are changed. |

**Main success scenario (edit details)**

1. The librarian chooses "Edit" and changes the name, email or phone.
2. The system makes the same checks as UC-05 step 3 and saves.
3. The system shows the member page with "Member updated".

**Alternative / exception flows**

- 2a. The email is used by another account → "Email already in use".
- E1. **Renew membership:** the librarian enters a new expiry date. It must be in the future and later than the current one, otherwise: "The new expiry date must be in the future and after the current one".
- E2. **Suspend / reactivate:** the member's page shows "Suspended". A suspended or expired member can still log in to see their own loans and fines, but cannot borrow, renew or reserve (BR-07, applied from v0.3.0).

---

### UC-07 Log in / log out

| Field | Value |
|---|---|
| Actors | Member, Librarian, Administrator |
| Related requirements | FR-09, NFR-01 |
| Increment | v0.2.0 |
| Diagrams | [`uml/seq-member-login.puml`](../uml/seq-member-login.puml), [`uml/activity-login.puml`](../uml/activity-login.puml) |
| Preconditions | The user has an account. |
| Postconditions | The user has a session with the role of their account, or no session after logging out. |

**Main success scenario**

1. The user opens "Log in", or opens a protected page and is sent to the login page.
2. The user enters email and password. Upper and lower case in the email do not matter.
3. The system compares the password with the stored BCrypt hash and checks that the account is enabled.
4. The system starts a session and shows the page the user asked for, or the catalog. The menu shows only the actions of the user's role.
5. To finish, the user chooses "Log out"; the system ends the session and shows the login page.

**Alternative / exception flows**

- 3a. Unknown email, wrong password or disabled account → "Invalid email or password". The message is the same in all three cases, so that nobody can find out which emails have an account.
- 4a. The user opens a page of another role → "You do not have access to this page" (403).

---

### UC-08 Search members

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-10 |
| Increment | v0.2.0 |
| Preconditions | The librarian is logged in. |
| Postconditions | Nothing is changed. |

**Main success scenario**

1. The librarian opens "Members" and types part of a name, an email or a member number in one search field.
2. The system shows the matching members: number, name, email, expiry date and state (active, suspended or expired).
3. The librarian opens a member's page.

**Alternative / exception flows**

- 1a. The search field is empty → "Please enter a search term".
- 2a. Nobody matches → "No members found".

---

### UC-09 Manage staff accounts

| Field | Value |
|---|---|
| Actors | Administrator |
| Related requirements | FR-11, NFR-01 |
| Increment | v0.2.0 |
| Preconditions | The administrator is logged in. |
| Postconditions | A librarian or administrator account is created, disabled or enabled. |

**Main success scenario (create)**

1. The administrator opens "Staff accounts" and sees all librarian and administrator accounts.
2. The administrator enters an email and chooses the role `LIBRARIAN` or `ADMIN`.
3. The system creates the account and shows its temporary password once, as in UC-05.

**Alternative / exception flows**

- 3a. The email is already used → "Email already in use".
- E1. **Disable:** the account can no longer log in, and if its user is logged in now, that session ends at their next click.
- E2. **Disable own account** → refused: "You cannot disable your own account". This also means that at least one administrator always remains.
- E3. **Enable:** the account can log in again with its old password.

---

### UC-10 Change password

| Field | Value |
|---|---|
| Actors | Member, Librarian, Administrator |
| Related requirements | FR-12, NFR-01 |
| Increment | v0.2.0 |
| Preconditions | The user is logged in. |
| Postconditions | Only the new password works. The user's other sessions are ended. |

**Main success scenario**

1. The user opens "Change password" and enters the current password and the new password twice.
2. The system checks the current password and the new one, stores the new BCrypt hash and ends the user's other sessions (since v0.3.1).
3. The system shows "Password changed. Other devices are logged out."

**Alternative / exception flows**

- 2a. The current password is wrong → "Current password is wrong".
- 2b. The new password is shorter than 8 characters or longer than 72 bytes → "The password must have 8 to 72 characters (at most 36 in Arabic)". BCrypt cannot use more than 72 bytes, and an Arabic letter takes 2.
- 2c. The two new passwords differ → "The new passwords do not match".

---

### UC-11 Check out copy

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-13, FR-14, BR-01, BR-02, BR-05, BR-07, NFR-03, NFR-09 |
| Includes | UC-12 Verify member eligibility |
| Extended by | UC-24 Check out held copy [copy is `ON_HOLD`] |
| Increment | v0.3.0 |
| Preconditions | The librarian is logged in; the member is at the desk with the copy. |
| Postconditions | A new `ACTIVE` loan exists with due date = today + 14 days; the copy is `ON_LOAN`; the librarian and time are recorded. |

**Main success scenario**

1. The librarian opens "Check out" and enters the member number (upper or lower case).
2. The librarian scans or types the copy's barcode and sends the form.
3. The system verifies the member's eligibility (**include UC-12**):
   member is not suspended and membership not expired (BR-07); fewer than 5 active or overdue loans (BR-02);
   unpaid fines ≤ 5.000 JOD (BR-05, from v0.7.0).
4. The system checks that the title is active and the copy is `AVAILABLE`.
5. The system creates the loan with checkout date = today and due date = today + 14 days (BR-01, FR-14),
   recording who performed it and when (NFR-09).
6. The system sets the copy to `ON_LOAN`.
7. The system shows a confirmation with the title and due date. The member number stays in the form for the
   next book.

Diagrams: [`seq-checkout`](../uml/seq-checkout.puml),
[`activity-checkout-eligibility`](../uml/activity-checkout-eligibility.puml),
[`state-loan`](../uml/state-loan.puml).

**Alternative / exception flows** (the first check that fails is shown; the entered values stay in the form)

- 1a. Member number not found → "Member not found".
- 2a. Barcode not found → "Copy not found".
- 3a. Any eligibility rule fails → the checkout is refused with the message of UC-12 (FR-13).
- 4a. Copy is `ON_HOLD` (from v0.6.0) → continue with **UC-24 Check out held copy**: allowed only for the member whose reservation is `READY`; that reservation becomes `FULFILLED` (FR-26).
- 4b. Copy is `ON_LOAN`, `LOST`, `DAMAGED` or `WITHDRAWN` → "Copy is not available for loan".
- 4c. The title is deactivated → "This title is deactivated". A title with a copy on loan cannot be deactivated
  (FR-02), so lending a copy afterwards would break that rule.
- 5a. Two librarians check out the same copy at the same moment → only one succeeds; the database
  allows at most one active loan per copy (NFR-03).
- 5b. Two librarians lend different copies to a member with 4 loans at the same moment → only one succeeds, the
  other sees "Member has 5 active loans" (BR-02).

---

### UC-12 Verify member eligibility (included)

| Field | Value |
|---|---|
| Used by | UC-11 Check out copy, UC-19 Renew loan, UC-20 Reserve title |
| Related requirements | FR-13, BR-02, BR-05, BR-07 |
| Increment | v0.3.0; BR-05 is added in v0.7.0 |
| Preconditions | The member exists. |
| Postconditions | None: the check only reads. Either the member is allowed, or the reason is returned. |

The rules are checked in this order, and the first one that fails gives the message:

| Order | Rule | Refused when | Message | Checkout | Renew | Reserve |
|---|---|---|---|---|---|---|
| 1 | BR-07 | The member is suspended | "Member is suspended" | yes | yes | yes |
| 2 | BR-07 | Today is after the expiry date (the expiry date itself is still valid) | "Membership expired on \<date\>" | yes | yes | yes |
| 3 | BR-02 | The member has 5 `ACTIVE` or `OVERDUE` loans | "Member has 5 active loans" | yes | no | no |
| 4 | BR-05 | Unpaid fines are above 5.000 JOD (v0.7.0; exactly 5.000 is allowed) | "Unpaid fines of \<total\> JOD are above the limit of 5.000 JOD" | yes | yes | no |

Renewing does not add a loan, so BR-02 is not checked there. The numbers 5 and 5.000 come from `LendingPolicy`.

---

### UC-13 View my loans

| Field | Value |
|---|---|
| Actors | Member |
| Related requirements | FR-15, NFR-01 |
| Increment | v0.3.0 |
| Preconditions | The member is logged in. |
| Postconditions | None: the page only reads. |

**Main success scenario**

1. The member opens "My loans".
2. The system finds the member through the logged-in account, never through a number in the address, so nobody
   can open another member's loans.
3. The system lists the active loans (`ACTIVE` and `OVERDUE`), the earliest due date first: title, barcode,
   checkout date, due date and days remaining.

**Alternative / exception flows**

- 3a. No active loans → "You have no books on loan".
- 3b. The due date is today → "Due today".
- 3c. The due date has passed → "N days overdue". This is calculated from the due date, so it is also correct
  before the daily overdue job (FR-18, v0.4.0) has run.

---

### UC-14 View member loans

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-16, NFR-09 |
| Increment | v0.3.0 |
| Preconditions | The librarian is logged in. |
| Postconditions | None: the page only reads. |

**Main success scenario**

1. The librarian finds the member (UC-08), opens the member's page and chooses "Loans".
2. The system shows the same list as in UC-13, and also who checked each copy out and when (NFR-09).

**Alternative / exception flows**

- 1a. The member does not exist → "Member not found".
- 2a. No active loans → "This member has no books on loan".

---

### UC-15 Return copy

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-17, NFR-03, NFR-09 |
| Extended by | UC-21 Allocate hold [a `WAITING` reservation exists]; UC-25 Calculate overdue fine [the loan is late] |
| Increment | v0.4.0 (extensions in v0.6.0 and v0.7.0) |
| Preconditions | The librarian is logged in; the copy has an `ACTIVE` or `OVERDUE` loan. |
| Postconditions | The loan is `RETURNED` with a return date; the copy is `AVAILABLE` or `ON_HOLD`; a fine exists if the loan was late. |

**Main success scenario**

1. The librarian opens "Return" and scans or types the barcode of the copy. The member number is not needed.
2. The system finds the copy's active loan (`ACTIVE` or `OVERDUE`).
3. The system closes the loan: status `RETURNED`, return date = today, recording who and when (NFR-09).
4. The system sets the copy to `AVAILABLE`.
5. The system shows a confirmation with the title and the member's name. The form is empty for the next book.

Diagrams: [`seq-return`](../uml/seq-return.puml), [`state-loan`](../uml/state-loan.puml).

**Alternative / exception flows**

- 1a. Barcode not found → "Copy not found". The barcode stays in the form.
- 2a. No active loan for this copy → "This copy is not on loan".
- 2b. The member is suspended or the membership expired → the return continues. BR-07 only stops borrowing,
  renewing and reserving.
- 3a. The return date is after the due date → the confirmation also says "N days late". From v0.7.0, **extend
  UC-25**: the system creates a fine of 0.250 JOD per day late, capped at the replacement price (BR-04, FR-27),
  and shows it. Lateness is calculated from the dates, so it is correct before the daily job has run.
- 3b. Two librarians return the same copy at the same moment → the second one sees "This copy is not on loan".
- 4a. The title has a `WAITING` reservation (from v0.6.0) → **extend UC-21**: instead of `AVAILABLE`, the copy
  becomes `ON_HOLD` for the first reservation in the queue, that reservation becomes `READY`, and the
  member is notified (FR-23). The confirmation tells the librarian to put the copy on the hold shelf.

---

### UC-16 Detect overdue loans

| Field | Value |
|---|---|
| Actors | Scheduler; Librarian (starts the same check by hand) |
| Related requirements | FR-18 |
| Increment | v0.4.0 |
| Preconditions | The application is running. |
| Postconditions | Every `ACTIVE` loan with a due date before today is `OVERDUE`. |

**Main success scenario**

1. Every day at 00:05 the scheduler starts the check.
2. The system changes every `ACTIVE` loan whose due date is before today to `OVERDUE`.
3. The system writes the number of changed loans to the log.

Diagram: [`seq-overdue-job`](../uml/seq-overdue-job.puml).

**Alternative / exception flows**

- 1a. The application was not running at 00:05 → the same check runs once when it starts.
- 1b. A librarian chooses "Check now" on the overdue page → the same check runs, and the page shows how many
  loans were marked.
- 2a. The due date is today → the loan is still on time and does not change.
- 2b. The check runs again on the same day → nothing changes.
- 2c. A copy is returned at the same moment → its loan stays `RETURNED`.

---

### UC-17 View overdue loans

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-19 |
| Increment | v0.4.0 |
| Preconditions | The librarian is logged in. |
| Postconditions | None: the page only reads. |

**Main success scenario**

1. The librarian opens "Overdue".
2. The system lists the `OVERDUE` loans, the longest overdue first: member name and number, phone, title,
   barcode, due date and days overdue.

Diagram: [`seq-overdue-job`](../uml/seq-overdue-job.puml).

**Alternative / exception flows**

- 2a. No overdue loans → "No overdue loans".

---

### UC-18 Mark copy lost

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-20, NFR-03, NFR-09 |
| Includes | UC-26 Charge lost copy (from v0.7.0) |
| Increment | v0.4.0 (fine in v0.7.0) |
| Preconditions | The librarian is logged in; the loan is `ACTIVE` or `OVERDUE`. |
| Postconditions | The loan and the copy are `LOST`; who and when are recorded. The return date stays empty. |

**Main success scenario**

1. The librarian finds the loan in the member's loans (UC-14) or in the overdue list (UC-17).
2. The librarian chooses "Mark as lost" and confirms, because a lost loan cannot be opened again.
3. The system checks that this loan is still the copy's active loan.
4. The system sets the loan and the copy to `LOST`, recording who and when (NFR-09).
5. The system shows a confirmation with the title.

Diagram: [`seq-mark-lost`](../uml/seq-mark-lost.puml).

**Alternative / exception flows**

- 2a. The librarian does not confirm → nothing changes.
- 3a. No loan with this id → "Loan not found".
- 3b. The loan was closed after the page was opened → "This loan is already closed". If the copy was lent again
  in the meantime, the new loan does not change.
- 4a. From v0.7.0 → **include UC-26**: the system creates a fine equal to the replacement price (BR-08, FR-28).
- 5a. The copy is found later → the librarian sets it back to `AVAILABLE` (UC-04). The loan stays `LOST`.

---

### UC-19 Renew loan

| Field | Value |
|---|---|
| Actors | Member (own loans), Librarian (any loan) |
| Related requirements | FR-21, BR-03, BR-05, BR-07, NFR-01, NFR-09 |
| Includes | UC-12 Verify member eligibility |
| Increment | v0.5.0 (BR-05 in v0.7.0, reservations in v0.6.0) |
| Sequence diagram | [`uml/seq-renew.puml`](../uml/seq-renew.puml) |
| Preconditions | The user is logged in and the loan is in the list on the screen. |
| Postconditions | Due date = renewal date + 14 days, renewal count + 1, status `ACTIVE`, and who renewed and when are stored. After a refusal nothing changes. |

**Main success scenario**

1. The member opens "My loans", or the librarian opens a member's loans.
2. The user chooses "Renew" on a loan.
3. The system checks that the loan is `ACTIVE` or `OVERDUE`.
4. The system verifies eligibility (**include UC-12**): not suspended or expired (BR-07), and from v0.7.0
   unpaid fines not above 5.000 JOD (BR-05).
5. The system checks that the loan has been renewed fewer than 2 times (BR-03).
6. The system sets the due date to today + 14 days, increases the renewal count and makes the loan `ACTIVE`.
7. The system shows the title and the new due date.

**Alternative / exception flows**

- 2a. A member sends the address of a loan that is not theirs → access denied (NFR-01).
- 2b. No loan with this id → "Loan not found".
- 3a. The loan is already returned or lost → "Only an active or overdue loan can be renewed".
- 4a. The member is suspended or the membership expired → the message of UC-12.
- 5a. Already renewed 2 times → "Maximum renewals reached".
- 5b. Another member has a `WAITING` reservation for the title (added with v0.6.0) → "This title is reserved by
  another member".

---

### UC-20 Reserve title

| Field | Value |
|---|---|
| Actors | Member |
| Related requirements | FR-22, FR-25, BR-07, BR-09 |
| Includes | UC-12 Verify member eligibility |
| Increment | v0.6.0 |
| Preconditions | The member is logged in and is viewing a title (UC-02). |
| Postconditions | A `WAITING` reservation is added at the end of the title's queue. |

**Main success scenario**

1. The member views a title with 0 available copies and chooses "Reserve".
2. The system verifies eligibility (**include UC-12**): not suspended/expired (BR-07).
3. The system checks the reservation rules (BR-09): the title has no `AVAILABLE` copy; the member
   does not currently have this title on loan; the member has fewer than 3 active reservations.
4. The system creates the reservation with status `WAITING` and the current date/time (queue order).
5. The system shows the member's queue position.

**Alternative / exception flows**

- 2a. Member not eligible → refused with the reason.
- 3a. A copy is available → "A copy is available — borrow it at the desk".
- 3b. The member already has this title on loan → "You already have this title".
- 3c. The member has 3 active reservations → "Reservation limit reached".
- 3d. The member already has a reservation for this title → "You have already reserved this title".

---

### UC-25 Calculate overdue fine

| Field | Value |
|---|---|
| Actors | System |
| Related requirements | FR-27, BR-04, NFR-09 |
| Extends | UC-15 Return copy [the loan is late] |
| Increment | v0.7.0 |
| Sequence diagram | [`uml/seq-fine-return.puml`](../uml/seq-fine-return.puml) |
| Preconditions | A copy is being returned. |
| Postconditions | A late loan has one `UNPAID` fine of type `OVERDUE`; a loan returned on time has none. |

**Main success scenario**

1. The system counts the days late: return date - due date.
2. The system multiplies them by 0.250 JOD and limits the result to the title's replacement price (BR-04).
3. The system creates the fine with who recorded the return and when, in the same transaction as the return.
4. The system shows the fine with the return confirmation.

**Alternative / exception flows**

- 1a. Returned on or before the due date → no fine.
- 2a. The result is 0 → no fine.

---

### UC-26 Charge lost copy

| Field | Value |
|---|---|
| Actors | System |
| Related requirements | FR-28, BR-08, NFR-09 |
| Included by | UC-18 Mark copy lost |
| Increment | v0.7.0 |
| Sequence diagram | [`uml/seq-fine-return.puml`](../uml/seq-fine-return.puml) |
| Preconditions | A loan is being marked lost. |
| Postconditions | The loan has one `UNPAID` fine of type `LOST`. |

**Main success scenario**

1. The system takes the title's replacement price.
2. The system creates the fine with who marked the loan lost and when, in the same transaction.
3. The system shows the fine with the confirmation.

**Alternative / exception flows**

- 1a. The replacement price is 0 → no fine.
- The loan was already late → there is still only the `LOST` fine, with no late days added (BR-08).

---

### UC-27 Record payment / waive fine

| Field | Value |
|---|---|
| Actors | Librarian |
| Related requirements | FR-29, BR-05, NFR-09 |
| Increment | v0.7.0 |
| Diagrams | [`uml/seq-fine-payment.puml`](../uml/seq-fine-payment.puml), [`uml/state-fine.puml`](../uml/state-fine.puml) |
| Preconditions | The librarian is logged in; the member has at least one `UNPAID` fine. |
| Postconditions | A `Payment` is recorded and the outstanding amount is smaller (`PAID` when zero), or the fine is `WAIVED` with a reason. |

**Main success scenario (payment)**

1. The librarian searches for the member (UC-08) and opens their fines.
2. The system shows each fine with its amount, amount paid, outstanding amount and status, and the balance.
3. The librarian enters the amount received for an unpaid fine (simulated payment, A4).
4. The system checks that the amount is more than 0 and not more than the outstanding amount.
5. The system records the payment with amount, time and librarian (NFR-09).
6. If nothing is owed any more, the fine becomes `PAID`.
7. The system shows the new balance.

**Alternative / exception flows**

- 4a. The amount is 0 or less, has more than 3 decimals, or is more than outstanding → "Invalid amount".
- 4b. The fine is already `PAID` or `WAIVED` → "This fine is already paid or waived".
- 6a. Part payment → the fine stays `UNPAID` with a smaller outstanding amount.
- E1. **Waive fine:** the librarian enters a reason (at most 255 characters) and chooses "Waive". The fine
  becomes `WAIVED`, storing who, when and why. Without a reason: "A waiver needs a reason"; with a longer one: "A
  reason can be at most 255 characters". Payments already
  made stay recorded.
- E2. **A lost copy turns up:** the librarian waives its `LOST` fine with a reason such as "Book found". The
  system does not cancel it automatically. A fine that is already `PAID` stays paid: there are no refunds.

---

### UC-28 View my fines

| Field | Value |
|---|---|
| Actors | Member |
| Related requirements | FR-30, NFR-01 |
| Increment | v0.7.0 |
| Preconditions | The member is logged in. |
| Postconditions | Nothing is changed. |

**Main success scenario**

1. The member opens "My fines".
2. The system finds the member from the login, never from the address.
3. The system shows the outstanding balance and each fine with its title, type, amount, status and payments.

**Alternative / exception flows**

- 3a. The member has no fines → "You have no fines" and a balance of 0.000 JOD.

---

## 4. Requirement coverage (FR-01 – FR-34)

Every functional requirement is covered by at least one use case.

| FR | Use case(s) | FR | Use case(s) |
|---|---|---|---|
| FR-01 | UC-03 | FR-18 | UC-16 |
| FR-02 | UC-03 | FR-19 | UC-17 |
| FR-03 | UC-04 | FR-20 | UC-18 |
| FR-04 | UC-04 | FR-21 | UC-19 |
| FR-05 | UC-01 | FR-22 | UC-20 |
| FR-06 | UC-02 | FR-23 | UC-21 |
| FR-07 | UC-05 | FR-24 | UC-22 |
| FR-08 | UC-06 | FR-25 | UC-23 |
| FR-09 | UC-07 | FR-26 | UC-24 |
| FR-10 | UC-08 | FR-27 | UC-25 |
| FR-11 | UC-09 | FR-28 | UC-26 |
| FR-12 | UC-10 | FR-29 | UC-27 |
| FR-13 | UC-11, UC-12 | FR-30 | UC-28 |
| FR-14 | UC-11 | FR-31 | UC-29 |
| FR-15 | UC-13 | FR-32 | UC-30 |
| FR-16 | UC-14 | FR-33 | UC-31 |
| FR-17 | UC-15 | FR-34 | UC-32 |
