package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.User;
import com.kineticassist.backend.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByVerificationToken(String verificationToken);

    Optional<User> findByPasswordResetToken(String passwordResetToken);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRole(Role role);

    long countByRole(Role role);

    long countByRoleAndActiveTrue(Role role);

    List<User> findByRoleAndActive(Role role, boolean active);
}
