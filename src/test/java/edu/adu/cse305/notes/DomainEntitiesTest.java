/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : TDD JUnit 5 tests for Information Expert domain classes
 *                      (User, Course, LectureNote) covering BR-3, BR-4, and BR-5.
 */
package edu.adu.cse305.notes;

import edu.adu.cse305.notes.model.Course;
import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;
import edu.adu.cse305.notes.model.Role;
import edu.adu.cse305.notes.model.User;
import edu.adu.cse305.notes.service.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class DomainEntitiesTest {

    private static final byte[] SAMPLE_PDF =
            "%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Test
    void courseNormalizesCodeAndValidatesAlphanumericFormat() {
        Course valid = new Course(10, " cse 305 ", "  Software Engineering  ");
        assertTrue(valid.isValid());
        assertEquals("CSE305", valid.getCourseCode());
        assertEquals("Software Engineering", valid.getCourseName());
    }

    @ParameterizedTest
    @CsvSource({
            "'', 'Software Engineering'",
            "'   ', 'Software Engineering'",
            "'CSE-305!', 'Software Engineering'",
            "'CSE305', ''",
            "'CSE305', '   '"
    })
    void courseIsInvalidWhenCodeOrNameViolatesRules(String code, String name) {
        Course invalid = new Course(0, code, name);
        assertFalse(invalid.isValid());
    }

    @Test
    void lectureNoteDefaultsToPendingAndComputesSha256Checksum() {
        Course course = new Course(10, "CSE305", "Software Engineering");
        LectureNote note = new LectureNote(1, course, "Week 1 UML Notes", "Class diagrams summary", "week1.pdf", SAMPLE_PDF);

        assertEquals(NoteStatus.PENDING, note.getStatus());
        assertTrue(note.validatePdf());

        String checksum = note.computeChecksum();
        assertNotNull(checksum);
        assertEquals(64, checksum.length());
        assertEquals(checksum, note.getSha256Checksum());
    }

    @Test
    void lectureNoteValidatePdfRejectsNonPdfMagicBytesAndWrongExtension() {
        Course course = new Course(10, "CSE305", "Software Engineering");
        LectureNote fakePdf = new LectureNote(1, course, "Fake", "Desc", "fake.pdf",
                "Plain text without PDF header".getBytes(StandardCharsets.UTF_8));
        LectureNote wrongExt = new LectureNote(1, course, "Exe", "Desc", "malware.exe", SAMPLE_PDF);

        assertFalse(fakePdf.validatePdf());
        assertFalse(wrongExt.validatePdf());
    }

    @Test
    void lectureNoteValidatePdfEnforces20MbBoundary() {
        Course course = new Course(10, "CSE305", "Software Engineering");

        byte[] exact20Mb = new byte[LectureNote.MAX_FILE_SIZE];
        byte[] header = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(header, 0, exact20Mb, 0, header.length);
        LectureNote boundaryNote = new LectureNote(1, course, "Boundary", "", "exact.pdf", exact20Mb);
        assertTrue(boundaryNote.validatePdf());

        byte[] over20Mb = new byte[LectureNote.MAX_FILE_SIZE + 1];
        System.arraycopy(header, 0, over20Mb, 0, header.length);
        LectureNote oversizedNote = new LectureNote(1, course, "Oversized", "", "over.pdf", over20Mb);
        assertFalse(oversizedNote.validatePdf());
    }

    @Test
    void lectureNoteStateMachineAllowsSingleTransitionFromPending() {
        Course course = new Course(10, "CSE305", "Software Engineering");
        LectureNote note = new LectureNote(1, course, "Week 2 Notes", "", "w2.pdf", SAMPLE_PDF);

        note.approve(99);
        assertEquals(NoteStatus.APPROVED, note.getStatus());
        assertTrue(note.isApproved());
        assertEquals(99, note.getReviewedBy());

        assertThrows(IllegalStateException.class, () -> note.reject(99, "Too late"));
    }

    @Test
    void lectureNoteRejectTrimsReasonAndRejectsExcessiveReasonLength() {
        Course course = new Course(10, "CSE305", "Software Engineering");
        LectureNote note = new LectureNote(1, course, "Scan", "", "scan.pdf", SAMPLE_PDF);

        String tooLong = "x".repeat(501);
        assertThrows(IllegalArgumentException.class, () -> note.reject(2, tooLong));

        note.reject(2, "  Unreadable   low-DPI scan  ");
        assertEquals(NoteStatus.REJECTED, note.getStatus());
        assertEquals("Unreadable low-DPI scan", note.getRejectionReason());
    }

    @Test
    void userVerifiesHashedPasswordAndRoleCapabilities() {
        String hash = PasswordHasher.hash("SecurePass123");
        User student = new User(1, "251805133", "Yigit Akkas", "yigit@stu.adu.edu.tr", hash, Role.STUDENT);
        User moderator = new User(2, null, "Mod User", "mod@adu.edu.tr", hash, Role.MODERATOR);

        assertTrue(student.verifyPassword("SecurePass123"));
        assertFalse(student.verifyPassword("WrongPass"));
        assertTrue(student.canUpload());
        assertFalse(student.isModerator());
        assertTrue(moderator.isModerator());
    }
}
