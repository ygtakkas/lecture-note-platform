/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : TDD JUnit 5 + Mockito unit tests isolating NoteService from
 *                      database persistence via mocked NoteRepository & UserRepository.
 */
package edu.adu.cse305.notes;

import edu.adu.cse305.notes.model.Course;
import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;
import edu.adu.cse305.notes.model.Role;
import edu.adu.cse305.notes.model.User;
import edu.adu.cse305.notes.repository.NoteRepository;
import edu.adu.cse305.notes.repository.UserRepository;
import edu.adu.cse305.notes.service.NoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    private static final byte[] VALID_PDF =
            "%PDF-1.4 valid lecture note payload".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private NoteRepository noteRepo;

    @Mock
    private UserRepository userRepo;

    private NoteService noteService;
    private User student;
    private User moderator;

    @BeforeEach
    void setUp() {
        noteService = new NoteService(noteRepo, userRepo);
        student = new User(1, "251805133", "Yigit Akkas", "yigit@stu.adu.edu.tr", "hash", Role.STUDENT);
        moderator = new User(2, null, "Dr. Reviewer", "mod@adu.edu.tr", "hash", Role.MODERATOR);
    }

    @Test
    void uploadSetsPendingStatusComputesSha256AndPersistsViaRepository() {
        when(userRepo.findById(1)).thenReturn(Optional.of(student));
        when(noteRepo.save(any(LectureNote.class))).thenReturn(101);

        LectureNote saved = noteService.uploadNote(
                1, "cse305", "Software Engineering", "Week 1 Notes", "Intro", "week1.pdf", VALID_PDF);

        assertEquals(101, saved.getId());
        assertEquals(NoteStatus.PENDING, saved.getStatus());
        assertEquals("CSE305", saved.getCourse().getCourseCode());
        assertNotNull(saved.getSha256Checksum());
        assertEquals(64, saved.getSha256Checksum().length());
        verify(noteRepo, times(1)).save(any(LectureNote.class));
    }

    @Test
    void uploadThrowsWhenFileSizeExceeds20Mb() {
        when(userRepo.findById(1)).thenReturn(Optional.of(student));
        byte[] oversized = new byte[LectureNote.MAX_FILE_SIZE + 10];
        byte[] hdr = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(hdr, 0, oversized, 0, hdr.length);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                noteService.uploadNote(1, "CSE305", "Software Engineering", "Large", "", "large.pdf", oversized));

        assertTrue(ex.getMessage().contains("20 MB"));
        verify(noteRepo, never()).save(any());
    }

    @Test
    void uploadThrowsForNonPdfContent() {
        when(userRepo.findById(1)).thenReturn(Optional.of(student));
        byte[] plainText = "Plain text not a PDF".getBytes(StandardCharsets.UTF_8);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                noteService.uploadNote(1, "CSE305", "Software Engineering", "Fake PDF", "", "fake.pdf", plainText));

        assertTrue(ex.getMessage().contains("PDF"));
        verify(noteRepo, never()).save(any());
    }

    @Test
    void uploadThrowsWhenCourseMetadataOrTitleIsMissing() {
        when(userRepo.findById(1)).thenReturn(Optional.of(student));

        assertThrows(IllegalArgumentException.class, () ->
                noteService.uploadNote(1, "  ", "Software Engineering", "Week 1", "", "w1.pdf", VALID_PDF));
        assertThrows(IllegalArgumentException.class, () ->
                noteService.uploadNote(1, "CSE305", "   ", "Week 1", "", "w1.pdf", VALID_PDF));
        assertThrows(IllegalArgumentException.class, () ->
                noteService.uploadNote(1, "CSE305", "Software Engineering", "   ", "", "w1.pdf", VALID_PDF));

        verify(noteRepo, never()).save(any());
    }

    @Test
    void uploadThrowsWhenUserIsNotAuthenticated() {
        when(userRepo.findById(999)).thenReturn(Optional.empty());

        assertThrows(SecurityException.class, () ->
                noteService.uploadNote(999, "CSE305", "Software Engineering", "Week 1", "", "w1.pdf", VALID_PDF));
        verify(noteRepo, never()).save(any());
    }

    @Test
    void searchApprovedTrimsKeywordAndDelegatesToRepository() {
        LectureNote approved = new LectureNote(1, new Course(10, "CSE305", "Software Engineering"),
                "GRASP Summary", "", "grasp.pdf", VALID_PDF).withId(55);
        approved.approve(2);
        when(noteRepo.findApproved("CSE305")).thenReturn(List.of(approved));

        List<LectureNote> results = noteService.searchApproved("  CSE305  ");

        assertEquals(1, results.size());
        assertEquals(55, results.get(0).getId());
        verify(noteRepo).findApproved("CSE305");
    }

    @Test
    void downloadNoteStreamsBytesForApprovedNoteAndBlocksPendingNotes() {
        LectureNote pending = new LectureNote(1, new Course(10, "CSE305", "Software Engineering"),
                "Pending Note", "", "p.pdf", VALID_PDF).withId(10);
        when(noteRepo.findById(10)).thenReturn(Optional.of(pending));

        assertThrows(NoSuchElementException.class, () -> noteService.downloadNote(10));
        verify(noteRepo, never()).findPdfContentById(10);

        LectureNote approved = new LectureNote(1, new Course(10, "CSE305", "Software Engineering"),
                "Approved Note", "", "a.pdf", VALID_PDF).withId(11);
        approved.approve(2);
        when(noteRepo.findById(11)).thenReturn(Optional.of(approved));
        when(noteRepo.findPdfContentById(11)).thenReturn(Optional.of(VALID_PDF));

        assertArrayEquals(VALID_PDF, noteService.downloadNote(11));
    }

    @Test
    void moderateNoteApprovesAndRejectsWithPrivilegeAndSelfReviewChecks() {
        LectureNote pending = new LectureNote(1, new Course(10, "CSE305", "Software Engineering"),
                "Week 5 Notes", "", "w5.pdf", VALID_PDF).withId(77);

        when(userRepo.findById(1)).thenReturn(Optional.of(student));
        assertThrows(SecurityException.class, () ->
                noteService.moderateNote(1, 77, NoteStatus.APPROVED, null));

        when(userRepo.findById(2)).thenReturn(Optional.of(moderator));
        when(noteRepo.findById(77)).thenReturn(Optional.of(pending));
        when(noteRepo.updateStatus(77, NoteStatus.APPROVED, 2, null)).thenReturn(true);

        LectureNote updated = noteService.moderateNote(2, 77, NoteStatus.APPROVED, null);
        assertEquals(NoteStatus.APPROVED, updated.getStatus());

        // Moderator cannot review their own upload
        LectureNote ownPending = new LectureNote(2, new Course(10, "CSE305", "Software Engineering"),
                "Mod Own Note", "", "own.pdf", VALID_PDF).withId(78);
        when(noteRepo.findById(78)).thenReturn(Optional.of(ownPending));
        assertThrows(IllegalArgumentException.class, () ->
                noteService.moderateNote(2, 78, NoteStatus.APPROVED, null));
    }
}
