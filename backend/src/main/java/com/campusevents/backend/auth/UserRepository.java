package com.campusevents.backend.auth;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findByEmail(String email);
    User save(User user);

    default Optional<User> findById(Long id) {
        return Optional.empty();
    }
}