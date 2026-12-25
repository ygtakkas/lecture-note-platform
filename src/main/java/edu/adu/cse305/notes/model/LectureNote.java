/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Core LectureNote domain entity refined from Assignment #1 Note and
 *                      Assignment #3 LectureNote. Information Expert for PDF format/size
 *                      validation (BR-4), SHA-256 checksum integrity, and status transitions (BR-3).
 */
package edu.adu.cse305.notes.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;

public class LectureNote {

    public static final int MAX_FILE_SIZE = 20 * 1024 * 1024; // 20 MB (BR-4)
    public static final String PDF_MAGIC_HEADER = "%PDF-";
    public static final int MAX_REJECTION_REASON_LENGTH = 500;

    private final int id;
    private final int uploaderId;
    private final Course course;
    private final String title;
    private final String description;
    private final String fileName;
    private final int fileSize;
    private final byte[] pdfBlob;
    private String sha256Checksum;
    private NoteStatus status;
    private String rejectionReason;
    private Integer reviewedBy;
    private final LocalDateTime uploadDate;

    public LectureNote(
            int uploaderId,
            Course course,
            String title,
            String description,
            String fileName,
            byte[] pdfBlob) {
        this(0, uploaderId, course, title, description, fileName,
                pdfBlob == null ? 0 : pdfBlob.length, pdfBlob,
                null, NoteStatus.PENDING, null, null, LocalDateTime.now());
    }

    public LectureNote(
            int id,
            int uploaderId,
            Course course,
            String title,
            String description,
            String fileName,
            int fileSize,
            byte[] pdfBlob,
            String sha256Checksum,
            NoteStatus status,
            String rejectionReason,
            Integer reviewedBy,
            LocalDateTime uploadDate) {
        this.id = id;
        this.uploaderId = uploaderId;
        this.course = Objects.requireNonNull(course, "course must not be null");
        this.title = title == null ? "" : title.trim().replaceAll("\\s+", " ");
        this.description = description == null ? "" : description.trim();
        this.fileName = fileName == null ? "" : fileName.trim();
        this.pdfBlob = pdfBlob == null ? null : pdfBlob.clone();
        this.fileSize = pdfBlob != null ? pdfBlob.length : fileSize;
        this.sha256Checksum = sha256Checksum;
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.rejectionReason = rejectionReason;
        this.reviewedBy = reviewedBy;
        this.uploadDate = uploadDate == null ? LocalDateTime.now() : uploadDate;
    }

    public boolean validatePdf() {
        if (pdfBlob == null || pdfBlob.length == 0 || pdfBlob.length > MAX_FILE_SIZE) {
            return false;
        }
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            return false;
        }
        byte[] magic = PDF_MAGIC_HEADER.getBytes(StandardCharsets.US_ASCII);
        if (pdfBlob.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (pdfBlob[i] != magic[i]) {
                return false;
            }
        }
        return true;
    }

    public String computeChecksum() {
        if (pdfBlob == null || pdfBlob.length == 0) {
            throw new IllegalStateException("Cannot compute SHA-256 checksum without PDF payload.");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(pdfBlob);
            this.sha256Checksum = HexFormat.of().formatHex(hashBytes);
            return this.sha256Checksum;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", e);
        }
    }

    public void approve(int moderatorId) {
        ensurePending();
        this.status = NoteStatus.APPROVED;
        this.reviewedBy = moderatorId;
        this.rejectionReason = null;
    }

    public void reject(int moderatorId, String reason) {
        ensurePending();
        String cleaned = reason == null ? "" : reason.trim().replaceAll("\\s+", " ");
        if (cleaned.length() > MAX_REJECTION_REASON_LENGTH) {
            throw new IllegalArgumentException(
                    "Rejection reason cannot exceed " + MAX_REJECTION_REASON_LENGTH + " characters.");
        }
        this.status = NoteStatus.REJECTED;
        this.reviewedBy = moderatorId;
        this.rejectionReason = cleaned.isEmpty() ? null : cleaned;
    }

    public boolean isApproved() {
        return this.status == NoteStatus.APPROVED;
    }

    private void ensurePending() {
        if (this.status != NoteStatus.PENDING) {
            throw new IllegalStateException("Only PENDING lecture notes can be moderated.");
        }
    }

    public LectureNote withId(int newId) {
        return new LectureNote(newId, uploaderId, course, title, description, fileName,
                fileSize, pdfBlob, sha256Checksum, status, rejectionReason, reviewedBy, uploadDate);
    }

    public int getId() {
        return id;
    }

    public int getUploaderId() {
        return uploaderId;
    }

    public Course getCourse() {
        return course;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getFileName() {
        return fileName;
    }

    public int getFileSize() {
        return fileSize;
    }

    public byte[] getPdfBlob() {
        return pdfBlob == null ? null : pdfBlob.clone();
    }

    public String getSha256Checksum() {
        return sha256Checksum;
    }

    public NoteStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Integer getReviewedBy() {
        return reviewedBy;
    }

    public LocalDateTime getUploadDate() {
        return uploadDate;
    }
}
