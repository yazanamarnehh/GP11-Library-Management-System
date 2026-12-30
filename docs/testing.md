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

## Results per increment

### v0.0.0

`./mvnw verify` — 2 tests, 0 failures (see the prompt record for the run).

### v0.1.0 (in progress)

`./mvnw verify` on 2026-12-30 — 6 tests, 0 failures. Docker must be running for the integration tests.
