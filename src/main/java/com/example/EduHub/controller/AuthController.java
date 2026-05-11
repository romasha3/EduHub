package com.example.EduHub.controller;

import com.example.EduHub.entity.Role;
import com.example.EduHub.entity.User;
import com.example.EduHub.repository.UserRepository;
import com.example.EduHub.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        User user = getCurrentUser(authentication);

        if (user.getRole() == Role.ADMIN) {
            return "redirect:/admin";
        }

        if (user.getRole() == Role.STUDENT) {
            return "redirect:/student-panel";
        }

        if (user.getRole() == Role.TEACHER) {
            return "redirect:/teacher";
        }

        return "redirect:/login";
    }

    private User getCurrentUser(Authentication authentication) {
        Object principal = authentication.getPrincipal();

        if (principal instanceof CustomUserDetails details) {
            return userRepository.findById(details.getId())
                    .orElseThrow(() -> new IllegalStateException("Користувача не знайдено"));
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Користувача не знайдено"));
    }
}