package edu.psut.se.gp11.library.security;

/** A created account with its temporary password, which is shown once and never stored as text. */
public record NewAccount(UserAccount account, String temporaryPassword) {
}
