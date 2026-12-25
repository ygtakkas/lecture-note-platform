/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Pure Fabrication persistence contract for LectureNote entities,
 *                      decoupling NoteService from JDBC/MySQL LONGBLOB queries (GRASP Low Coupling).
 */
package edu.adu.cse305.notes.repository;

import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;

import java.util.List;
import java.util.Optional;

public interface NoteRepository {

    int save(LectureNote note);

    Optional<LectureNote> findById(int id);

    List<LectureNote> findApproved(String keyword);

    List<LectureNote> findPending();

    Optional<byte[]> findPdfContentById(int id);

    boolean updateStatus(int noteId, NoteStatus status, int moderatorId, String rejectionReason);
}
