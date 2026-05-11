package com.example.EduHub.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_grades")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentGrade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "student_name")
    private String studentName;

    @Column(name = "group_name")
    private String groupName;

    @Column(nullable = false)
    private String subject;

    @Column(name = "first_semester_grade")
    private Integer firstSemesterGrade;

    @Column(name = "second_semester_grade")
    private Integer secondSemesterGrade;

    @Column(name = "semester_average")
    private Double semesterAverage;

    @Column(name = "year_grade")
    private Integer yearGrade;

    @Column(name = "final_score")
    private Double finalScore;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getStudentId() {
        return student != null ? student.getId() : null;
    }
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}