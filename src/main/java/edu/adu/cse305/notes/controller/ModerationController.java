/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : GRASP Use-Case Controller handling UC-4 (getPendingNotes, moderateNote)
 *                      system events from SSD 2.4.
 */
package edu.adu.cse305.notes.controller;

import edu.adu.cse305.notes.model.LectureNote;
import edu.adu.cse305.notes.model.NoteStatus;
import edu.adu.cse305.notes.service.NoteService;

import java.util.List;
import java.util.Objects;

public class ModerationController {

    private final NoteService noteService;

    public ModerationController(NoteService noteService) {
        this.noteService = Objects.requireNonNull(noteService, "noteService must not be null");
    }

    public List<LectureNote> getPendingNotes(int moderatorId) {
        return noteService.getPendingNotes(moderatorId);
    }

    public LectureNote moderateNote(int moderatorId, int noteId, NoteStatus decision, String reason) {
        return noteService.moderateNote(moderatorId, noteId, decision, reason);
    }
}
