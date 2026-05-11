package com.example.EduHub.dto;

import lombok.Data;

@Data
public class CreateGradeRequest {

    private Long studentId;
    private String subject;
    private String newSubject;

    private Integer firstSemesterGrade;
    private Integer secondSemesterGrade;
    private Integer yearGrade;

    private Double finalScore;
}