/*
 * Name(s) Surname(s) : Yigit Akkas
 * Student No(s)#     : 251805133
 * Course             : CSE 305 - Software Engineering (Assignment #4 - Construction Phase)
 * General Comments   : Pure Fabrication persistence contract for User entities (GRASP Low Coupling).
 */
package edu.adu.cse305.notes.repository;

import edu.adu.cse305.notes.model.User;

import java.util.Optional;

public interface UserRepository {

    int save(User user);

    Optional<User> findById(int id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
