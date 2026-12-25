/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : MySQL JDBC implementation of NoteRepository executing atomic
 *                      database transactions for LONGBLOB persistence while keeping list
 *                      queries free of binary columns for < 2.0s latency (FURPS+).
 */
package edu.adu.cse305.notes.repository;

import edu.adu.cse305.notes.model.Course;
import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySqlNoteRepository implements NoteRepository {

    private final DatabaseConfig dbConfig;

    public MySqlNoteRepository(DatabaseConfig dbConfig) {
        this.dbConfig = dbConfig;
    }

    @Override
    public int save(LectureNote note) {
        try (Connection conn = dbConfig.openConnection()) {
            conn.setAutoCommit(false);
            try {
                int courseId = upsertCourse(conn, note.getCourse());
                int noteId = insertNoteMetadata(conn, note, courseId);
                insertPdfBlob(conn, noteId, note.getPdfBlob());
                conn.commit();
                return noteId;
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Atomic LONGBLOB upload transaction failed.", e);
        }
    }

    @Override
    public Optional<LectureNote> findById(int id) {
        String sql = """
                SELECT n.id, n.uploader_id, n.title, n.description, n.file_name, n.file_size,
                       n.sha256_checksum, n.status, n.rejection_reason, n.reviewed_by, n.upload_date,
                       c.id AS course_id, c.course_code, c.course_name
                FROM lecture_notes n
                JOIN courses c ON c.id = n.course_id
                WHERE n.id = ?
                """;
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapMetadataRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while finding lecture note.", e);
        }
    }

    @Override
    public List<LectureNote> findApproved(String keyword) {
        String filter = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = """
                SELECT n.id, n.uploader_id, n.title, n.description, n.file_name, n.file_size,
                       n.sha256_checksum, n.status, n.rejection_reason, n.reviewed_by, n.upload_date,
                       c.id AS course_id, c.course_code, c.course_name
                FROM lecture_notes n
                JOIN courses c ON c.id = n.course_id
                WHERE n.status = 'APPROVED'
                  AND (c.course_code LIKE ? OR c.course_name LIKE ? OR n.title LIKE ?)
                ORDER BY n.upload_date DESC, n.id DESC
                """;
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, filter);
            ps.setString(2, filter);
            ps.setString(3, filter);
            List<LectureNote> notes = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    notes.add(mapMetadataRow(rs));
                }
            }
            return notes;
        } catch (SQLException e) {
            throw new RuntimeException("Database error during approved note search.", e);
        }
    }

    @Override
    public List<LectureNote> findPending() {
        String sql = """
                SELECT n.id, n.uploader_id, n.title, n.description, n.file_name, n.file_size,
                       n.sha256_checksum, n.status, n.rejection_reason, n.reviewed_by, n.upload_date,
                       c.id AS course_id, c.course_code, c.course_name
                FROM lecture_notes n
                JOIN courses c ON c.id = n.course_id
                WHERE n.status = 'PENDING'
                ORDER BY n.upload_date ASC, n.id ASC
                """;
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<LectureNote> notes = new ArrayList<>();
            while (rs.next()) {
                notes.add(mapMetadataRow(rs));
            }
            return notes;
        } catch (SQLException e) {
            throw new RuntimeException("Database error while loading pending moderation queue.", e);
        }
    }

    @Override
    public Optional<byte[]> findPdfContentById(int id) {
        String sql = "SELECT pdf_blob FROM lecture_note_files WHERE note_id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(rs.getBytes("pdf_blob")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while streaming PDF LONGBLOB.", e);
        }
    }

    @Override
    public boolean updateStatus(int noteId, NoteStatus status, int moderatorId, String rejectionReason) {
        String sql = """
                UPDATE lecture_notes
                SET status = ?, reviewed_by = ?, rejection_reason = ?, reviewed_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'PENDING'
                """;
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, moderatorId);
            if (rejectionReason == null) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, rejectionReason);
            }
            ps.setInt(4, noteId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RuntimeException("Database error while updating moderation status.", e);
        }
    }

    private int upsertCourse(Connection conn, Course course) throws SQLException {
        try (PreparedStatement find = conn.prepareStatement("SELECT id FROM courses WHERE course_code = ?")) {
            find.setString(1, course.getCourseCode());
            try (ResultSet rs = find.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }
        try (PreparedStatement ins = conn.prepareStatement(
                "INSERT INTO courses (course_code, course_name) VALUES (?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ins.setString(1, course.getCourseCode());
            ins.setString(2, course.getCourseName());
            ins.executeUpdate();
            try (ResultSet keys = ins.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Unable to resolve course ID.");
    }

    private int insertNoteMetadata(Connection conn, LectureNote note, int courseId) throws SQLException {
        String sql = """
                INSERT INTO lecture_notes
                    (uploader_id, course_id, title, description, file_name, file_size, sha256_checksum, status, upload_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, note.getUploaderId());
            ps.setInt(2, courseId);
            ps.setString(3, note.getTitle());
            ps.setString(4, note.getDescription());
            ps.setString(5, note.getFileName());
            ps.setInt(6, note.getFileSize());
            ps.setString(7, note.getSha256Checksum());
            ps.setString(8, note.getStatus().name());
            ps.setTimestamp(9, Timestamp.valueOf(note.getUploadDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Unable to retrieve generated lecture note ID.");
    }

    private void insertPdfBlob(Connection conn, int noteId, byte[] pdfBlob) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO lecture_note_files (note_id, pdf_blob) VALUES (?, ?)")) {
            ps.setInt(1, noteId);
            ps.setBytes(2, pdfBlob);
            ps.executeUpdate();
        }
    }

    private LectureNote mapMetadataRow(ResultSet rs) throws SQLException {
        Course course = new Course(
                rs.getInt("course_id"),
                rs.getString("course_code"),
                rs.getString("course_name"));
        int rev = rs.getInt("reviewed_by");
        Integer reviewedBy = rs.wasNull() ? null : rev;
        Timestamp ts = rs.getTimestamp("upload_date");
        return new LectureNote(
                rs.getInt("id"),
                rs.getInt("uploader_id"),
                course,
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("file_name"),
                rs.getInt("file_size"),
                null,
                rs.getString("sha256_checksum"),
                NoteStatus.valueOf(rs.getString("status")),
                rs.getString("rejection_reason"),
                reviewedBy,
                ts == null ? null : ts.toLocalDateTime());
    }
}
