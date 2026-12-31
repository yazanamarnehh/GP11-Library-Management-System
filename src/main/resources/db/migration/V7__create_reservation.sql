-- Reservations (FR-22 to FR-26), as designed in uml/erd.puml. V5 is not used: V6 was merged first.

-- status holds a ReservationStatus value (see uml/state-reservation.puml).
CREATE TABLE reservation (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title_id        bigint      NOT NULL REFERENCES title (id),
    member_id       bigint      NOT NULL REFERENCES member (id),
    held_copy_id    bigint      REFERENCES book_copy (id),
    status          varchar(20) NOT NULL,
    created_at      timestamp   NOT NULL,
    ready_at        timestamp,
    hold_expires_at timestamp
);

-- A member cannot wait twice for the same title (FR-22).
CREATE UNIQUE INDEX uq_reservation_active_member_title ON reservation (member_id, title_id)
    WHERE status IN ('WAITING', 'READY');

-- A copy is held for one reservation only (FR-23, NFR-03).
CREATE UNIQUE INDEX uq_reservation_held_copy ON reservation (held_copy_id) WHERE status = 'READY';

-- Used to find the first member in the queue of a title.
CREATE INDEX ix_reservation_queue ON reservation (title_id, created_at, id) WHERE status = 'WAITING';
