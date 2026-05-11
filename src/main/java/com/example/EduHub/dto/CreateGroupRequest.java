package com.example.EduHub.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreateGroupRequest {

    private String name;
    private String course;
    private List<Long> teacherIds;
}