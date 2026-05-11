package com.example.EduHub.repository;

import com.example.EduHub.entity.StudentGrade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentGradeRepository extends JpaRepository<StudentGrade, Long> {

    List<StudentGrade> findByStudent_Id(Long studentId);
}