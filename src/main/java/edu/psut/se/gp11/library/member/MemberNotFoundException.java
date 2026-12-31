package edu.psut.se.gp11.library.member;

public class MemberNotFoundException extends RuntimeException {

    public MemberNotFoundException() {
        super("Member not found");
    }
}
