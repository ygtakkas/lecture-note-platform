/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Academic Course entity (BR-5). Acts as GRASP Information Expert for
 *                      validating institutional courseCode and courseName metadata.
 */
package edu.adu.cse305.notes.model;

import java.util.Locale;
import java.util.regex.Pattern;

public class Course {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9]{2,30}$");
    private static final int MAX_NAME_LENGTH = 190;

    private final int id;
    private final String courseCode;
    private final String courseName;

    public Course(int id, String courseCode, String courseName) {
        this.id = id;
        this.courseCode = courseCode == null
                ? ""
                : courseCode.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        this.courseName = courseName == null
                ? ""
                : courseName.trim().replaceAll("\\s+", " ");
    }

    public boolean isValid() {
        return !courseCode.isEmpty()
                && CODE_PATTERN.matcher(courseCode).matches()
                && !courseName.isEmpty()
                && courseName.length() <= MAX_NAME_LENGTH;
    }

    public Course withId(int newId) {
        return new Course(newId, this.courseCode, this.courseName);
    }

    public int getId() {
        return id;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getCourseName() {
        return courseName;
    }
}
