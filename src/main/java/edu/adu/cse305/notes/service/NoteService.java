/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Core application service coordinating UC-1 (Search & Download),
 *                      UC-3 (Upload Lecture Note), and UC-4 (Review & Moderate Note).
 *                      Applies GRASP Creator, Low Coupling, and High Cohesion.
 */
package edu.adu.cse305.notes.service;

import edu.adu.cse305.notes.model.Course;
import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;
import edu.adu.cse305.notes.model.Role;
import edu.adu.cse305.notes.model.User;
import edu.adu.cse305.notes.repository.NoteRepository;
import edu.adu.cse305.notes.repository.UserRepository;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

public class NoteService {

    private final NoteRepository noteRepo;
    private final UserRepository userRepo;

    public NoteService(NoteRepository noteRepo, UserRepository userRepo) {
        this.noteRepo = Objects.requireNonNull(noteRepo, "noteRepo must not be null");
        this.userRepo = Objects.requireNonNull(userRepo, "userRepo must not be null");
    }

    public List<LectureNote> searchApproved(String keyword) {
        String query = keyword == null ? "" : keyword.trim();
        return noteRepo.findApproved(query);
    }

    public byte[] downloadNote(int noteId) {
        LectureNote note = noteRepo.findById(noteId)
                .orElseThrow(() -> new NoSuchElementException("Lecture note not found: " + noteId));

        if (!note.isApproved()) {
            throw new NoSuchElementException("Lecture note is not publicly available: " + noteId);
        }

        return noteRepo.findPdfContentById(noteId)
                .orElseThrow(() -> new NoSuchElementException("PDF binary payload missing for note: " + noteId));
    }

    public LectureNote uploadNote(
            int userId,
            String courseCode,
            String courseName,
            String title,
            String description,
            String fileName,
            byte[] pdfBytes) {
        User uploader = userRepo.findById(userId)
                .orElseThrow(() -> new SecurityException("Authentication required to upload lecture notes (BR-2)."));

        if (!uploader.canUpload()) {
            throw new SecurityException("Account is not authorized to upload lecture notes (BR-2).");
        }

        Course course = new Course(0, courseCode, courseName);
        if (!course.isValid()) {
            throw new IllegalArgumentException(
                    "Error: Mandatory Course Code (alphanumeric) and Course Name are required (BR-5).");
        }

        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.isEmpty() || cleanTitle.length() > 190) {
            throw new IllegalArgumentException("Error: Lecture note title is required (max 190 characters).");
        }

        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("Error: Only PDF documents are permitted.");
        }
        if (pdfBytes.length > LectureNote.MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Error: File size cannot exceed 20 MB.");
        }

        LectureNote note = new LectureNote(uploader.getId(), course, cleanTitle, description, fileName, pdfBytes);
        if (!note.validatePdf()) {
            throw new IllegalArgumentException("Error: Only PDF documents are permitted.");
        }

        note.computeChecksum();
        int generatedId = noteRepo.save(note);
        return note.withId(generatedId);
    }

    public List<LectureNote> getPendingNotes(int moderatorId) {
        requireModerator(moderatorId);
        return noteRepo.findPending();
    }

    public LectureNote moderateNote(int moderatorId, int noteId, NoteStatus decision, String reason) {
        User reviewer = requireModerator(moderatorId);

        if (decision != NoteStatus.APPROVED && decision != NoteStatus.REJECTED) {
            throw new IllegalArgumentException("Moderation decision must be APPROVED or REJECTED.");
        }

        LectureNote note = noteRepo.findById(noteId)
                .orElseThrow(() -> new NoSuchElementException("Lecture note not found: " + noteId));

        if (note.getUploaderId() == reviewer.getId() && reviewer.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Moderators cannot review their own uploaded notes.");
        }

        if (decision == NoteStatus.APPROVED) {
            note.approve(reviewer.getId());
        } else {
            note.reject(reviewer.getId(), reason);
        }

        boolean updated = noteRepo.updateStatus(
                note.getId(), note.getStatus(), reviewer.getId(), note.getRejectionReason());
        if (!updated) {
            throw new IllegalStateException("Concurrent moderation conflict: note is no longer PENDING.");
        }

        return note;
    }

    private User requireModerator(int userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new SecurityException("Authentication required."));
        if (!user.isModerator()) {
            throw new SecurityException("Moderator or Administrator privileges required (UC-4).");
        }
        return user;
    }
}
