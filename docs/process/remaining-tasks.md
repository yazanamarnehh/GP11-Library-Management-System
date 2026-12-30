# Remaining work to v1.0.0 — task briefs per team member

Proposed split, 30 Dec 2026. Each member owns **complete increments** (design, code, tests and docs), so
everyone has their own commits and pull requests and can explain their part in the oral exam. Open the repo
in Claude Code **on your own computer, with your own Git account**, and say:

> Do **Task E** from `docs/process/remaining-tasks.md`. Start with the design only.

## Overview

| Task | Owner | Increments | Requirements | Reviewer |
|---|---|---|---|---|
| E | Yazan Amarneh | v0.2.0 Members and security; FR-33/34 of v0.8.0; v1.0.0 release | FR-07–12, FR-33, FR-34 | Ibrahim |
| F | Ibrahim Hammoudeh | v0.3.0 Borrowing; v0.4.0 Returns and overdue | FR-13–20 | Bashar |
| G | Bashar Makahleh | v0.5.0 Renewals; v0.7.0 Fines; report PDF | FR-21, FR-27–30 | Abdalrahman |
| H | Abdalrahman Abu Zahra | v0.6.0 Reservations; FR-31/32 of v0.8.0; diagram images | FR-22–26, FR-31, FR-32 | Yazan |

## Order

```
v0.1.0 (merge, tag) -> E: v0.2.0 -> F: v0.3.0 -> F: v0.4.0 -> G: v0.5.0, then v0.7.0 -> E+H: v0.8.0 -> v1.0.0
                                                           -> H: v0.6.0             ->
```

| Step | Yazan (E) | Ibrahim (F) | Bashar (G) | Abdalrahman (H) |
|---|---|---|---|---|
| 1 | v0.2.0 design, then code | v0.3.0 and v0.4.0 design | v0.5.0 and v0.7.0 design; report sections 1–4 | v0.6.0 design; diagram images |
| 2 | Review F; v0.8.0 design (FR-33/34) | v0.3.0 code, then v0.4.0 code | Report sections 5–7 | v0.8.0 design (FR-31/32) |
| 3 | FR-33/34 code | Help test returns with fines and holds | v0.5.0 code, then v0.7.0 code | v0.6.0 code |
| 4 | End-to-end tests, v1.0.0 | Demo script and demo data | Final report PDF | FR-31/32 code |

Nobody has to wait to start: all of step 1 can begin now. **If time runs out, drop v0.8.0 first** (its
requirements are Should or Could), then say so in the report and the traceability matrix.

## Rules for every task

- Design first: merge the design PR and tag `v0.x.0-design` **before** the code PR. Then merge the code PR and
  tag `v0.x.0`. Branches: `docs/v0.x.0-design`, `feature/v0.x.0-<name>`. Never delete a branch.
- Pull `dev` before starting. Review PRs within two hours: one late review blocks everyone after it.
- In the same PR: prompt record, AI-log row, `testing.md`, `traceability_matrix.md`, README version row, and
  the UML if the code changed it. The reviewer writes their name in the AI log.
- Migration numbers are reserved, so that two people never create the same one. Never edit a merged migration.

| Migration | Tables | Owner |
|---|---|---|
| V3 | `user_account`, `member` | Yazan |
| V4 | `lending_policy`, `loan` | Ibrahim |
| V5 | `reservation` | Abdalrahman |
| V6 | `fine`, `payment` | Bashar |
| V7 | `notification` | Abdalrahman |

If V6 is merged before V5, V5 must be renamed to the next free number: Flyway refuses an older number that
arrives late.

---

## Task E — Members, security, reports, release *(owner: Yazan)*

- **v0.2.0:** register, edit, renew and suspend members; search members; login and logout; staff accounts;
  change password. Protect `/librarian/**` and hide librarian actions from other roles. Packages `member`,
  `security`. Design: `uml/seq-member-*.puml`, login activity diagram.
- **v0.8.0 (part):** reports with CSV export (FR-33), lending-policy page (FR-34). Package `report`, `config`.
- **v1.0.0:** end-to-end tests, final check of all diagrams, merge `dev` into `main`, tag.
- **Done when:** each role opens only its own pages, tests prove the others get 403, passwords are BCrypt
  hashes (NFR-01).

## Task F — Borrowing, returns and overdue *(owner: Ibrahim)*

- **v0.3.0:** check out by barcode and member number, due date, "My loans", a member's loans. Create
  `LendingPolicy` in `config`: Tasks G and H use it. Rules BR-01, BR-02, BR-07. Design:
  `uml/seq-checkout.puml`, `uml/state-loan.puml`, eligibility activity diagram.
- **v0.4.0:** return by barcode, daily overdue job, overdue list, mark lost. Design: `uml/seq-return.puml`.
- **Done when:** every refusal shows its reason and has a test; a copy cannot be on two active loans, proved
  by a test with two checkouts at the same time (NFR-03); who and when are stored (NFR-09).
- **Note:** the fine rule BR-05 is added by Task G, because fines do not exist yet.

## Task G — Renewals, fines, report *(owner: Bashar)*

- **v0.5.0:** renew from the member and librarian pages; rules BR-03 and BR-07. Design: `uml/seq-renew.puml` and
  a decision table.
- **v0.7.0:** fine on a late return (BR-04) and on a lost copy (BR-08), part payments, waiving with a reason, a
  member's balance; block borrowing and renewing above 5.000 JOD (BR-05). Design: `uml/seq-fine-*.puml`,
  fine state diagram.
- **Report:** write `docs/report.md` and export `se_report_group_11.pdf`, with the README as the first page.
  Fill in the README contributions table (each member confirms their own row).
- **Done when:** fine amounts are tested at the limits (0 days, 1 day, at the cap, exactly 5.000 JOD).

## Task H — Reservations, notifications, diagram images *(owner: Abdalrahman)*

- **First, 10 minutes:** export `class-domain.png` and `erd.png` again into `uml/rendered/`. Their sources
  changed in v0.1.0.
- **v0.6.0:** reserve, first-come-first-served queue, hold on return, hold expiry job, cancel, check out a held
  copy; rules BR-06, BR-07, BR-09. Also refuse a renewal when another member is waiting (BR-03). Design:
  `uml/state-reservation.puml`, `uml/activity-reservation.puml`.
- **v0.8.0 (part):** notifications (FR-31, package `notification`), borrowing history (FR-32).
- **Done when:** two waiting members get the copy in the right order, and an expired hold passes it to the next.

---

## Where tasks touch the same code

| Code | Who changes it | How to avoid conflicts |
|---|---|---|
| Return and mark lost (Task F) | G adds fines, H adds holds | Each adds one call to their own service (`FineService`, `ReservationService`). The second to merge pulls `dev` first |
| Eligibility check (Task F) | G adds BR-05; H reuses it | One shared check, as in UC-12. Do not copy it |
| Renewal (Task G) | H adds the waiting-reservation rule | H does this after v0.5.0 is merged |
| `layout.html` menu, README, logs | Everyone | Add your own lines only; when resolving a conflict, keep both sides |
