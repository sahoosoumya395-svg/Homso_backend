package com.homso.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.homso.entity.User;
import com.homso.enums.RoleType;

public interface UserRepository
        extends JpaRepository<User, Long> {

    // Existing authentication methods
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // Existing admin dashboard method
    long countByRole(RoleType role);

    // Get patients with pagination
    Page<User> findByRole(
            RoleType role,
            Pageable pageable
    );

    // Find patient by ID and role
    Optional<User> findByUserIdAndRole(
            Long userId,
            RoleType role
    );

    // Search patients
    Page<User>
    findByRoleAndNameContainingIgnoreCaseOrRoleAndEmailContainingIgnoreCaseOrRoleAndMobileNumberContaining(
            RoleType role1,
            String name,
            RoleType role2,
            String email,
            RoleType role3,
            String mobileNumber,
            Pageable pageable
    );
}