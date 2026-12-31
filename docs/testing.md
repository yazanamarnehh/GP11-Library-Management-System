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
| `BookCopyTest` (14 cases) | Unit | FR-03, FR-04 | `catalog.BookCopy` | v0.1.0 | Pass |
| `TitleTest` (4 cases) | Unit | FR-02, FR-05 | `catalog.Title` | v0.1.0 | Pass |
| `CatalogServiceTest` (6 tests) | Unit | FR-03, FR-04, FR-05 | `catalog.CatalogService` (repositories mocked) | v0.1.0 | Pass |
| `CatalogControllerTest` (8 tests) | Component | FR-01, FR-05, FR-06 | `catalog.CatalogController` and pages (service mocked) | v0.1.0 | Pass |
| `CatalogIntegrationTest` (12 tests) | Integration | FR-01–FR-06, NFR-02 | `catalog` package, pages and PostgreSQL | v0.1.0, updated v0.2.0 | Pass |
| `WebServerTest` (3 tests; `SessionCookieTest` in v0.1.0) | System | NFR-01 (session id not in the address, error pages for guests, `%00` refused) | Running server and PostgreSQL | v0.1.0, updated v0.2.0 | Pass |
| `PasswordRulesTest` (3 tests) | Unit | FR-12 | `security.PasswordRules` | v0.2.0 | Pass |
| `LoginUserTest` (2 tests) | Unit | FR-11 | `security.LoginUser` | v0.2.0 | Pass |
| `UserAccountServiceTest` (7 tests) | Unit | FR-07, FR-11, FR-12, NFR-01 | `security.UserAccountService` (repository mocked) | v0.2.0 | Pass |
| `InitialAdminCreatorTest` (3 tests) | Unit | FR-11 | `security.InitialAdminCreator` (service mocked) | v0.2.0 | Pass |
| `PageAccessTest` (34 cases) | Integration | FR-09, NFR-01 | `security.SecurityConfig`: every role on the other roles' pages | v0.2.0 | Pass |
| `LoginIntegrationTest` (7 tests) | Integration | FR-09, FR-11, FR-12 | `security` package, pages and PostgreSQL | v0.2.0 | Pass |
| `MemberTest` (2 tests) | Unit | FR-08, BR-07 | `member.Member` | v0.2.0 | Pass |
| `MemberIntegrationTest` (9 tests) | Integration | FR-07, FR-08, FR-10 | `member` package, pages and PostgreSQL | v0.2.0 | Pass |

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

Docker must be running for the integration and system tests.
