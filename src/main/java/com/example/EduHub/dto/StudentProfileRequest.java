package com.example.EduHub.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class StudentProfileRequest {

    private String firstName;
    private String lastName;
    private String middleName;
    private String email;
    private String username;

    private String oldPassword;
    private String newPassword;

    private LocalDate birthDate;
}