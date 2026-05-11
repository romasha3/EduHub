package com.example.EduHub.repository;

import com.example.EduHub.entity.Role;
import com.example.EduHub.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    long countByRole(Role role);

    long countByRoleAndGroupName(Role role, String groupName);

    List<User> findByRole(Role role);

    List<User> findByGroupName(String groupName);

    List<User> findAllByOrderByCreatedAtDesc();
}