package com.fsm.api.repository;

import com.fsm.api.entity.UserAccount;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserAccount, Long> {

    /** Expects an already lowercased email. */
    Optional<UserAccount> findByEmail(String email);

    /** Expects an already lowercased email. */
    boolean existsByEmail(String email);
}
