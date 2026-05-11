package com.example.EduHub.controller;

import com.example.EduHub.entity.User;
import com.example.EduHub.repository.UserRepository;
import org.springframework.security.core.Authentication;
import com.example.EduHub.dto.CreateActivityRequest;
import com.example.EduHub.dto.CreateGradeRequest;
import com.example.EduHub.dto.CreateGroupRequest;
import com.example.EduHub.dto.CreateUserRequest;
import com.example.EduHub.entity.AcademicGroup;
import com.example.EduHub.service.AdminPanelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final AdminPanelService adminPanelService;

    @GetMapping
    public String adminPage(Authentication authentication, Model model) {
        addCurrentAdminToModel(authentication, model);

        model.addAttribute("stats", adminPanelService.dashboardStats());

        List<Map<String, Object>> dashboardEvents = adminPanelService.getRecentEvents(6);
        model.addAttribute("dashboardEvents", dashboardEvents);
        model.addAttribute("recentEvents", dashboardEvents);

        model.addAttribute("users", adminPanelService.getAllUsers());
        model.addAttribute("students", adminPanelService.getStudents());
        model.addAttribute("teachers", adminPanelService.getTeachers());
        model.addAttribute("groups", adminPanelService.getGroups());
        model.addAttribute("grades", adminPanelService.getGrades());
        model.addAttribute("activities", adminPanelService.getAllActivities());
        model.addAttribute("activityTypes", adminPanelService.getActivityTypes());
        model.addAttribute("subjects", adminPanelService.getSubjects());

        if (!model.containsAttribute("userForm")) {
            model.addAttribute("userForm", new CreateUserRequest());
        }

        if (!model.containsAttribute("groupForm")) {
            model.addAttribute("groupForm", new CreateGroupRequest());
        }

        if (!model.containsAttribute("gradeForm")) {
            model.addAttribute("gradeForm", new CreateGradeRequest());
        }

        if (!model.containsAttribute("activityForm")) {
            model.addAttribute("activityForm", new CreateActivityRequest());
        }

        return "admin";
    }

    @PostMapping({"/dashboard/dismiss", "/dashboard-events/dismiss"})
    @ResponseBody
    public void dismissDashboardEvent(
            @RequestParam(required = false) String key,
            @RequestBody(required = false) Map<String, String> body
    ) {
        String eventKey = key;

        if ((eventKey == null || eventKey.isBlank()) && body != null) {
            eventKey = body.get("key");
        }

        if (eventKey != null && !eventKey.isBlank()) {
            adminPanelService.dismissDashboardEvent(eventKey);
        }
    }

    @PostMapping("/users")
    public String createUser(
            @ModelAttribute("userForm") CreateUserRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.createUser(request);
            redirectAttributes.addFlashAttribute("userSuccess", "Користувача успішно створено");
            redirectAttributes.addFlashAttribute("activePage", "users");
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("userError", ex.getMessage());
            redirectAttributes.addFlashAttribute("userForm", request);
            redirectAttributes.addFlashAttribute("activePage", "users");
            redirectAttributes.addFlashAttribute("openModal", "add-user");
            return "redirect:/admin";
        }
    }

    @PostMapping("/users/{id}/toggle-enabled")
    public String toggleUserEnabled(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.toggleUserEnabled(id);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("userError", ex.getMessage());
        }

        redirectAttributes.addAttribute("activePage", "users");
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}")
    public String updateUser(
            @PathVariable Long id,
            @ModelAttribute("userForm") CreateUserRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.updateUser(id, request);
            redirectAttributes.addFlashAttribute("userSuccess", "Користувача успішно оновлено");
            redirectAttributes.addFlashAttribute("activePage", "users");
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("userError", ex.getMessage());
            redirectAttributes.addFlashAttribute("userForm", request);
            redirectAttributes.addFlashAttribute("activePage", "users");
            redirectAttributes.addFlashAttribute("openModal", "add-user");
            return "redirect:/admin";
        }
    }

    @PostMapping("/users/{id}/disable")
    public String disableUser(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes
    ) {
        adminPanelService.disableUser(id);
        redirectAttributes.addFlashAttribute("activePage", "users");
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes
    ) {
        adminPanelService.deleteUser(id);
        redirectAttributes.addFlashAttribute("activePage", "users");
        return "redirect:/admin";
    }

    @PostMapping("/groups")
    public String createGroup(
            @ModelAttribute("groupForm") CreateGroupRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            AcademicGroup group = adminPanelService.createGroup(request);
            redirectAttributes.addFlashAttribute("groupSuccess", "Групу успішно створено");
            redirectAttributes.addFlashAttribute("activePage", "groups");
            redirectAttributes.addAttribute("newGroupId", group.getId());
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("groupError", ex.getMessage());
            redirectAttributes.addFlashAttribute("groupForm", request);
            redirectAttributes.addFlashAttribute("activePage", "groups");
            redirectAttributes.addFlashAttribute("openModal", "add-group");
            return "redirect:/admin";
        }
    }

    @PostMapping("/groups/{id}")
    public String updateGroup(
            @PathVariable Long id,
            @ModelAttribute("groupForm") CreateGroupRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.updateGroup(id, request);
            redirectAttributes.addFlashAttribute("groupSuccess", "Групу успішно оновлено");
            redirectAttributes.addFlashAttribute("activePage", "groups");
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("groupError", ex.getMessage());
            redirectAttributes.addFlashAttribute("groupForm", request);
            redirectAttributes.addFlashAttribute("activePage", "groups");
            redirectAttributes.addFlashAttribute("openModal", "add-group");
            return "redirect:/admin";
        }
    }

    @PostMapping("/groups/{id}/delete")
    public String deleteGroup(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes
    ) {
        adminPanelService.deleteGroup(id);
        redirectAttributes.addFlashAttribute("activePage", "groups");
        return "redirect:/admin";
    }

    @GetMapping("/groups/{groupId}/students")
    @ResponseBody
    public List<Map<String, Object>> getGroupStudents(@PathVariable Long groupId) {
        return adminPanelService.getGroupStudents(groupId);
    }

    @PostMapping("/groups/{groupId}/students")
    @ResponseBody
    public void updateGroupStudents(
            @PathVariable Long groupId,
            @RequestBody(required = false) List<Long> studentIds
    ) {
        adminPanelService.updateGroupStudents(groupId, studentIds);
    }

    @GetMapping({"/students/{studentId}/group", "/students/{studentId}/current-group"})
    @ResponseBody
    public Map<String, Object> getStudentCurrentGroup(@PathVariable Long studentId) {
        return adminPanelService.getStudentCurrentGroup(studentId);
    }

    @GetMapping({"/students/{studentId}/grades", "/students/{studentId}/data"})
    @ResponseBody
    public Map<String, Object> getStudentData(@PathVariable Long studentId) {
        return adminPanelService.getStudentData(studentId);
    }

    @PostMapping("/grades")
    public String createGrade(
            @ModelAttribute("gradeForm") CreateGradeRequest request,
            @RequestParam(required = false) Long currentStudentId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.createGrade(request);
            redirectAttributes.addFlashAttribute("gradeSuccess", "Оцінку успішно додано");
            redirectAttributes.addFlashAttribute("activePage", "grades");
            addSelectedStudent(redirectAttributes, currentStudentId);
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("gradeError", ex.getMessage());
            redirectAttributes.addFlashAttribute("gradeForm", request);
            redirectAttributes.addFlashAttribute("activePage", "grades");
            redirectAttributes.addFlashAttribute("openModal", "add-grade");
            addSelectedStudent(redirectAttributes, currentStudentId);
            return "redirect:/admin";
        }
    }

    @PostMapping("/grades/{id}")
    public String updateGrade(
            @PathVariable Long id,
            @ModelAttribute("gradeForm") CreateGradeRequest request,
            @RequestParam(required = false) Long currentStudentId,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.updateGrade(id, request);
            redirectAttributes.addFlashAttribute("gradeSuccess", "Оцінку успішно оновлено");
            redirectAttributes.addFlashAttribute("activePage", "grades");
            addSelectedStudent(redirectAttributes, currentStudentId);
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("gradeError", ex.getMessage());
            redirectAttributes.addFlashAttribute("gradeForm", request);
            redirectAttributes.addFlashAttribute("activePage", "grades");
            redirectAttributes.addFlashAttribute("openModal", "add-grade");
            addSelectedStudent(redirectAttributes, currentStudentId);
            return "redirect:/admin";
        }
    }

    @PostMapping("/grades/{id}/delete")
    public String deleteGrade(
            @PathVariable Long id,
            @RequestParam(required = false) Long studentId,
            RedirectAttributes redirectAttributes
    ) {
        adminPanelService.deleteGrade(id);
        redirectAttributes.addFlashAttribute("activePage", "grades");
        addSelectedStudent(redirectAttributes, studentId);
        return "redirect:/admin";
    }

    @PostMapping("/activities")
    public String createActivity(
            @ModelAttribute("activityForm") CreateActivityRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.createActivity(request);
            redirectAttributes.addFlashAttribute("activitySuccess", "Активність успішно додано");
            redirectAttributes.addFlashAttribute("activePage", "grades");
            addSelectedStudent(redirectAttributes, request.getStudentId());
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("activityError", ex.getMessage());
            redirectAttributes.addFlashAttribute("activityForm", request);
            redirectAttributes.addFlashAttribute("activePage", "grades");
            redirectAttributes.addFlashAttribute("openModal", "add-activity");
            addSelectedStudent(redirectAttributes, request.getStudentId());
            return "redirect:/admin";
        }
    }

    @PostMapping("/activities/{id}")
    public String updateActivity(
            @PathVariable Long id,
            @ModelAttribute("activityForm") CreateActivityRequest request,
            RedirectAttributes redirectAttributes
    ) {
        try {
            adminPanelService.updateActivity(id, request);
            redirectAttributes.addFlashAttribute("activitySuccess", "Активність успішно оновлено");
            redirectAttributes.addFlashAttribute("activePage", "grades");
            addSelectedStudent(redirectAttributes, request.getStudentId());
            return "redirect:/admin";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("activityError", ex.getMessage());
            redirectAttributes.addFlashAttribute("activityForm", request);
            redirectAttributes.addFlashAttribute("activePage", "grades");
            redirectAttributes.addFlashAttribute("openModal", "add-activity");
            addSelectedStudent(redirectAttributes, request.getStudentId());
            return "redirect:/admin";
        }
    }

    @PostMapping("/activities/{id}/delete")
    public String deleteActivity(
            @PathVariable Long id,
            @RequestParam(required = false) Long studentId,
            RedirectAttributes redirectAttributes
    ) {
        adminPanelService.deleteActivity(id);
        redirectAttributes.addFlashAttribute("activePage", "grades");
        addSelectedStudent(redirectAttributes, studentId);
        return "redirect:/admin";
    }

    private void addSelectedStudent(RedirectAttributes redirectAttributes, Long studentId) {
        if (studentId != null) {
            redirectAttributes.addFlashAttribute("selectedStudentId", studentId);
            redirectAttributes.addAttribute("studentId", studentId);
        }
    }

    private void addCurrentAdminToModel(Authentication authentication, Model model) {
        if (authentication == null || authentication.getName() == null) {
            model.addAttribute("adminInitials", "АД");
            model.addAttribute("adminFullName", "Адміністратор");
            model.addAttribute("currentAdminId", null);
            return;
        }

        User admin = userRepository.findByUsername(authentication.getName()).orElse(null);

        if (admin == null) {
            model.addAttribute("adminInitials", "АД");
            model.addAttribute("adminFullName", "Адміністратор");
            model.addAttribute("currentAdminId", null);
            return;
        }

        model.addAttribute("adminInitials", admin.getInitials());
        model.addAttribute("adminFullName", admin.getFullName());
        model.addAttribute("currentAdminId", admin.getId());
    }
}