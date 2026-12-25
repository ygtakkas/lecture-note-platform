/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : GRASP Use-Case Controller handling UC-1 (searchNotes, downloadNote)
 *                      and UC-3 (uploadNote) system events without embedding business logic.
 */
package edu.adu.cse305.notes.controller;

import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.service.NoteService;

import java.util.List;
import java.util.Objects;

public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = Objects.requireNonNull(noteService, "noteService must not be null");
    }

    public List<LectureNote> searchNotes(String keyword) {
        return noteService.searchApproved(keyword);
    }

    public byte[] downloadNote(int noteId) {
        return noteService.downloadNote(noteId);
    }

    public LectureNote uploadNote(
            int userId,
            String courseCode,
            String courseName,
            String title,
            String description,
            String fileName,
            byte[] pdfBytes) {
        return noteService.uploadNote(userId, courseCode, courseName, title, description, fileName, pdfBytes);
    }
}
