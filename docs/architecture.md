# Architecture — GP11 Library Management System

This document describes the architecture of the Library Management System across C4 Level 1 (System
Context), C4 Level 2 (Containers), an application Component View, and the Docker Compose Deployment
View. Technology choices referenced below are justified in the decisions log in
[§5–6](#5-technology-choices).

---

## 1. System Context (C4 Level 1)

![C4 System Context](../uml/rendered/c4-context.png)

The **Library Management System** is a single web application serving four human actor roles defined
in `docs/requirements.md`:

- **Guest** — browses and searches active titles and views copy availability (`FR-05`, `FR-06`).
- **Member** — logs in (`FR-09`) to view active loans, borrowing history, fines, and notifications,
  renew eligible loans, and manage title reservations (`FR-12`, `FR-15`, `FR-21`, `FR-22`, `FR-25`,
  `FR-30`, `FR-32`).
- **Librarian** — administers catalog titles, physical copies, and member records; executes
  checkouts, returns, renewals, fine payments/waivers, and CSV report exports (`FR-01`–`FR-04`,
  `FR-07`–`FR-10`, `FR-13`, `FR-16`–`FR-21`, `FR-26`, `FR-29`, `FR-33`).
- **Administrator** — manages librarian/admin accounts and configures lending-policy parameters
  (`FR-11`, `FR-34`).

Scheduled background jobs (`Scheduler` in the use case model) execute internally within the
application rather than as an external actor. Outbound notifications (`FR-23`, `FR-31`) target a
**simulated Email Service**, meaning no live SMTP server or external credentials are required
(`NFR-10`).

---

## 2. Container Architecture (C4 Level 2)

![C4 Container Diagram](../uml/rendered/c4-container.png)

The system consists of two containers. Users reach the application through an ordinary web browser;
because all pages are rendered on the server (Thymeleaf), the browser runs no application code of its
own and is therefore not a separate container (C4 convention for server-rendered web apps).

1. **Spring Boot Web Application (Java 21, Spring Boot 4.1, Thymeleaf)** — a single deployable
   monolith that renders the HTML pages for all roles, keeping core workflows (search, checkout,
   return, renew, reserve) reachable within three clicks (`NFR-08`), enforces server-side role-based access control and BCrypt
   password hashing (`NFR-01`), executes transactional business rules in the service layer
   (`NFR-03`, `NFR-06`), runs the internal daily **Scheduler** (`FR-18`, `FR-24`, `FR-31`), and
   houses the **Notification Adapter** that persists simulated email notices directly to the database.
2. **PostgreSQL Database** — the sole persistent data store, managed through versioned Flyway
   migrations (`NFR-04`). It enforces relational integrity (including the single-active-loan-per-copy
   constraint, `NFR-03`) and stores audit fields for circulation and financial actions (`NFR-09`).

**Why Thymeleaf and PostgreSQL:** Server-side Thymeleaf avoids maintaining a separate SPA build
pipeline while keeping UI, validation, and Spring Security tightly integrated. PostgreSQL provides
strict ACID transactions, partial unique indexes (`NFR-03`), Flyway compatibility (`NFR-04`), and
realistic integration testing via Testcontainers (`NFR-07`). See the full rationale in
[§5–6](#5-technology-choices).

---

## 3. Component View

![Component View](../uml/rendered/component.png)

Inside `edu.psut.se.gp11.library`, the application uses **package-by-feature** combined with a
strict three-tier **layered architecture** (`Controller → Service → Repository`, `NFR-06`):

- **Controllers** handle HTTP routing, form binding, and Thymeleaf view selection — no business
  rules live here.
- **Services** enforce all domain logic and business rules (`BR-01`–`BR-10`) inside transactional
  boundaries (`NFR-03`).
- **Repositories** encapsulate Spring Data JPA queries against PostgreSQL (`NFR-04`).

### Feature packages and rollout status

| Package | Responsibility | Target Increment |
|---|---|---|
| `catalog` | Titles, authors, categories, physical copies, public search (`FR-01`–`FR-06`) | `v0.1.0` |
| `security` | Cross-cutting authentication, BCrypt, RBAC, staff accounts (`FR-09`, `FR-11`, `FR-12`, `NFR-01`) | `v0.2.0` |
| `member` | Member registration, search, renewal, suspension (`FR-07`, `FR-08`, `FR-10`) | `v0.2.0` |
| `circulation` | Checkouts, member eligibility, returns, overdue scheduler, lost copies, renewals (`FR-13`–`FR-21`) | `v0.3.0`–`v0.5.0` |
| `reservation` | FIFO reservation queues, hold readiness, hold-expiry scheduler (`FR-22`–`FR-26`) | `v0.6.0` |
| `fine` | Overdue/lost fine calculation, simulated payments, waivers (`FR-27`–`FR-30`) | `v0.7.0` |
| `notification` | Creates and shows due-soon, overdue and hold-ready notifications; simulated email adapter (`FR-31`). Hold-ready notices are requested by `reservation` (`FR-23`). | Not in `v1.0.0` (planned as `v0.8.0`) |
| `report` | Borrowing history, circulation/fine reports, CSV export (`FR-32`, `FR-33`) | Not in `v1.0.0` (planned as `v0.8.0`) |
| `config` | `LendingPolicy` values BR-01–BR-06, BR-09, BR-10 (read by circulation, reservation, fine); admin editing (`FR-34`) | Policy from `v0.3.0`; admin UI not in `v1.0.0` |

### Security design (v0.2.0)

Spring Security checks every request before a controller runs (`NFR-01`), see
[activity-login](../uml/rendered/activity-login.png). Hiding a menu entry is only for convenience; the server
rules below are the protection. An address that is in no row is refused.

| Address | Who may open it |
|---|---|
| `/`, `/catalog/**`, `/login`, `/css/**`, `/api/health`, `/error` (the error page) | Everyone (`FR-05`, `FR-06`) |
| `/account/**` | Every logged-in user (`FR-12`) |
| `/member/**` (from v0.3.0) | `MEMBER` |
| `/librarian/**` | `LIBRARIAN` |
| `/admin/**` | `ADMIN` |

An administrator does not get the librarian's pages: `requirements.md` gives that work to the librarian only.
Every form carries a CSRF token, which Thymeleaf adds automatically.

**Ending sessions:** the `SessionRegistry` lists the active sessions. Disabling an account marks its sessions
as ended, so the next request goes to the login page. Changing a password does the same for the user's other
sessions, and keeps the one where it was changed. `LoginUser` is compared by account id, because an email
can be changed and later used by another account.

**First administrator:** only an administrator can create staff accounts, so the first one cannot be created
in the application. At startup, if no administrator exists, `InitialAdminCreator` creates one from
`ADMIN_EMAIL` and `ADMIN_PASSWORD` in the local `.env` file, so no password is in Git (`NFR-10`). Docker Compose passes both values to the `app` container.

### Borrowing design (v0.3.0)

See [seq-checkout](../uml/rendered/seq-checkout.png),
[activity-checkout-eligibility](../uml/rendered/activity-checkout-eligibility.png) and
[state-loan](../uml/rendered/state-loan.png).

| Address | Page | Role |
|---|---|---|
| `/librarian/checkout` | Check out a copy (`FR-13`, `FR-14`) | `LIBRARIAN` |
| `/librarian/members/{id}/loans` | A member's active loans (`FR-16`) | `LIBRARIAN` |
| `/member/loans` | My loans (`FR-15`) | `MEMBER` |

The access rules of v0.2.0 already cover these addresses.

**Where each eligibility rule lives (UC-12):** `MemberService` checks suspended and expired (`BR-07`), so
`reservation` can use the same check without depending on `circulation`. `EligibilityService` in `circulation`
adds the loan limit (`BR-02`) and, from v0.7.0, unpaid fines (`BR-05`). Checkout and renewal call
`EligibilityService`.

**Two actions at the same moment (`NFR-03`):** checkout locks the member row and then the copy row
(`SELECT ... FOR NO KEY UPDATE`, sent by `@Lock(PESSIMISTIC_WRITE)`). A second checkout waits, and then sees the new state. The order is always member
first, copy second, so two checkouts cannot block each other forever. Every other action that changes a copy
must lock it first as well: changing its status by hand (`FR-04`), deactivating its title (`FR-02`), and later
the return. Otherwise a librarian who sets a copy to `DAMAGED` during a checkout could overwrite `ON_LOAN`. The
partial unique index `uq_loan_active_copy` is the second protection.

### Returns and overdue design (v0.4.0)

See [seq-return](../uml/rendered/seq-return.png), [seq-overdue-job](../uml/rendered/seq-overdue-job.png),
[seq-mark-lost](../uml/rendered/seq-mark-lost.png) and [state-loan](../uml/rendered/state-loan.png).

| Address | Page or action | Role |
|---|---|---|
| `/librarian/return` | Return a copy by barcode (`FR-17`) | `LIBRARIAN` |
| `/librarian/overdue` | Overdue loans (`FR-19`) | `LIBRARIAN` |
| `/librarian/overdue/check` (POST) | "Check now": run the overdue check (`FR-18`) | `LIBRARIAN` |
| `/librarian/loans/{loanId}/lost` (POST) | Mark a loan as lost (`FR-20`) | `LIBRARIAN` |

No migration is needed: V4 already created the return columns of `loan`.

**Locks (`NFR-03`):** return and mark-lost lock only the copy row, and then read its active loan. They change
nothing that depends on the member, so they do not lock the member row. Checkout locks the member first and the
copy second, so these actions cannot block each other forever.

**Overdue check:** `OverdueScheduler` calls `LoanService.markOverdueLoans()` every day at 00:05 and once when the
application starts. It is one `UPDATE` that changes only `ACTIVE` loans with a due date before today, so it can
run again safely. If a copy is returned at the same moment, PostgreSQL waits, checks the status again and
skips that loan.

**Later increments** add one call each, inside the same transaction: v0.6.0 in `returnCopy()` (hold, `FR-23`) and
v0.7.0 in `returnCopy()` and `markLost()` (fines, `FR-27`, `FR-28`).

### Renewal design (v0.5.0)

See [seq-renew](../uml/rendered/seq-renew.png) and [state-loan](../uml/rendered/state-loan.png).

| Address (POST) | Action | Role |
|---|---|---|
| `/member/loans/{loanId}/renew` | Renew one of my loans | `MEMBER` |
| `/librarian/loans/{loanId}/renew` | Renew any member's loan | `LIBRARIAN` |

The "Renew" button is on "My loans" and on the librarian's list of a member's loans. It is always shown, so that
a refused user learns the reason. The librarian's list also shows how often each loan was renewed, and by whom
and when the last time (`NFR-09`).

**Decision table of renewals** (`FR-21`). The rules are checked from R1 downwards and the first one that applies
gives the message. "-" means the value does not matter. Each row becomes a test.

| Row | Loan status | Suspended | Membership expired | Unpaid fines above 5.000 | Renewals used | Another member waiting | Result |
|---|---|---|---|---|---|---|---|
| R1 | `RETURNED` or `LOST` | - | - | - | - | - | "Only an active or overdue loan can be renewed" |
| R2 | `ACTIVE` / `OVERDUE` | yes | - | - | - | - | "Member is suspended" |
| R3 | `ACTIVE` / `OVERDUE` | no | yes | - | - | - | "Membership expired on \<date\>" |
| R4 (v0.7.0) | `ACTIVE` / `OVERDUE` | no | no | yes | - | - | "Unpaid fines of \<total\> JOD are above the limit of 5.000 JOD" |
| R5 | `ACTIVE` / `OVERDUE` | no | no | no | 2 | - | "Maximum renewals reached" |
| R6 (v0.6.0) | `ACTIVE` / `OVERDUE` | no | no | no | 0 or 1 | yes | "This title is reserved by another member" |
| R7 | `ACTIVE` / `OVERDUE` | no | no | no | 0 or 1 | no | Renewed: due today + 14, `ACTIVE` |

Before the table, a member who names another member's loan gets "access denied" (403). To check this and to know
what to lock, `LoanRepository.findRenewalTarget()` first reads only the member number, the member's account and
the barcode (`RenewalTarget`). The loan itself is read after the locks.

### Fines design (v0.7.0)

See [seq-fine-return](../uml/rendered/seq-fine-return.png), [seq-fine-payment](../uml/rendered/seq-fine-payment.png)
and [state-fine](../uml/rendered/state-fine.png).

| Address | Page or action | Role |
|---|---|---|
| `/member/fines` | My fines and balance (`FR-30`) | `MEMBER` |
| `/librarian/members/{id}/fines` | A member's fines, with pay and waive (`FR-29`) | `LIBRARIAN` |
| `/librarian/fines/{fineId}/payments` (POST) | Record a payment | `LIBRARIAN` |
| `/librarian/fines/{fineId}/waive` (POST) | Waive a fine | `LIBRARIAN` |

The tables `fine` and `payment` of [erd](../uml/rendered/erd.png) are created by
`V6__create_fine_and_payment_tables.sql`. `V5` is not used; reservations are `V7`.

**Fine amounts** (`BR-04`, `BR-08`): an overdue fine is `min(days late * 0.250, replacement price)` and a lost
copy costs the replacement price instead. An amount of 0 creates no fine. Money is `BigDecimal` with 3 decimals.
The outstanding amount is not stored: it is the fine amount minus its payments, and 0 when waived.

**Blocking** (`BR-05`): `EligibilityService` asks `FineService` for the member's unpaid total, so checkout and
renewal share one check. A total of exactly 5.000 JOD is allowed, 5.001 is refused.

**Packages:** `circulation` calls `FineService` after a return, after marking a loan lost and in the eligibility
check. The unpaid total is added up by the database (`FineRepository.sumOutstanding()`), without loading entities,
because checkout asks for it before the copy is locked. `FineService` calls no `circulation` service; `Fine` only refers to the `Loan` entity, to know the book and
the due date.

### Reservations design (v0.6.0)

See [seq-reservation](../uml/rendered/seq-reservation.png), [seq-return](../uml/rendered/seq-return.png),
[seq-hold-expiry](../uml/rendered/seq-hold-expiry.png),
[seq-reservation-checkout](../uml/rendered/seq-reservation-checkout.png),
[state-reservation](../uml/rendered/state-reservation.png) and
[activity-reservation](../uml/rendered/activity-reservation.png).

| Address | Page or action | Role |
|---|---|---|
| `/member/reservations` | My reservations, with status and place in the queue (`FR-25`) | `MEMBER` |
| `/member/titles/{titleId}/reserve` (POST) | Reserve a title (`FR-22`) | `MEMBER` |
| `/member/reservations/{reservationId}/cancel` (POST) | Cancel an own reservation (`FR-25`) | `MEMBER` |

The table `reservation` of [erd](../uml/rendered/erd.png) is created by `V7__create_reservation.sql`. `V5` is not used,
because `V6` was merged first.

**Rules** (`BR-06`, `BR-07`, `BR-09`): a member may reserve an active title without an `AVAILABLE` copy that they do not
have on loan, once per title and at most three at a time. The queue of a title is ordered by `created_at`, then `id`.
A returned copy is held for the first member for three days. When a hold is cancelled or expires, the copy goes to the
next member or back to `AVAILABLE`. A loan is not renewed while another member is waiting (`BR-03`).

**Locks** (`NFR-03`): reserving, returning, cancelling and expiring lock the title first, so the queue changes one step
at a time. The order is always member, title, copy. Checkout of a held copy needs only the copy: the other actions on
that hold lock the same copy.

**Limits:** `FR-23` also says that the member is notified. There is no `notification` package yet, so the member sees
"Ready to collect" on My reservations and the librarian sees for whom to keep the copy. A copy that becomes available
in another way (a new copy, or a damaged one that is repaired) is not held for the queue: only a return is (`FR-23`).

### Key dependencies between packages

Services call each other only in the directions shown in the component diagram:
`circulation` → `catalog` (copy status), `member` (`BR-07`), `security` (who lent the copy, `NFR-09`), `reservation` (allocate a hold on
return, `FR-23`), `fine` (overdue/lost fines, unpaid total) and `config` (policy); `reservation` → `member`
(`BR-07`), `notification` (hold-ready notice) and `config`; `fine` → `config`, `member` (the logged-in
member, `FR-30`) and `security` (who paid or waived, `NFR-09`); `member` → `security` (creates the `MEMBER`
account, `FR-07`). Hold allocation is a reservation responsibility; `notification` never decides
business outcomes, it only records and shows messages.

---

## 4. Deployment View

The system runs locally and for demonstration with a single command via **Docker Compose**
(`docker compose up`, satisfying `NFR-05`):

| Container | Image / Build | Port | Role |
|---|---|---|---|
| `app` | Built from project `Dockerfile` (JDK 21 + Spring Boot JAR) | `8080` | Runs the web UI, REST health endpoint (`/api/health`), business services, and internal scheduler. Connects to `db` over the internal Compose network using environment variables (no committed secrets, `NFR-10`). |
| `db` | `postgres:16-alpine` | `5432` | Runs PostgreSQL with a named Docker volume for persistence. Flyway automatically applies migrations when `app` starts on an empty database (`NFR-04`). |

For development and automated testing, `./mvnw verify` runs unit tests alongside Testcontainers
PostgreSQL integration tests without requiring a manually started database (`NFR-07`). Docker must be
running, because Testcontainers starts a temporary PostgreSQL in it.

## 5. Technology choices

| Concern | Choice | Reason |
|---|---|---|
| Language / runtime | Java 21 | LTS, course-familiar |
| Framework | Spring Boot 4.1 | Web + persistence + testing support |
| Build | Maven (wrapper) | Reproducible builds for every team member |
| Database | PostgreSQL | Realistic relational DB with constraints for data integrity (NFR-03/04) |
| Schema migrations | Flyway | Versioned, reproducible schema (NFR-04) |
| Persistence | Spring Data JPA (Hibernate) | Standard ORM; repositories per aggregate |
| UI | Thymeleaf (server-rendered HTML) | One deployable, Java-only, simplest to explain; UI is not the grading focus |
| Security | Spring Security, BCrypt | Role-based authorisation (NFR-01) |
| Tests | JUnit 5, Mockito, Spring Boot Test, Testcontainers (PostgreSQL) | Unit + integration tests against the real DB engine (NFR-07) |
| Local run | Docker Compose (app + PostgreSQL) | One-command start (NFR-05) |

## 6. Design decisions log

| Date | Decision | Reason | Affected diagrams |
|---|---|---|---|
| 2026-11-17 | Spring Boot + Maven skeleton; tests in `tests/java` | Match mandatory repo layout | — |
| 2026-11-19 | Thymeleaf server-rendered UI instead of a separate SPA | Single container, simpler architecture and demo | C4 L2, component |
| 2026-11-19 | PostgreSQL in all environments (no embedded H2); Testcontainers for tests; Docker Compose for local run | Same DB engine everywhere avoids dialect surprises; realistic deployment view | C4 L2, deployment |
| 2026-11-19 | Business rules BR-01–BR-10 stored as configuration (`library.policy.*`) | Change policy without code changes (A6, FR-34) | class-domain |
| 2026-11-19 | Package-by-feature: `catalog`, `member`, `security`, `circulation`, `reservation`, `fine`, `notification`, `report` | Each increment maps to one package; easy traceability | component |
| 2026-11-21 | Added `config` package for `LendingPolicy` (FR-34), stored as a one-row `lending_policy` table seeded from `library.policy.*` defaults | Policy is used by circulation, reservation and fine, so it does not belong in `report`; matches `class-domain` and `erd` (Task D review) | component, class-domain, erd |
| 2026-11-21 | Hold allocation (FR-23) placed in `reservation`; `notification` only sends the notice | Business decision belongs with the reservation queue (Task B review) | component |
| 2026-12-30 | Docker Compose and Spring Boot read the same local `.env` file; Hibernate only validates the schema (`ddl-auto=validate`) | One place for the password and none in Git (NFR-10); only Flyway may change the schema (NFR-04) | — |
| 2026-12-30 | Every ISBN is stored as ISBN-13 without hyphens; an ISBN-10 is converted first | Both forms mean the same book, so the unique constraint also stops adding it twice (FR-01) | — |
| 2026-12-30 | Index on `book_copy.title_id` (`V2__add_catalog_index.sql`) | Search counts copies per title; PostgreSQL does not index foreign keys by itself (NFR-02) | erd |
| 2026-12-30 | Authors and categories are created when the librarian types a new name, and reused when the name exists (upper/lower case ignored) | No requirement asks for separate author and category pages. Limitation: two different authors with the same name share one record | — |
| 2026-12-30 | Login with a form and a server session, using Spring Security | Fits server-rendered pages; the server can end a session at once, which is harder with tokens (FR-09, FR-11) | seq-member-login, activity-login |
| 2026-12-30 | A new account gets a random temporary password, shown once to the person who creates it | Email is only simulated, so it cannot be sent. Limitation: the user is asked, but not forced, to change it (FR-12) | seq-member-register |
| 2026-12-30 | The first administrator is created at startup from the local `.env` file | Only an administrator can create staff accounts (FR-11), and no password may be in Git (NFR-10) | component |
| 2026-12-30 | A suspended or expired member can still log in; only a disabled account cannot | BR-07 forbids borrowing, renewing and reserving, not seeing one's own loans and fines | class-domain |
| 2026-12-30 | Member numbers (`M-000001`) come from a PostgreSQL sequence | Two librarians registering at the same moment never get the same number (FR-07) | erd, seq-member-register |
| 2026-12-30 | Emails are stored in lower case | The unique constraint then also stops `Ali@x.com` and `ali@x.com` (FR-07, FR-09) | erd |
| 2026-12-30 | The password limit is 72 bytes, not 72 characters | BCrypt cannot use more than 72 bytes, and an Arabic letter takes 2 (Ibrahim's review of PR #11, FR-12) | — |
| 2026-12-30 | An inactive title cannot be edited, and a copy is changed only through its own title | Same rule as for adding copies; found in Ibrahim's review of PR #10 (FR-02, FR-04) | — |
| 2026-12-30 | A request with the zero character (`%00`) is refused with error 400 before it reaches a controller | PostgreSQL cannot store it, so it caused error 500 (Ibrahim's review of PR #10, NFR-01) | — |
| 2026-12-31 | The starting lending-policy values are inserted by the V4 migration, not read from `library.policy.*` settings. Replaces that part of the two decisions of 2026-11-19 and 2026-11-21 | The values are in one place, the table, which is also what the administrator edits (FR-34). With settings, someone could change the file and nothing would happen | erd, class-domain |
| 2026-12-31 | Checkout locks the member row, then the copy row; other changes to a copy lock it too | Prevents lending a copy twice, a sixth loan, and overwriting `ON_LOAN` when two people work at the same moment (NFR-03, BR-02) | seq-checkout |
| 2026-12-31 | BR-07 is checked in `member`; the full check is `EligibilityService` in `circulation` | `reservation` needs only BR-07. If it called `circulation`, the two packages would depend on each other | component, seq-checkout |
| 2026-12-31 | A copy of a deactivated title cannot be lent | FR-02 forbids deactivating a title with a copy on loan, so lending one afterwards would break the same rule (FR-13) | activity-checkout-eligibility |
| 2026-12-31 | When several rules fail, only the first is shown | One clear message; FR-13 asks for the reason. Limitation: a second problem is seen only after the first is solved | activity-checkout-eligibility |
| 2026-12-31 | Changing a password ends the user's other sessions | Nobody may stay logged in with the old password (Ibrahim's review of PR #12, FR-12, NFR-01) | — |
| 2026-12-31 | The overdue check runs at 00:05, once when the application starts, and with a "Check now" button | A laptop is usually off at midnight, and the demo cannot wait for it (FR-18) | seq-overdue-job |
| 2026-12-31 | The overdue list shows loans with status `OVERDUE`; days late are always calculated from the due date | One status for the list, and a late return is correct even before the check has run (FR-17, FR-19) | seq-overdue-job, seq-return |
| 2026-12-31 | A loan is marked lost by its id, and only while it is still the copy's active loan | On an old page the copy may already be lent to someone else, whose loan must not change (FR-20) | seq-mark-lost |
| 2026-12-31 | `returned_by` and `returned_at` store who closed a loan and when, also when it is lost; `return_date` is then empty | NFR-09 without a new migration; the copy never came back, so there is no return date | class-domain, erd |
| 2026-12-31 | `Loan.renew()` also receives today's date and the account that renews | The loan must store who renewed and when (NFR-09), and tests can choose the date | class-domain, seq-renew |
| 2026-12-31 | Renewal locks the member row, then the copy row, then reads the loan | Same order as checkout: two clicks cannot both use the last renewal, and a return cannot run in between | seq-renew |
| 2026-12-31 | Renewing an overdue loan is allowed and creates no fine for the days already late (FR-21, BR-04: a fine is created at return). Kept for now | Decided by Bashar Makahleh: changing it needs a new FR-21 and there is no time. The team should still be told | seq-renew, state-loan |
| 2026-12-31 | A late return is found from the dates, not from the status `OVERDUE` | The daily job may not have run yet, and the member still owes the days | seq-fine-return |
| 2026-12-31 | The outstanding amount is calculated from the payments, not stored | One value cannot disagree with the payments | erd, class-domain |
| 2026-12-31 | A payment or waiver locks the fine row | Two librarians cannot together take more than is owed | seq-fine-payment |
| 2026-12-31 | `fine` refers to the `Loan` entity although `circulation` calls `FineService` | The class diagram links a fine to its loan; no two services call each other | component, class-domain |
| 2026-12-31 | When a lost copy turns up, the librarian waives its fine by hand; a paid fine is not refunded | Decided by Bashar Makahleh. Waiving already exists, so no new requirement is needed | seq-fine-payment, state-fine |

| 2026-12-31 | Reservations use a FIFO queue per title. A returned or expired hold is allocated to the oldest WAITING reservation; a READY reservation holds its copy for three days. A member may have one active reservation per title and at most three active reservations overall | Preserves first-come-first-served order and enforces BR-06 and BR-09. The notification of FR-23 is left out: the member sees the hold on the page My reservations | erd, seq-reservation, state-reservation, seq-hold-expiry |
| 2026-12-31 | The queue of a title is protected by locking the title row, before the copy | Without it, a member could join the queue just as the last copy comes back, and wait although the copy is on the shelf | seq-reservation, seq-return, seq-hold-expiry |
