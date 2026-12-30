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
| `CatalogIntegrationTest` (10 tests) | Integration | FR-01–FR-06, NFR-02 | `catalog` package, pages and PostgreSQL | v0.1.0 | Pass |
| `SessionCookieTest` (1 test) | System | NFR-01 (session id not in the address) | Running server and PostgreSQL | v0.1.0 | Pass |

## Results per increment

### v0.0.0

`./mvnw verify` — 2 tests, 0 failures (see the prompt record for the run).

### v0.1.0 (in progress)

`./mvnw verify` on 2026-12-30 — 6 tests, 0 failures (walking skeleton, PR #9).

`./mvnw verify` on 2026-12-30 — 65 tests, 0 failures (catalog). `CatalogService` line coverage: 95 %
(54 of 57 lines, measured once with JaCoCo; the NFR-07 target is 70 %).

Docker must be running for the integration and system tests.
