/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : End-to-end integration tests across GRASP Controllers, Services,
 *                      Domain Entities, and InMemory Repositories for UC-1 through UC-4.
 */
package edu.adu.cse305.notes;

import edu.adu.cse305.notes.controller.AuthController;
import edu.adu.cse305.notes.controller.ModerationController;
import edu.adu.cse305.notes.controller.NoteController;
import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;
import edu.adu.cse305.notes.model.Role;
import edu.adu.cse305.notes.model.User;
import edu.adu.cse305.notes.repository.InMemoryNoteRepository;
import edu.adu.cse305.notes.repository.InMemoryUserRepository;
import edu.adu.cse305.notes.service.AuthService;
import edu.adu.cse305.notes.service.NoteService;
import edu.adu.cse305.notes.service.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class ControllerIntegrationTest {

    private static final byte[] PDF_A =
            "%PDF-1.5\n%GRASP & Sequence Diagrams lecture notes\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PDF_B =
            "%PDF-1.5\n%Unreadable draft\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    private AuthController authController;
    private NoteController noteController;
    private ModerationController moderationController;
    private User moderator;

    @BeforeEach
    void setUp() {
        InMemoryUserRepository userRepo = new InMemoryUserRepository();
        InMemoryNoteRepository noteRepo = new InMemoryNoteRepository();

        // Seed privileged moderator account
        int modId = userRepo.save(new User(
                0, null, "Moderator Admin", "moderator@adu.edu.tr",
                PasswordHasher.hash("ModSecret123"), Role.MODERATOR));
        moderator = userRepo.findById(modId).orElseThrow();

        AuthService authService = new AuthService(userRepo);
        NoteService noteService = new NoteService(noteRepo, userRepo);

        authController = new AuthController(authService);
        noteController = new NoteController(noteService);
        moderationController = new ModerationController(noteService);
    }

    @Test
    void fullUnifiedProcessLifecycleFromRegistrationToModerationAndPublicDownload() {
        // UC-2: Guest registers a new Student account
        User student = authController.registerAccount(
                "251805133", "Yigit Akkas", "yigit@stu.adu.edu.tr", "StudentPass123");
        User authenticated = authController.login("yigit@stu.adu.edu.tr", "StudentPass123");
        assertEquals(student.getId(), authenticated.getId());

        // UC-3: Authenticated student uploads two PDF notes -> both start PENDING (BR-3)
        LectureNote note1 = noteController.uploadNote(
                authenticated.getId(), "CSE305", "Software Engineering",
                "Week 7 Interaction Diagrams", "Larman SSD & SD summary", "week7.pdf", PDF_A);
        LectureNote note2 = noteController.uploadNote(
                authenticated.getId(), "MAT101", "Calculus I",
                "Blurry Draft", "Draft scan", "draft.pdf", PDF_B);

        assertEquals(NoteStatus.PENDING, note1.getStatus());
        assertTrue(noteController.searchNotes("CSE305").isEmpty(),
                "BR-3: Pending notes must remain invisible to public search");
        assertThrows(NoSuchElementException.class, () -> noteController.downloadNote(note1.getId()));

        // UC-4: Moderator inspects pending queue, approves note1 and rejects note2
        List<LectureNote> queue = moderationController.getPendingNotes(moderator.getId());
        assertEquals(2, queue.size());

        moderationController.moderateNote(moderator.getId(), note1.getId(), NoteStatus.APPROVED, null);
        moderationController.moderateNote(moderator.getId(), note2.getId(), NoteStatus.REJECTED, "Low scan quality");

        assertTrue(moderationController.getPendingNotes(moderator.getId()).isEmpty());

        // UC-1: Unauthenticated guest searches by course code/name and downloads approved PDF (BR-1)
        List<LectureNote> byCode = noteController.searchNotes("CSE305");
        assertEquals(1, byCode.size());
        assertEquals("Week 7 Interaction Diagrams", byCode.get(0).getTitle());
        assertArrayEquals(PDF_A, noteController.downloadNote(note1.getId()));

        // Rejected note remains hidden from search and public download
        assertTrue(noteController.searchNotes("MAT101").isEmpty());
        assertThrows(NoSuchElementException.class, () -> noteController.downloadNote(note2.getId()));
    }
}
