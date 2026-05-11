package com.example.EduHub.dto;

import com.example.EduHub.entity.ActivityType;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateActivityRequest {
    private Long studentId;
    private String title;
    private ActivityType type;
    private Double points;
    private LocalDate activityDate;
    private String comment;
}