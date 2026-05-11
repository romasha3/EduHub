package com.example.EduHub.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;
    private String middleName;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    private String email;
    private String groupName;
    private LocalDate birthDate;

    private String avatarPath;
    private String bannerPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Builder.Default
    @Column(nullable = false)
    private boolean enabled = true;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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

    public String getFullName() {
        String fullName = joinParts(lastName, firstName, middleName);
        return fullName.isBlank() ? username : fullName;
    }

    public String getInitials() {
        String first = firstLetter(firstName);
        String last = firstLetter(lastName);
        String initials = first + last;
        return initials.isBlank() ? "КР" : initials;
    }

    private String joinParts(String... parts) {
        StringBuilder result = new StringBuilder();

        for (String part : parts) {
            if (part != null && !part.trim().isBlank()) {
                if (!result.isEmpty()) {
                    result.append(" ");
                }
                result.append(part.trim());
            }
        }

        return result.toString();
    }

    private String firstLetter(String value) {
        if (value == null || value.trim().isBlank()) {
            return "";
        }

        return value.trim().substring(0, 1).toUpperCase();
    }
}