/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : GRASP Use-Case Controller handling authentication and account
 *                      registration system events from SSD 2.2 and SSD 2.3.
 */
package edu.adu.cse305.notes.controller;

import edu.adu.cse305.notes.model.User;
import edu.adu.cse305.notes.service.AuthService;

import java.util.Objects;

public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService must not be null");
    }

    public User registerAccount(String studentNumber, String fullName, String email, String rawPassword) {
        return authService.registerAccount(studentNumber, fullName, email, rawPassword);
    }

    public User login(String email, String rawPassword) {
        return authService.authenticate(email, rawPassword);
    }
}
