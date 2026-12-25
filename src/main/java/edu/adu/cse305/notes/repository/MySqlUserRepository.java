/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : MySQL JDBC implementation of UserRepository using prepared statements.
 */
package edu.adu.cse305.notes.repository;

import edu.adu.cse305.notes.model.Role;
import edu.adu.cse305.notes.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.Optional;

public class MySqlUserRepository implements UserRepository {

    private final DatabaseConfig dbConfig;

    public MySqlUserRepository(DatabaseConfig dbConfig) {
        this.dbConfig = dbConfig;
    }

    @Override
    public int save(User user) {
        String sql = "INSERT INTO users (student_number, full_name, email, password_hash, role) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getStudentNumber());
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getRole().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new IllegalStateException("Failed to retrieve generated user ID.");
        } catch (SQLException e) {
            throw new RuntimeException("Database error while saving user.", e);
        }
    }

    @Override
    public Optional<User> findById(int id) {
        String sql = "SELECT id, student_number, full_name, email, password_hash, role FROM users WHERE id = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while querying user by ID.", e);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) {
        String sql = "SELECT id, student_number, full_name, email, password_hash, role FROM users WHERE email = ?";
        try (Connection conn = dbConfig.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while querying user by email.", e);
        }
    }

    @Override
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id"),
                rs.getString("student_number"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")));
    }
}
