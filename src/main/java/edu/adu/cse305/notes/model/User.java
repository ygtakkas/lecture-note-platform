/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Domain entity refined from Assignment #1 Student & Assignment #3 User.
 *                      Acts as GRASP Information Expert for password verification and role checks.
 */
package edu.adu.cse305.notes.model;

import edu.adu.cse305.notes.service.PasswordHasher;

import java.util.Objects;

public class User {

    private final int id;
    private final String studentNumber;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final Role role;

    public User(int id, String studentNumber, String fullName, String email, String passwordHash, Role role) {
        this.id = id;
        this.studentNumber = studentNumber == null || studentNumber.isBlank() ? null : studentNumber.trim();
        this.fullName = Objects.requireNonNull(fullName, "fullName must not be null").trim();
        this.email = Objects.requireNonNull(email, "email must not be null").trim().toLowerCase();
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        this.role = Objects.requireNonNull(role, "role must not be null");
    }

    public boolean verifyPassword(String rawPassword) {
        return PasswordHasher.verify(rawPassword, this.passwordHash);
    }

    public boolean isModerator() {
        return this.role == Role.MODERATOR || this.role == Role.ADMIN;
    }

    public boolean canUpload() {
        return this.role == Role.STUDENT || this.role == Role.MODERATOR || this.role == Role.ADMIN;
    }

    public User withId(int newId) {
        return new User(newId, this.studentNumber, this.fullName, this.email, this.passwordHash, this.role);
    }

    public int getId() {
        return id;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }
}
