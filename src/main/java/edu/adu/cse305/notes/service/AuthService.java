/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Application service implementing UC-2 (Register Account) and
 *                      <<include>> Authenticate User. Uses GRASP Creator to instantiate User.
 */
package edu.adu.cse305.notes.service;

import edu.adu.cse305.notes.model.Role;
import edu.adu.cse305.notes.model.User;
import edu.adu.cse305.notes.repository.UserRepository;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public class AuthService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepo;

    public AuthService(UserRepository userRepo) {
        this.userRepo = Objects.requireNonNull(userRepo, "userRepo must not be null");
    }

    public User registerAccount(String studentNumber, String fullName, String email, String rawPassword) {
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);

        if (cleanName.isEmpty() || cleanName.length() > 120) {
            throw new IllegalArgumentException("Full name is required (max 120 characters).");
        }
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new IllegalArgumentException("A valid email address is required.");
        }
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (userRepo.existsByEmail(cleanEmail)) {
            throw new IllegalArgumentException("Duplicate email error: an account with this email already exists.");
        }

        String hash = PasswordHasher.hash(rawPassword);
        User newUser = new User(0, studentNumber, cleanName, cleanEmail, hash, Role.STUDENT);
        int id = userRepo.save(newUser);
        return newUser.withId(id);
    }

    public User authenticate(String email, String rawPassword) {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        User user = userRepo.findByEmail(cleanEmail)
                .orElseThrow(() -> new SecurityException("Invalid email or password."));

        if (!user.verifyPassword(rawPassword)) {
            throw new SecurityException("Invalid email or password.");
        }
        return user;
    }
}
