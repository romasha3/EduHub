package com.example.EduHub.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/teacher")
    public String teacherPage() {
        return "teacher";
    }

    @GetMapping("/student")
    public String redirectStudent() {
        return "redirect:/student-panel";
    }
}