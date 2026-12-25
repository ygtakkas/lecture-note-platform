# Student Lecture Note Sharing Platform (CSE 305 — Assignment #4)

**Unified Process — Construction Phase Deliverable**  
**Student:** Yiğit Akkaş (`251805133`)  
**Stack:** Java 17+ (Maven), JUnit 5, Mockito 5, JaCoCo, MySQL 8 (`LONGBLOB` + `SHA-256`)

## Architecture & GRASP Responsibilities

| Package | Classes | Primary GRASP Patterns |
|---|---|---|
| `edu.adu.cse305.notes.controller` | `AuthController`, `NoteController`, `ModerationController` | **Controller**, **Low Coupling** |
| `edu.adu.cse305.notes.service` | `AuthService`, `NoteService`, `PasswordHasher` | **Creator**, **High Cohesion**, **Low Coupling** |
| `edu.adu.cse305.notes.model` | `User`, `Course`, `LectureNote`, `Role`, `NoteStatus` | **Information Expert**, **High Cohesion** |
| `edu.adu.cse305.notes.repository` | `NoteRepository`, `UserRepository`, `MySqlNoteRepository`, `MySqlUserRepository`, `InMemory*` | **Pure Fabrication**, **Indirection**, **Low Coupling** |

## Build, Test & Code Coverage

Run all JUnit 5 + Mockito unit/integration tests and generate the JaCoCo coverage report:

```bash
./mvnw clean test
```

On Windows PowerShell:

```powershell
.\mvnw.cmd clean test
```

JaCoCo HTML/CSV coverage reports are generated under `target/site/jacoco/index.html`.
