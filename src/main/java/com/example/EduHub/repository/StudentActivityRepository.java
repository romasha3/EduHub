package com.example.EduHub.repository;

import com.example.EduHub.entity.StudentActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentActivityRepository extends JpaRepository<StudentActivity, Long> {

    List<StudentActivity> findAllByOrderByActivityDateDesc();

    List<StudentActivity> findAllByOrderByCreatedAtDesc();

    List<StudentActivity> findAllByStudent_IdOrderByActivityDateDesc(Long studentId);
}