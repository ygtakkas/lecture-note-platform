/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : In-memory NoteRepository adapter separating note metadata from binary
 *                      PDF payloads identically to the MySQL relational schema.
 */
package edu.adu.cse305.notes.repository;

import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class InMemoryNoteRepository implements NoteRepository {

    private final Map<Integer, LectureNote> metadataStore = new ConcurrentHashMap<>();
    private final Map<Integer, byte[]> blobStore = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(100);

    @Override
    public int save(LectureNote note) {
        int id = sequence.incrementAndGet();
        byte[] pdf = note.getPdfBlob();
        if (pdf != null) {
            blobStore.put(id, pdf);
        }
        LectureNote metadataOnly = new LectureNote(
                id,
                note.getUploaderId(),
                note.getCourse().withId(id),
                note.getTitle(),
                note.getDescription(),
                note.getFileName(),
                note.getFileSize(),
                null,
                note.getSha256Checksum(),
                note.getStatus(),
                note.getRejectionReason(),
                note.getReviewedBy(),
                note.getUploadDate());
        metadataStore.put(id, metadataOnly);
        return id;
    }

    @Override
    public Optional<LectureNote> findById(int id) {
        LectureNote stored = metadataStore.get(id);
        return stored == null ? Optional.empty() : Optional.of(copyOf(stored));
    }

    private LectureNote copyOf(LectureNote src) {
        return new LectureNote(
                src.getId(),
                src.getUploaderId(),
                src.getCourse(),
                src.getTitle(),
                src.getDescription(),
                src.getFileName(),
                src.getFileSize(),
                null,
                src.getSha256Checksum(),
                src.getStatus(),
                src.getRejectionReason(),
                src.getReviewedBy(),
                src.getUploadDate());
    }

    @Override
    public List<LectureNote> findApproved(String keyword) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return metadataStore.values().stream()
                .filter(LectureNote::isApproved)
                .filter(n -> q.isEmpty()
                        || n.getCourse().getCourseCode().toLowerCase(Locale.ROOT).contains(q)
                        || n.getCourse().getCourseName().toLowerCase(Locale.ROOT).contains(q)
                        || n.getTitle().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparingInt(LectureNote::getId).reversed())
                .toList();
    }

    @Override
    public List<LectureNote> findPending() {
        return metadataStore.values().stream()
                .filter(n -> n.getStatus() == NoteStatus.PENDING)
                .sorted(Comparator.comparingInt(LectureNote::getId))
                .toList();
    }

    @Override
    public Optional<byte[]> findPdfContentById(int id) {
        byte[] data = blobStore.get(id);
        return data == null ? Optional.empty() : Optional.of(data.clone());
    }

    @Override
    public boolean updateStatus(int noteId, NoteStatus status, int moderatorId, String rejectionReason) {
        LectureNote existing = metadataStore.get(noteId);
        if (existing == null || existing.getStatus() != NoteStatus.PENDING) {
            return false;
        }
        LectureNote updated = new LectureNote(
                existing.getId(),
                existing.getUploaderId(),
                existing.getCourse(),
                existing.getTitle(),
                existing.getDescription(),
                existing.getFileName(),
                existing.getFileSize(),
                null,
                existing.getSha256Checksum(),
                status,
                status == NoteStatus.REJECTED ? rejectionReason : null,
                moderatorId,
                existing.getUploadDate());
        metadataStore.put(noteId, updated);
        return true;
    }
}
