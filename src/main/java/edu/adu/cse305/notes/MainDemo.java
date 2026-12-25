/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Executable demonstration of UC-1 through UC-4 collaborating across
 *                      GRASP Controllers, Services, Domain Entities, and Repositories.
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

import java.nio.charset.StandardCharsets;
import java.util.List;

public class MainDemo {

    public static void main(String[] args) {
        InMemoryUserRepository userRepo = new InMemoryUserRepository();
        InMemoryNoteRepository noteRepo = new InMemoryNoteRepository();

        int modId = userRepo.save(new User(
                0, null, "Assoc. Prof. Moderator", "moderator@adu.edu.tr",
                PasswordHasher.hash("ModPass123"), Role.MODERATOR));

        AuthController authController = new AuthController(new AuthService(userRepo));
        NoteService noteService = new NoteService(noteRepo, userRepo);
        NoteController noteController = new NoteController(noteService);
        ModerationController modController = new ModerationController(noteService);

        System.out.println("=== Student Lecture Note Sharing Platform (Construction Increment) ===");

        User student = authController.registerAccount(
                "251805133", "Yigit Akkas", "yigit@stu.adu.edu.tr", "Student1234");
        System.out.println("[UC-2] Registered Student: " + student.getFullName() + " <" + student.getEmail() + ">");

        User sessionUser = authController.login("yigit@stu.adu.edu.tr", "Student1234");
        byte[] samplePdf = "%PDF-1.5\n%Unified Process & GRASP Lecture Notes\n%%EOF\n"
                .getBytes(StandardCharsets.US_ASCII);

        LectureNote uploaded = noteController.uploadNote(
                sessionUser.getId(), "CSE305", "Software Engineering",
                "Week 10 GRASP Patterns Summary", "Controller, Creator, Expert, Low Coupling, High Cohesion",
                "cse305_grasp.pdf", samplePdf);
        System.out.println("[UC-3] Uploaded Note #" + uploaded.getId()
                + " | Status=" + uploaded.getStatus()
                + " | SHA-256=" + uploaded.getSha256Checksum());

        List<LectureNote> pending = modController.getPendingNotes(modId);
        System.out.println("[UC-4] Pending Moderation Queue Size: " + pending.size());
        LectureNote approved = modController.moderateNote(modId, uploaded.getId(), NoteStatus.APPROVED, null);
        System.out.println("[UC-4] Note #" + approved.getId() + " transitioned to " + approved.getStatus());

        List<LectureNote> searchResults = noteController.searchNotes("CSE305");
        byte[] downloadedBytes = noteController.downloadNote(uploaded.getId());
        System.out.println("[UC-1] Public Search Hits for 'CSE305': " + searchResults.size()
                + " | Downloaded Payload: " + downloadedBytes.length + " bytes");
    }
}
