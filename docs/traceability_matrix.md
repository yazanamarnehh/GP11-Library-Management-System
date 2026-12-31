# Traceability Matrix — GP11

Requirement → design → implementation → test. Status: **Planned** (in plan only) → **Designed**
(UML merged) → **Implemented** (code merged) → **Verified** (tests pass). Update the row in the same
branch that changes its status.

| Requirement ID | Use Case / Design Element | Increment / Version | Implementation Module(s) | Test(s) | Status |
|---|---|---|---|---|---|
| — | Health endpoint (technical, bootstrap) | v0.0.0 | `src/main/java/edu/psut/se/gp11/library/health/HealthController.java` | `tests/java/edu/psut/se/gp11/library/health/HealthControllerTest.java` | Verified |
| FR-01 | UC-03 Manage titles; `Title`, `Author`, `Category`; `class-domain`, `erd`, `component` | v0.1.0 | `catalog`: `CatalogController`, `CatalogService.addTitle()`, `Title`, `Isbn`, `TitleForm` | `IsbnTest`, `CatalogControllerTest`, `CatalogIntegrationTest` | Verified (PR #10) |
| FR-02 | UC-03 Manage titles; `Title.canDeactivate()`; `class-domain`, `component` | v0.1.0 | `catalog`: `CatalogService.updateTitle()`, `deactivateTitle()`, `Title.canDeactivate()` | `TitleTest`, `CatalogIntegrationTest` | Verified (PR #10) |
| FR-03 | UC-04 Manage copies; `BookCopy`; `class-domain`, `erd`, `state-book-copy`, `seq-catalog-add-copy` | v0.1.0 | `catalog`: `CatalogService.addCopy()`, `BookCopy`, `BookCopyRepository` | `BookCopyTest`, `CatalogServiceTest`, `CatalogIntegrationTest` | Verified (PR #10) |
| FR-04 | UC-04 Manage copies; `state-book-copy` | v0.1.0 | `catalog`: `CatalogService.changeCopyStatus()`, `BookCopy.changeStatus()` | `BookCopyTest`, `CatalogServiceTest`, `CatalogIntegrationTest` | Verified (PR #10) |
| FR-05 | UC-01 Search catalog; `seq-catalog-search`, `Title.availableCopyCount()` | v0.1.0 | `catalog`: `CatalogController.search()`, `CatalogService.searchTitles()`, `TitleRepository.searchActiveWithAvailability()` | `CatalogControllerTest`, `CatalogServiceTest`, `CatalogIntegrationTest` | Verified (PR #10) |
| FR-06 | UC-02 View title details; `Title`, `BookCopy` | v0.1.0 | `catalog`: `CatalogController.titleDetails()`, `CatalogService.getTitle()` | `CatalogControllerTest`, `CatalogIntegrationTest` | Verified (PR #10) |
| FR-07 | UC-05; `seq-member-register`, `class-domain`, `erd` | v0.2.0 | `member`: `MemberController.register()`, `MemberService.registerMember()`; `security`: `UserAccountService.createAccount()` | `UserAccountServiceTest`, `MemberIntegrationTest` | Verified (PR #12) |
| FR-08 | UC-06; `Member`; `class-domain` | v0.2.0 | `member`: `MemberService.updateMember()`, `renewMembership()`, `suspendMember()`, `reactivateMember()` | `MemberTest`, `MemberIntegrationTest` | Verified (PR #12) |
| FR-09 | UC-07; `seq-member-login`, `activity-login` | v0.2.0 | `security`: `SecurityConfig`, `LoginUserService`, `LoginUser` | `LoginIntegrationTest`, `PageAccessTest` | Verified (PR #12) |
| FR-10 | UC-08 | v0.2.0 | `member`: `MemberService.searchMembers()`, `MemberRepository.search()` | `MemberIntegrationTest` | Verified (PR #12) |
| FR-11 | UC-09; `UserAccount`; `component` | v0.2.0 | `security`: `StaffAccountController`, `UserAccountService`, `InitialAdminCreator` | `UserAccountServiceTest`, `LoginUserTest`, `InitialAdminCreatorTest`, `LoginIntegrationTest` | Verified (PR #12) |
| FR-12 | UC-10; `UserAccount.changePassword()` | v0.2.0 | `security`: `AccountController`, `UserAccountService.changePassword()`, `PasswordRules` | `PasswordRulesTest`, `UserAccountServiceTest`, `LoginIntegrationTest` | Verified (PR #12) |
| FR-13 | UC-11, UC-12; `Loan`; `seq-checkout`, `activity-checkout-eligibility`, `state-loan`, `class-domain`, `erd` | v0.3.0 (BR-05 in v0.7.0) | `circulation`: `CirculationController.checkOut()`, `LoanService.checkOut()`, `EligibilityService`; `catalog`: `BookCopy.checkOut()`; `member`: `MemberService.requireEligible()` | `EligibilityServiceTest`, `MemberServiceTest`, `BookCopyTest`, `BorrowingIntegrationTest` | Verified (PR #14) |
| FR-14 | UC-11; `Loan.dueDate`, `LendingPolicy.dueDateFrom()`; `seq-checkout`, `class-domain` | v0.3.0 | `circulation`: `LoanService.checkOut()`, `Loan`; `config`: `LendingPolicy.dueDateFrom()` | `LendingPolicyTest`, `LoanTest`, `BorrowingIntegrationTest` | Verified (PR #14) |
| FR-15 | UC-13; `Loan.daysRemaining()`; `class-domain` | v0.3.0 | `circulation`: `CirculationController.myLoans()`, `LoanService.getOwnActiveLoans()`, `Loan.daysRemaining()` | `LoanTest`, `BorrowingIntegrationTest` | Verified (PR #14) |
| FR-16 | UC-14; `class-domain` | v0.3.0 | `circulation`: `CirculationController.memberLoans()`, `LoanService.getActiveLoans()` | `BorrowingIntegrationTest` | Verified (PR #14) |
| FR-17 | UC-15; `Loan.close()`, `BookCopy.returnToShelf()`; `seq-return`, `state-loan`, `state-book-copy`, `class-domain` | v0.4.0 (hold in v0.6.0) | `circulation`: `CirculationController.returnCopy()`, `LoanService.returnCopy()`, `Loan.close()`; `catalog`: `BookCopy.returnToShelf()` | `LoanTest`, `BookCopyTest`, `ReturnIntegrationTest`, `ReturnConcurrencyTest` | Tests pass; not merged yet |
| FR-18 | UC-16; `OverdueScheduler`; `seq-overdue-job`, `state-loan`, `component` | v0.4.0 | `circulation`: `OverdueScheduler`, `LoanService.markOverdueLoans()`, `LoanRepository.markOverdue()` | `OverdueSchedulerTest`, `ReturnIntegrationTest`, `ReturnConcurrencyTest` | Tests pass; not merged yet |
| FR-19 | UC-17; `Loan.daysOverdue()`; `seq-overdue-job`, `class-domain` | v0.4.0 | `circulation`: `CirculationController.overdueLoans()`, `LoanService.getOverdueLoans()`, `Loan.daysOverdue()` | `LoanTest`, `ReturnIntegrationTest` | Tests pass; not merged yet |
| FR-20 | UC-18; `Loan.markLost()`, `BookCopy.markLost()`; `seq-mark-lost`, `state-loan`, `state-book-copy`, `class-domain` | v0.4.0 (fine in v0.7.0) | `circulation`: `CirculationController.markLost()`, `LoanService.markLost()`, `Loan.markLost()`; `catalog`: `BookCopy.markLost()` | `LoanTest`, `BookCopyTest`, `ReturnIntegrationTest`, `ReturnConcurrencyTest` | Tests pass; not merged yet |
| FR-21 | UC-19; `seq-renew`, `state-loan`, `class-domain` (`Loan.renew`), decision table in architecture §3 | v0.5.0 (BR-05 in v0.7.0) | `circulation`: `CirculationController.renewLoan()` / `renewOwnLoan()`, `LoanService`, `EligibilityService.requireMayRenew()`, `Loan.renew()`; `config`: `LendingPolicy.renewedDueDateFrom()` | `LoanTest`, `LendingPolicyTest`, `EligibilityServiceTest`, `RenewalIntegrationTest`, `RenewalConcurrencyTest` | Tests pass; not merged yet |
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
| NFR-04 | PostgreSQL container and catalog tables; `c4-container`, `erd`, architecture §4 | v0.1.0 | `docker-compose.yml`, `application.properties`, `db/migration/V1__...sql`, `V2__...sql` | `DatabaseConnectionTest`, `CatalogMigrationTest` | Verified for the catalog tables (PR #9) |
| NFR-01 | `activity-login`; architecture §3 (page access table) | v0.2.0 | `security`: `SecurityConfig`, `UserAccountService` (BCrypt) | `PageAccessTest` (other roles get 403), `UserAccountServiceTest`, `WebServerTest` | Verified (PR #12) |
| NFR-02 | `seq-catalog-search` (one query), index in `erd` | v0.1.0 | `TitleRepository`, `V2__add_catalog_index.sql` | `CatalogIntegrationTest` (10,000 copies) | Verified (PR #10) |
| NFR-03 | `seq-checkout`, `seq-return`, `seq-mark-lost` (row locks), `uq_loan_active_copy` in `erd`; architecture §3 | v0.3.0, v0.4.0 | `circulation`: `LoanService.checkOut()`, `returnCopy()`, `markLost()`; `catalog`: `CatalogService.lockCopy()`, `changeCopyStatus()`, `deactivateTitle()`; `member`: `MemberService.lockMember()`; `V4__...sql` | `CheckoutConcurrencyTest`, `ReturnConcurrencyTest`, `LoanMigrationTest`, `LoanServiceTest` | Verified (PR #14) for checkout; return: tests pass, not merged yet; renewal follows |
| NFR-05 | Architecture §4 | v0.1.0 | `Dockerfile`, `docker-compose.yml` | Manual check, see prompt record | Checked (PR #10) |
| NFR-07 | Testcontainers; architecture §4–5 | v0.1.0 | `pom.xml`, `TestcontainersConfiguration` | `DatabaseConnectionTest`, `LibraryApplicationTests` | Tests pass; `CatalogService` line coverage 95 % (54 of 57 lines) |
| NFR-09 | Audit columns of `loan` in `erd`; UC-14 | v0.3.0, v0.4.0 (loans) | `circulation`: `Loan.checkedOutBy`, `Loan.checkedOutAt`, `Loan.returnedBy`, `Loan.returnedAt` | `BorrowingIntegrationTest`, `ReturnIntegrationTest` | Verified (PR #14) for checkout; return and lost are stored (tests pass, not merged yet) but not shown on a page yet |
