/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : TDD JUnit 5 + Mockito unit tests for AuthService (UC-2 registration
 *                      and <<include>> Authenticate User).
 */
package edu.adu.cse305.notes;

import edu.adu.cse305.notes.model.Role;
import edu.adu.cse305.notes.model.User;
import edu.adu.cse305.notes.repository.UserRepository;
import edu.adu.cse305.notes.service.AuthService;
import edu.adu.cse305.notes.service.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepo;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepo);
    }

    @Test
    void registerCreatesStudentWithNormalizedEmailAndHashedPassword() {
        when(userRepo.existsByEmail("ali@stu.adu.edu.tr")).thenReturn(false);
        when(userRepo.save(any(User.class))).thenReturn(15);

        User created = authService.registerAccount("251805133", "Ali Yilmaz", "  Ali@Stu.Adu.Edu.Tr ", "Password123");

        assertEquals(15, created.getId());
        assertEquals("ali@stu.adu.edu.tr", created.getEmail());
        assertEquals(Role.STUDENT, created.getRole());
        assertNotEquals("Password123", created.getPasswordHash());
        assertTrue(created.verifyPassword("Password123"));
    }

    @Test
    void registerRejectsDuplicateEmailAndInvalidInputs() {
        when(userRepo.existsByEmail("dup@stu.adu.edu.tr")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () ->
                authService.registerAccount("251805999", "Dup User", "DUP@stu.adu.edu.tr", "Password123"));
        assertThrows(IllegalArgumentException.class, () ->
                authService.registerAccount("251805999", "Short Pw", "ok@stu.adu.edu.tr", "12345"));
        assertThrows(IllegalArgumentException.class, () ->
                authService.registerAccount("251805999", "Bad Mail", "not-an-email", "Password123"));

        verify(userRepo, never()).save(any());
    }

    @Test
    void authenticateReturnsUserOnValidCredentialsAndThrowsOnMismatch() {
        String hash = PasswordHasher.hash("CorrectPass99");
        User stored = new User(7, "251805133", "Yigit Akkas", "yigit@stu.adu.edu.tr", hash, Role.STUDENT);
        when(userRepo.findByEmail("yigit@stu.adu.edu.tr")).thenReturn(Optional.of(stored));

        User loggedIn = authService.authenticate("  YIGIT@stu.adu.edu.tr ", "CorrectPass99");
        assertEquals(7, loggedIn.getId());

        assertThrows(SecurityException.class, () ->
                authService.authenticate("yigit@stu.adu.edu.tr", "WrongPass"));
    }
}
