-- Accounts and members (FR-07 to FR-12), as designed in uml/erd.puml.

CREATE TABLE user_account (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         varchar(150) NOT NULL,
    password_hash varchar(100) NOT NULL,
    role          varchar(20)  NOT NULL,
    enabled       boolean      NOT NULL DEFAULT true,
    created_at    timestamp    NOT NULL,
    CONSTRAINT uq_user_account_email UNIQUE (email)
);

CREATE TABLE member (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_number     varchar(20)  NOT NULL,
    full_name         varchar(150) NOT NULL,
    phone             varchar(30),
    membership_expiry date         NOT NULL,
    suspended         boolean      NOT NULL DEFAULT false,
    user_account_id   bigint       NOT NULL REFERENCES user_account (id),
    CONSTRAINT uq_member_number UNIQUE (member_number),
    CONSTRAINT uq_member_user_account UNIQUE (user_account_id)
);

-- Gives every new member a different number, also when two are registered at the same moment.
CREATE SEQUENCE member_number_seq;
