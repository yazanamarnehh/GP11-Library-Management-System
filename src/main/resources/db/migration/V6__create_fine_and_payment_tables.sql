-- Fines and payments (FR-27 to FR-30), as designed in uml/erd.puml. V5 is kept for reservations.

-- fine_type holds a FineType value, status a FineStatus value (see uml/state-fine.puml).
CREATE TABLE fine (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    loan_id      bigint        NOT NULL UNIQUE REFERENCES loan (id),
    member_id    bigint        NOT NULL REFERENCES member (id),
    fine_type    varchar(20)   NOT NULL,
    amount       numeric(8, 3) NOT NULL CHECK (amount > 0),
    status       varchar(20)   NOT NULL,
    waive_reason varchar(255),
    created_at   timestamp     NOT NULL,
    created_by   bigint        NOT NULL REFERENCES user_account (id),
    waived_by    bigint        REFERENCES user_account (id),
    waived_at    timestamp
);

-- Used to list and add up a member's fines (FR-29, FR-30, BR-05).
CREATE INDEX ix_fine_member_id ON fine (member_id);

CREATE TABLE payment (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fine_id     bigint        NOT NULL REFERENCES fine (id),
    amount      numeric(8, 3) NOT NULL CHECK (amount > 0),
    paid_at     timestamp     NOT NULL,
    recorded_by bigint        NOT NULL REFERENCES user_account (id)
);

CREATE INDEX ix_payment_fine_id ON payment (fine_id);
