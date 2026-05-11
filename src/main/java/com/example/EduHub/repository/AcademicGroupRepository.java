package com.example.EduHub.repository;

import com.example.EduHub.entity.AcademicGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AcademicGroupRepository extends JpaRepository<AcademicGroup, Long> {

    Optional<AcademicGroup> findByName(String name);

    boolean existsByNameIgnoreCase(String name);
}