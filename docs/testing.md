# Testing — GP11

All automated tests live in `tests/java` (configured as Maven's test source directory) and run with
`./mvnw verify`. Every test is classified and linked to the requirement(s) and module(s) it verifies.

## Test levels

| Level | Meaning in this project |
|---|---|
| Unit | One class in isolation (no Spring context, collaborators mocked) |
| Component | One Spring slice/module (e.g. a controller with MockMvc, a repository with a test DB) |
| Integration | Several modules together through the full Spring context and database |
| System / end-to-end | A complete use case through the HTTP API or UI |

## Test inventory

| Test | Level | Requirement(s) | Module(s) | Version | Result |
|---|---|---|---|---|---|
| `HealthControllerTest` | Unit | — (bootstrap) | `health.HealthController` | v0.0.0 | Pass |
| `LibraryApplicationTests.contextLoads` | Integration | NFR-07 | Whole Spring context with PostgreSQL (Testcontainers) | v0.0.0, updated v0.1.0 | Pass |
| `DatabaseConnectionTest.connectsToPostgres16` | Integration | NFR-04, NFR-07 | Database connection (`application.properties`, `pom.xml`) | v0.1.0 | Pass |
| `CatalogMigrationTest` (3 tests) | Integration | NFR-04; database rules of FR-01 (unique ISBN) and FR-03 (unique barcode) | `db/migration/V1__create_catalog_tables.sql` | v0.1.0 | Pass |
| `IsbnTest` (16 cases) | Unit | FR-01 | `catalog.Isbn` | v0.1.0 | Pass |
| `BookCopyTest` (22 cases) | Unit | FR-03, FR-04, FR-13, FR-17, FR-20 | `catalog.BookCopy` | v0.1.0, updated v0.4.0 | Pass |
| `TitleTest` (4 cases) | Unit | FR-02, FR-05 | `catalog.Title` | v0.1.0 | Pass |
| `CatalogServiceTest` (6 tests) | Unit | FR-03, FR-04, FR-05 | `catalog.CatalogService` (repositories mocked) | v0.1.0 | Pass |
| `CatalogControllerTest` (8 tests) | Component | FR-01, FR-05, FR-06 | `catalog.CatalogController` and pages (service mocked) | v0.1.0 | Pass |
| `CatalogIntegrationTest` (12 tests) | Integration | FR-01–FR-06, NFR-02 | `catalog` package, pages and PostgreSQL | v0.1.0, updated v0.2.0 | Pass |
| `WebServerTest` (3 tests; `SessionCookieTest` in v0.1.0) | System | NFR-01 (session id not in the address, error pages for guests, `%00` refused) | Running server and PostgreSQL | v0.1.0, updated v0.2.0 | Pass |
| `PasswordRulesTest` (3 tests) | Unit | FR-12 | `security.PasswordRules` | v0.2.0 | Pass |
| `LoginUserTest` (2 tests) | Unit | FR-11 | `security.LoginUser` | v0.2.0 | Pass |
| `UserAccountServiceTest` (7 tests) | Unit | FR-07, FR-11, FR-12, NFR-01 | `security.UserAccountService` (repository mocked) | v0.2.0 | Pass |
| `InitialAdminCreatorTest` (3 tests) | Unit | FR-11 | `security.InitialAdminCreator` (service mocked) | v0.2.0 | Pass |
| `PageAccessTest` (64 cases) | Integration | FR-09, NFR-01 | `security.SecurityConfig`: every role on the other roles' pages | v0.2.0, updated v0.6.0 | Pass |
| `LoginIntegrationTest` (8 tests) | Integration | FR-09, FR-11, FR-12 | `security` package, pages and PostgreSQL | v0.2.0, updated v0.3.1 | Pass |
| `MemberTest` (2 tests) | Unit | FR-08, BR-07 | `member.Member` | v0.2.0 | Pass |
| `MemberIntegrationTest` (9 tests) | Integration | FR-07, FR-08, FR-10 | `member` package, pages and PostgreSQL | v0.2.0 | Pass |
| `MemberServiceTest` (2 tests) | Unit | FR-13, BR-07 | `member.MemberService.requireEligible()` | v0.3.0 | Pass |
| `LendingPolicyTest` (7 cases) | Unit | FR-14, FR-21, FR-27, BR-01, BR-03, BR-04 | `config.LendingPolicy` | v0.3.0, updated v0.7.0 | Pass |
| `LoanTest` (8 tests) | Unit | FR-14, FR-15, FR-17, FR-19–FR-21, BR-03, NFR-09 | `circulation.Loan` | v0.3.0, updated v0.5.0 | Pass |
| `EligibilityServiceTest` (7 cases) | Unit | FR-13, FR-21, BR-02, BR-05, BR-07 | `circulation.EligibilityService` (services mocked) | v0.3.0, updated v0.7.0 | Pass |
| `LoanServiceTest` (1 test) | Unit | NFR-03 | `circulation.LoanService` when the database index refuses the loan | v0.3.0 | Pass |
| `LoanMigrationTest` (6 cases) | Integration | NFR-03, NFR-04, BR-01–BR-10 (starting values) | `db/migration/V4__...sql` | v0.3.0 | Pass |
| `BorrowingIntegrationTest` (18 cases) | Integration | FR-13–FR-16, NFR-09 | `circulation` package, pages and PostgreSQL | v0.3.0, updated v0.6.0 | Pass |
| `CheckoutConcurrencyTest` (4 tests) | Integration | NFR-03, BR-02 | Checkout at the same moment as a second checkout, a status change or a deactivation | v0.3.0 | Pass |
| `OverdueSchedulerTest` (2 tests) | Component | FR-18 | `circulation.OverdueScheduler`: runs at 00:05 and at the start (service mocked) | v0.4.0 | Pass |
| `ReturnIntegrationTest` (18 cases) | Integration | FR-17–FR-20, FR-27, FR-28, NFR-09 | `circulation` package, pages and PostgreSQL | v0.4.0, updated v0.7.0 | Pass |
| `ReturnConcurrencyTest` (4 tests) | Integration | FR-17, FR-18, FR-20, NFR-03 | Return at the same moment as a second return, "mark as lost", a checkout or the overdue check | v0.4.0 | Pass |
| `RenewalIntegrationTest` (9 tests) | Integration | FR-21, BR-03, BR-07, NFR-01, NFR-09 | `circulation` package, pages and PostgreSQL; one test per decision table row | v0.5.0 | Pass |
| `RenewalConcurrencyTest` (2 tests) | Integration | FR-21, BR-03, NFR-03 | A renewal at the same moment as a second renewal or a return | v0.5.0 | Pass |
| `FineTest` (11 cases) | Unit | FR-29, NFR-09 | `fine.Fine`: payments, waivers, outstanding amount | v0.7.0 | Pass |
| `FineIntegrationTest` (17 cases) | Integration | FR-27–FR-30, BR-04, BR-05, BR-08, NFR-01 | `fine` package, pages and PostgreSQL | v0.7.0 | Pass |
| `FineConcurrencyTest` (1 test) | Integration | FR-29, NFR-03 | Two payments of the same fine at the same moment | v0.7.0 | Pass |
| `ReservationTest` (5 tests) | Unit | FR-22–FR-26, BR-06 | `reservation.Reservation` | v0.6.0 | Pass |
| `ReservationIntegrationTest` (17 tests) | Integration | FR-22–FR-26, BR-03, BR-06, BR-07, BR-09, NFR-01 | `reservation` package, checkout, return, renewal, pages and PostgreSQL | v0.6.0 | Pass |
| `ReservationConcurrencyTest` (3 tests) | Integration | FR-22, FR-23, FR-25, NFR-03 | Return at the same moment as a reservation or a cancellation | v0.6.0 | Pass |

## Results per increment

### v0.0.0

`./mvnw verify` — 2 tests, 0 failures (see the prompt record for the run).

### v0.1.0

`./mvnw verify` on 2026-12-30 — 6 tests, 0 failures (walking skeleton, PR #9).

`./mvnw verify` on 2026-12-30 — 65 tests, 0 failures (catalog). `CatalogService` line coverage: 95 %
(54 of 57 lines, measured once with JaCoCo; the NFR-07 target is 70 %).

### v0.2.0

`./mvnw verify` on 2026-12-30 — 136 tests, 0 failures. Line coverage of the services (measured once with
JaCoCo): `MemberService` 100 % (25 of 25), `UserAccountService` 93 % (56 of 60), `LoginUserService` 100 %
(6 of 6), `CatalogService` 97 % (60 of 62).

### v0.3.0

`./mvnw verify` on 2026-12-31 — 182 tests, 0 failures. With the row locks removed in a separate copy, 3 of the 4
`CheckoutConcurrencyTest` tests fail, so the tests do find the error.

### v0.3.1

`./mvnw verify` on 2026-12-31 — 183 tests, 0 failures. Without the fix, the new test in `LoginIntegrationTest`
fails, so it does find the error. After merging `dev` (with v0.4.0, v0.5.0 and
v0.7.0): 288 tests, 0 failures.

### v0.4.0

`./mvnw verify` on 2026-12-31 — 224 tests, 0 failures. With the row lock on the copy removed in a separate copy, 3 of
the 4 `ReturnConcurrencyTest` tests fail, so the tests do find the error. The fourth (overdue check) needs no copy
lock: the `UPDATE` itself waits for the return.

### v0.5.0

`./mvnw verify` on 2026-12-31 — 244 tests, 0 failures. The first run failed one test
(`ReturnIntegrationTest.onlyTheLibrarianSeesTheLostButton`): members could see "Mark as lost" on "My loans". The
template was fixed. With the row locks removed in a separate copy, both `RenewalConcurrencyTest` tests fail, so the
tests do find the error.

### v0.6.0

`./mvnw verify` on 2026-12-31 — 317 tests, 0 failures. The first run failed one test
(`BorrowingIntegrationTest.copyThatIsNotAvailableIsRefused`): a held copy now has its own message at checkout, so the
test was changed.

### v0.7.0

`./mvnw verify` on 2026-12-31 — 287 tests, 0 failures. The return tests now also expect the fine in the message.
With the row lock on the fine removed in a separate copy, `FineConcurrencyTest` fails, so the test does find the error.

### v1.0.0

`./mvnw verify` on 2026-12-31 — 317 tests, 0 failures.

Manual walkthrough with Docker Compose on the same day, with synthetic data. An existing database was upgraded
(migrations V6 and V7 ran). The librarian checked out a copy (due 14 days later) and returned a copy that was 11 days
late: the page showed a fine of 2.750 JOD (BR-04). Two members reserved a title and saw their places in the queue; the
returned copy was held for the first one, refused to another member, passed on when the first one cancelled, and
checked out to the second one (FR-22, FR-23, FR-25, FR-26). There is no automated browser test.

Docker must be running for the integration and system tests.
