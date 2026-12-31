# GP11 — Library Management System

## Group information

| | |
|---|---|
| Group | **11** |
| Case study | Library Management System |
| Course | Software Engineering (CS13477) — PSUT, Fall 2026 |
| Instructor | Dr. Samer El Kababji |

| Student name | Student ID |
|---|---|
| Yazan Amarneh | 20230665 |
| Bashar Makahleh | 20230318 |
| Ibrahim Hammoudeh | 20230761 |
| Abdalrahman Abu Zahra | 20210833 |

## Project overview

- **Purpose:** manage a library's books/resources, members, borrowing, returns, reservations,
  renewals, due dates and fines.
- **Expected final outcome:** a functional web application for catalog search and circulation
  workflows, with librarian administration and member functions.
- **Not in v1.0.0:** notifications (also the one of FR-23), borrowing history, reports and policy settings (FR-31–FR-34). Payments are simulated.
- **Technology:** Java 21, Spring Boot 4.1, Maven; implementation through Claude Code (Agentic AI);
  diagrams in PlantUML/Mermaid/draw.io.

### Run it

Requires JDK 21+ and Docker Desktop (for the database and the tests).

#### 1. Set up the database (first time only)

For a demo, do steps 1 and 2 here, then go to "Run everything with one command" below.

1. From the project root, copy the settings template (works in PowerShell, Git Bash, macOS and Linux):

   ```bash
   cp config/.env.example .env
   ```

2. Open the new `.env` file and replace `change-me` with your own password. Use
   **letters and numbers only**: Docker and Spring can read symbols such as `$` and `\` differently.
3. Start PostgreSQL and check that its status says `healthy`:

   ```bash
   docker compose up -d db
   docker compose ps
   ```

**About the password**

- **You choose it.** It protects only the database on your own computer, so there is no team password
  to ask for, and teammates' passwords do not need to match.
- **Never commit it.** Git ignores `.env`. Leave `config/.env.example` as it is: it is the shared
  template and must not contain a real password.
- **Choose it before the first start.** PostgreSQL saves the password when it creates the database, so
  editing `.env` later does not change it. If you forgot or changed it, reset the database. This
  **deletes all data in your local database**:

  ```bash
  docker compose down -v
  docker compose up -d db
  ```

To stop the database and keep its data, run `docker compose down` (without `-v`).

#### 2. Build and run the app

Keep Docker Desktop running. The tests start their own temporary PostgreSQL, so they never touch your
data. The app uses the database from step 1 and reads the password from the same `.env` file, so run it
from the project root.

```bash
./mvnw verify            # build and run all tests (Windows: mvnw.cmd verify)
./mvnw spring-boot:run   # start the app, then open http://localhost:8080/api/health
```

If the app stops with `password authentication failed for user "library"`, either `.env` is missing from
the project root, or its password was changed after the first start (see "About the password" above).

When the app starts, Flyway creates or updates the tables using the SQL files in
`src/main/resources/db/migration/`. **Never edit a migration that is already pushed**, or the app will
refuse to start for everyone who has run it. Add a new file with the next number instead (`V2__...sql`).

#### Run everything with one command (demo)

This builds the app and starts it together with PostgreSQL (NFR-05). It needs only Docker Desktop and the
`.env` file, not Java:

```bash
docker compose up -d --build
```

Then open http://localhost:8080 and log in as described in "First login" below.
Stop an app started with `./mvnw spring-boot:run` first, because both use
port 8080.

#### First login

1. Before the first start, set `ADMIN_EMAIL` and `ADMIN_PASSWORD` (at least 8 characters) in `.env`. If your
   `.env` is from v0.1.0, copy these two lines from `config/.env.example`.
2. Start the app. It creates this administrator if there is none yet.
3. Log in as the administrator and create a librarian under "Staff accounts". Write down the temporary
   password, because it is shown only once.
4. Log in as the librarian to manage titles, register members, lend books under "Check out" and take them back
   under "Return". Late loans are under "Overdue". A member sees their books under "My loans".

#### Load the demo books (optional)

The catalog starts empty. After the app has started once (it creates the tables), load a few invented books:

```bash
docker compose exec db psql -U library -d library -f data/demo-catalog.sql
```

Run it once only: a second time it stops with a "duplicate key" error and changes nothing.

## Architecture and diagrams

| Diagram | Description |
|---|---|
| [C4 System Context](uml/c4-context.puml) | High-level actors (Guest, Member, Librarian, Admin) and simulated Email Service |
| [C4 Container](uml/c4-container.puml) | Spring Boot/Thymeleaf web application (with internal scheduler) and PostgreSQL |
| [Component View](uml/component.puml) | Feature packages with Controller → Service → Repository layers, key dependencies and cross-cutting security |
| [Use case diagram](uml/use-case.puml) (3 pages) | All actors and use cases UC-01–UC-32 with include/extend; descriptions in [docs/use_cases.md](docs/use_cases.md) |
| [Sequence: catalog search](uml/seq-catalog-search.puml) | Guest searches the catalog; controller → service → repository → PostgreSQL (FR-05) |
| [Sequence: add copy](uml/seq-catalog-add-copy.puml) | Librarian adds a copy, including the duplicate-barcode error (FR-03) |
| [Sequence: log in](uml/seq-member-login.puml) | Login with email and password, one message for every failure (FR-09) |
| [Sequence: register member](uml/seq-member-register.puml) | Member and account created together, with a temporary password (FR-07) |
| [Activity: login and authorisation](uml/activity-login.puml) | How every request is checked for login and role (FR-09, NFR-01) |
| [Sequence: check out copy](uml/seq-checkout.puml) | Checks, row locks and the new loan in one transaction (FR-13, FR-14, NFR-03) |
| [Sequence: renew loan](uml/seq-renew.puml) | Renewal checks, locks and the new due date (FR-21, BR-03) |
| [Sequence: fine on return or loss](uml/seq-fine-return.puml) | Overdue and lost-copy fines (FR-27, FR-28) |
| [Sequence: payment and waiver](uml/seq-fine-payment.puml) | Librarian records a payment or waives a fine (FR-29) |
| [Activity: reservation](uml/activity-reservation.puml) | From reservation to collection, with member, librarian and system (FR-22–FR-26) |
| [Sequence: reserve and cancel](uml/seq-reservation.puml) | Checks, locks and the queue (FR-22, FR-25, BR-09) |
| [Sequence: expire holds](uml/seq-hold-expiry.puml) | Hourly job; the copy goes to the next member (FR-24, BR-06) |
| [Sequence: check out held copy](uml/seq-reservation-checkout.puml) | Only the member of the hold can borrow it (FR-26) |
| [Reservation state diagram](uml/state-reservation.puml) | `WAITING` to `FULFILLED`, `CANCELLED` or `EXPIRED` |
| [Fine state diagram](uml/state-fine.puml) | `UNPAID` to `PAID` or `WAIVED` (FR-29) |
| [Activity: checkout checks](uml/activity-checkout-eligibility.puml) | Every check before a copy is lent, with its message (BR-02, BR-07) |
| [Sequence: return copy](uml/seq-return.puml) | The loan is closed and the copy becomes available in one transaction (FR-17, NFR-03) |
| [Sequence: overdue check](uml/seq-overdue-job.puml) | Daily job, "Check now" button and the overdue list (FR-18, FR-19) |
| [Sequence: mark copy lost](uml/seq-mark-lost.puml) | Loan and copy become `LOST`; an old page is refused (FR-20) |
| [Domain class diagram](uml/class-domain.puml) | Principal domain classes, enums, associations and multiplicities |
| [ERD](uml/erd.puml) | PostgreSQL tables, keys, unique constraints and audit columns |
| [BookCopy state diagram](uml/state-book-copy.puml) | Lifecycle of a copy (`AVAILABLE` … `WITHDRAWN`) with FR-labelled transitions |
| [Loan state diagram](uml/state-loan.puml) | Lifecycle of a loan (`ACTIVE` … `LOST`) with FR-labelled transitions |

## Repository structure

| Folder | Contents |
|---|---|
| `docs/` | Requirements, incremental plan, architecture, AI log, traceability, testing |
| `uml/` | Editable diagram sources; exports in `uml/rendered/` |
| `src/` | Spring Boot application source (generated/maintained via Agentic AI) |
| `tests/` | Automated tests (unit, component, integration, system) |
| `prompts/` | Markdown records of every agent task |
| `data/` | Small synthetic sample data |
| `config/` | Configuration samples |
| `.claude/`, `CLAUDE.md` | Shared Claude Code rules, skills and hooks for the team |

## Incremental development

| Version | Capability introduced |
|---|---|
| v0.0.0 | Repository bootstrap (structure, Spring Boot skeleton, Claude rules) — not tagged |
| v0.1.0-design | System analysis and Catalog design: requirements FR-01–FR-34, NFR, BR; increment plan to v1.0.0; C4 L1/L2, component view, use cases, domain class diagram, ERD, BookCopy state diagram, catalog sequence diagrams |
| v0.1.0 | Catalog: titles, copies, search with availability; PostgreSQL, Flyway and Docker Compose |
| v0.2.0-design | Members and security design: UC-05–UC-10, login and register sequences, login activity, page access rules |
| v0.2.0 | Members and security: login, roles, staff accounts, password change; register, search, edit, renew and suspend members |
| v0.3.0-design | Borrowing design: UC-11–UC-14, checkout sequence, checkout checks, loan states, lending policy table |
| v0.3.0 | Borrowing: check out by member number and barcode, eligibility rules, "My loans", a member's loans |
| v0.3.1 | Fix: changing a password ends the user's other sessions |
| v0.4.0-design | Returns and overdue design: UC-15–UC-18, return, overdue check and mark-lost sequences |
| v0.4.0 | Returns and overdue: return by barcode, daily overdue check, list of overdue loans, mark a copy as lost |
| v0.5.0-design | Renewals design: UC-19, renewal sequence diagram and decision table |
| v0.5.0 | Renewals: members renew their own loans, librarians any loan, at most twice |
| v0.7.0-design | Fines design: UC-25 to UC-28, fine sequences and states, block above 5.000 JOD |
| v0.6.0 | Reservations: queue, holds, expiry and cancelling (FR-22 to FR-26) |
| v0.7.0 | Fines: late return and lost copy, payments and waivers, "My fines", block above 5.000 JOD |
| v1.0.0 | Integrated release of v0.1.0 to v0.7.0. Notifications, borrowing history, reports and policy settings (v0.8.0) are not included |

Full plan: [docs/incremental_development_plan.md](docs/incremental_development_plan.md)

## Contributions

| Member | Main responsibility | Commits |
|---|---|---|
| Yazan Amarneh | Requirements and plan; v0.1.0 catalog; v0.2.0 members and security; v0.3.1 fix; v0.6.0 reservations (code); v1.0.0 release | 21 |
| Ibrahim Hammoudeh | Use cases; v0.3.0 borrowing; v0.4.0 returns and overdue | 18 |
| Bashar Makahleh | C4 architecture and component view; v0.5.0 renewals; v0.7.0 fines | 35 |
| Abdalrahman Abu Zahra | Domain model, ERD, copy state diagram; v0.6.0 reservations (first design) | 4 |
