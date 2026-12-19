package com.campusevents.backend.auth;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@Primary
@Profile({"b17-db", "postgres"})
public class JdbcUserRepository implements UserRepository {
    private final JdbcClient jdbc;

    public JdbcUserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jdbc.sql("""
                SELECT id, email, password_hash, full_name, role, active, student_group
                FROM users WHERE lower(email) = lower(:email)
                """).param("email", email).query((row, index) -> new User(
                        row.getLong("id"), row.getString("email"), row.getString("password_hash"),
                        row.getString("full_name"), Role.valueOf(row.getString("role")), row.getBoolean("active"),
                        row.getString("student_group")))
                .optional();
    }

    @Override
    public User save(User user) {
        String sql = user.getId() == null ? """
                INSERT INTO users(email, password_hash, full_name, role, active, student_group)
                VALUES (:email, :hash, :name, :role, :active, :studentGroup) RETURNING id
                """ : """
                UPDATE users SET email = :email, password_hash = :hash, full_name = :name,
                    role = :role, active = :active, student_group = :studentGroup WHERE id = :id RETURNING id
                """;
        var statement = jdbc.sql(sql).param("email", user.getEmail()).param("hash", user.getPasswordHash())
                .param("name", user.getFullName()).param("role", user.getRole().name()).param("active", user.isActive())
                .param("studentGroup", user.getStudentGroup(), Types.VARCHAR);
        if (user.getId() != null) statement.param("id", user.getId());
        user.setId(statement.query(Long.class).single());
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return jdbc.sql("""
                SELECT id, email, password_hash, full_name, role, active, student_group
                FROM users WHERE id = :id
                """).param("id", id).query((row, index) -> new User(
                        row.getLong("id"), row.getString("email"), row.getString("password_hash"),
                        row.getString("full_name"), Role.valueOf(row.getString("role")), row.getBoolean("active"),
                        row.getString("student_group")))
                .optional();
    }

    @Override
    public List<User> findByRole(Role role) {
        if (role == null) {
            return List.of();
        }
        return jdbc.sql("""
                SELECT id, email, password_hash, full_name, role, active, student_group
                FROM users WHERE role = :role ORDER BY id ASC
                """).param("role", role.name()).query((row, index) -> new User(
                        row.getLong("id"), row.getString("email"), row.getString("password_hash"),
                        row.getString("full_name"), Role.valueOf(row.getString("role")), row.getBoolean("active"),
                        row.getString("student_group")))
                .list();
    }
}