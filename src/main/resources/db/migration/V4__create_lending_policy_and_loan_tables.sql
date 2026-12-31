-- Lending policy and loans (FR-13 to FR-16), as designed in uml/erd.puml.

-- One row with the values of the business rules. The CHECK makes a second row impossible.
CREATE TABLE lending_policy (
    id                      smallint      PRIMARY KEY CHECK (id = 1),
    loan_period_days        int           NOT NULL,
    max_active_loans        int           NOT NULL,
    max_renewals            int           NOT NULL,
    renewal_period_days     int           NOT NULL,
    fine_per_day            numeric(6, 3) NOT NULL,
    fine_block_threshold    numeric(8, 3) NOT NULL,
    hold_period_days        int           NOT NULL,
    max_active_reservations int           NOT NULL,
    due_soon_days           int           NOT NULL,
    updated_by              bigint        REFERENCES user_account (id),
    updated_at              timestamp
);

-- Starting values from docs/requirements.md. Do not edit them here later: add a new migration with an UPDATE.
INSERT INTO lending_policy (id, loan_period_days, max_active_loans, max_renewals, renewal_period_days,
                            fine_per_day, fine_block_threshold, hold_period_days, max_active_reservations, due_soon_days)
VALUES (1,
        14,    -- BR-01
        5,     -- BR-02
        2,     -- BR-03
        14,    -- BR-03
        0.250, -- BR-04
        5.000, -- BR-05
        3,     -- BR-06
        3,     -- BR-09
        2);    -- BR-10

-- status holds a LoanStatus value (see uml/state-loan.puml).
CREATE TABLE loan (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    copy_id         bigint      NOT NULL REFERENCES book_copy (id),
    member_id       bigint      NOT NULL REFERENCES member (id),
    checkout_date   date        NOT NULL,
    due_date        date        NOT NULL,
    return_date     date,
    renewal_count   int         NOT NULL DEFAULT 0,
    status          varchar(20) NOT NULL,
    checked_out_by  bigint      NOT NULL REFERENCES user_account (id),
    checked_out_at  timestamp   NOT NULL,
    returned_by     bigint      REFERENCES user_account (id),
    returned_at     timestamp,
    last_renewed_by bigint      REFERENCES user_account (id),
    last_renewed_at timestamp
);

-- NFR-03: a copy has at most one active loan. Finished loans of the same copy are allowed.
CREATE UNIQUE INDEX uq_loan_active_copy ON loan (copy_id) WHERE status IN ('ACTIVE', 'OVERDUE');

-- Used to list and count a member's loans (FR-15, FR-16, BR-02).
CREATE INDEX ix_loan_member_id ON loan (member_id);
