/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : MySQL relational schema separating indexed note metadata from
 *                      LONGBLOB binary payloads for < 2.0s search performance (FURPS+).
 */

CREATE DATABASE IF NOT EXISTS note_sharing_system
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE note_sharing_system;

CREATE TABLE IF NOT EXISTS users (
    id             INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    student_number VARCHAR(30)  NULL UNIQUE,
    full_name      VARCHAR(120) NOT NULL,
    email          VARCHAR(190) NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    role           ENUM('STUDENT', 'MODERATOR', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS courses (
    id          INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    course_code VARCHAR(30)  NOT NULL UNIQUE,
    course_name VARCHAR(190) NOT NULL,
    INDEX idx_courses_name (course_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS lecture_notes (
    id               INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    uploader_id      INT UNSIGNED NOT NULL,
    course_id        INT UNSIGNED NOT NULL,
    title            VARCHAR(190) NOT NULL,
    description      VARCHAR(500) NULL,
    file_name        VARCHAR(255) NOT NULL,
    file_size        INT UNSIGNED NOT NULL,
    sha256_checksum  CHAR(64)     NOT NULL,
    status           ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(500) NULL,
    reviewed_by      INT UNSIGNED NULL,
    upload_date      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at      DATETIME     NULL,
    INDEX idx_notes_status_date (status, upload_date),
    INDEX idx_notes_title (title),
    CONSTRAINT fk_notes_uploader FOREIGN KEY (uploader_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notes_course   FOREIGN KEY (course_id)   REFERENCES courses(id) ON DELETE RESTRICT,
    CONSTRAINT fk_notes_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS lecture_note_files (
    note_id  INT UNSIGNED PRIMARY KEY,
    pdf_blob LONGBLOB NOT NULL,
    CONSTRAINT fk_note_files_note FOREIGN KEY (note_id) REFERENCES lecture_notes(id) ON DELETE CASCADE
) ENGINE=InnoDB;
