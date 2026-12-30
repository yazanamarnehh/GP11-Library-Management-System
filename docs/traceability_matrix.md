# Traceability Matrix — GP11

Requirement → design → implementation → test. Status: **Planned** (in plan only) → **Designed**
(UML merged) → **Implemented** (code merged) → **Verified** (tests pass). Update the row in the same
branch that changes its status.

| Requirement ID | Use Case / Design Element | Increment / Version | Implementation Module(s) | Test(s) | Status |
|---|---|---|---|---|---|
| — | Health endpoint (technical, bootstrap) | v0.0.0 | `src/main/java/edu/psut/se/gp11/library/health/HealthController.java` | `tests/java/edu/psut/se/gp11/library/health/HealthControllerTest.java` | Verified |
| FR-01 | UC-03 Manage titles; `Title`, `Author`, `Category`; `class-domain`, `erd`, `component` | v0.1.0 | planned: `catalog` (`CatalogController`, `CatalogService`, `TitleRepository`) | planned | Designed (v0.1.0-design) |
| FR-02 | UC-03 Manage titles; `Title.canDeactivate()`; `class-domain`, `component` | v0.1.0 | planned: `catalog` (`CatalogService`, `TitleRepository`) | planned | Designed (v0.1.0-design) |
| FR-03 | UC-04 Manage copies; `BookCopy`; `class-domain`, `erd`, `state-book-copy`, `seq-catalog-add-copy` | v0.1.0 | planned: `catalog` (`CatalogService`, `BookCopyRepository`) | planned | Designed (v0.1.0-design) |
| FR-04 | UC-04 Manage copies; `state-book-copy` | v0.1.0 | planned: `catalog` (`CatalogService`, `BookCopy.changeStatus()`) | planned | Designed (v0.1.0-design) |
| FR-05 | UC-01 Search catalog; `seq-catalog-search`, `Title.availableCopyCount()` | v0.1.0 | planned: `catalog` (`CatalogController`, `CatalogService`, `TitleRepository`) | planned | Designed (v0.1.0-design) |
| FR-06 | UC-02 View title details; `Title`, `BookCopy` | v0.1.0 | planned: `catalog` (`CatalogController`, `CatalogService`) | planned | Designed (v0.1.0-design) |
| FR-07 | UC Register member; `Member`, `UserAccount`; `class-domain`, `erd` | v0.2.0 | planned: `member` | planned | Planned |
| FR-08 | UC Manage member | v0.2.0 | planned: `member` | planned | Planned |
| FR-09 | UC Log in; `UserAccount`, `Role`; `class-domain`, `erd` | v0.2.0 | planned: `security` | planned | Planned |
| FR-10 | UC Search members | v0.2.0 | planned: `member` | planned | Planned |
| FR-11 | UC Manage staff accounts | v0.2.0 | planned: `security` | planned | Planned |
| FR-12 | UC Change password | v0.2.0 | planned: `security` | planned | Planned |
| FR-13 | UC Check out copy; `Loan`; `class-domain`, `erd`, `state-book-copy` | v0.3.0 | planned: `circulation` | planned | Planned |
| FR-14 | UC Check out copy; `Loan.dueDate`; `class-domain` (`LendingPolicy`) | v0.3.0 | planned: `circulation` | planned | Planned |
| FR-15 | UC View my loans | v0.3.0 | planned: `circulation` | planned | Planned |
| FR-16 | UC View member loans | v0.3.0 | planned: `circulation` | planned | Planned |
| FR-17 | UC Return copy; `state-book-copy` | v0.4.0 | planned: `circulation` | planned | Planned |
| FR-18 | UC Detect overdue loans (Scheduler) | v0.4.0 | planned: `circulation` | planned | Planned |
| FR-19 | UC View overdue loans | v0.4.0 | planned: `circulation` | planned | Planned |
| FR-20 | UC Mark copy lost; `state-book-copy` | v0.4.0 | planned: `circulation` | planned | Planned |
| FR-21 | UC Renew loan; `class-domain` (`Loan.renew`) | v0.5.0 | planned: `circulation` | planned | Planned |
| FR-22 | UC Reserve title; `Reservation`; `class-domain`, `erd` | v0.6.0 | planned: `reservation` | planned | Planned |
| FR-23 | UC Allocate hold (System); `state-book-copy` | v0.6.0 | planned: `reservation` | planned | Planned |
| FR-24 | UC Expire holds (Scheduler); `state-book-copy` | v0.6.0 | planned: `reservation` | planned | Planned |
| FR-25 | UC Manage my reservations | v0.6.0 | planned: `reservation` | planned | Planned |
| FR-26 | UC Check out held copy; `state-book-copy` | v0.6.0 | planned: `reservation`, `circulation` | planned | Planned |
| FR-27 | UC Calculate overdue fine; `Fine`; `class-domain` (`Fine`) | v0.7.0 | planned: `fine` | planned | Planned |
| FR-28 | UC Charge lost copy | v0.7.0 | planned: `fine` | planned | Planned |
| FR-29 | UC Record payment / waive fine; `Payment`; `class-domain` (`Payment`) | v0.7.0 | planned: `fine` | planned | Planned |
| FR-30 | UC View my fines | v0.7.0 | planned: `fine` | planned | Planned |
| FR-31 | UC Send notifications; `Notification`; `class-domain`, `erd` | v0.8.0 | planned: `notification` | planned | Planned |
| FR-32 | UC View borrowing history | v0.8.0 | planned: `report` | planned | Planned |
| FR-33 | UC View reports | v0.8.0 | planned: `report` | planned | Planned |
| FR-34 | UC Configure lending policy; `class-domain` (`LendingPolicy`) | v0.8.0 | planned: `report` / config | planned | Planned |
| NFR-04 | PostgreSQL container and catalog tables; `c4-container`, `erd`, architecture §4 | v0.1.0 | `docker-compose.yml`, `application.properties`, `db/migration/V1__create_catalog_tables.sql` | `DatabaseConnectionTest`, `CatalogMigrationTest` | In progress (catalog tables done; not merged yet) |
| NFR-07 | Testcontainers; architecture §4–5 | v0.1.0 | `pom.xml`, `TestcontainersConfiguration` | `DatabaseConnectionTest`, `LibraryApplicationTests` | In progress (test setup done) |
