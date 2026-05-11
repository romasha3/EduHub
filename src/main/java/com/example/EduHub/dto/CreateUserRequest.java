package com.example.EduHub.dto;

import com.example.EduHub.entity.Role;
import lombok.Data;

@Data
public class CreateUserRequest {

    private String firstName;
    private String lastName;
    private String middleName;
    private String username;
    private String password;
    private String email;
    private Role role;
    private String groupName;
    private Boolean enabled;
}