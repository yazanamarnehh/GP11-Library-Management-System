package edu.psut.se.gp11.library.member;

/** A registered member with the temporary password, which is shown once and never stored as text. */
public record RegisteredMember(Member member, String temporaryPassword) {
}
