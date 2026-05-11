package com.example.EduHub.controller;

import com.example.EduHub.dto.StudentProfileRequest;
import com.example.EduHub.entity.Role;
import com.example.EduHub.entity.StudentActivity;
import com.example.EduHub.entity.StudentGrade;
import com.example.EduHub.entity.User;
import com.example.EduHub.repository.StudentActivityRepository;
import com.example.EduHub.repository.StudentGradeRepository;
import com.example.EduHub.repository.UserRepository;
import com.example.EduHub.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@RequestMapping("/student-panel")
public class StudentController {

    private static final String UPLOAD_DIR = "uploads";

    private final UserRepository userRepository;
    private final StudentGradeRepository studentGradeRepository;
    private final StudentActivityRepository studentActivityRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping
    public String studentPage(
            Authentication authentication,
            Model model,
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String success
    ) {
        User student = getCurrentUser(authentication);

        addStudentDataToModel(model, student);
        addMessageToModel(model, error, success);

        return "student";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @ModelAttribute StudentProfileRequest request,
            Authentication authentication
    ) {
        User student = getCurrentUser(authentication);

        String username = trim(request.getUsername());

        if (username.isBlank()) {
            return "redirect:/student-panel?error=required";
        }

        boolean usernameExists = userRepository.findByUsername(username)
                .filter(existingUser -> !existingUser.getId().equals(student.getId()))
                .isPresent();

        if (usernameExists) {
            return "redirect:/student-panel?error=username";
        }

        if (hasText(request.getOldPassword()) || hasText(request.getNewPassword())) {
            if (!hasText(request.getOldPassword()) || !hasText(request.getNewPassword())) {
                return "redirect:/student-panel?error=password";
            }

            if (!passwordEncoder.matches(request.getOldPassword(), student.getPassword())) {
                return "redirect:/student-panel?error=oldpassword";
            }

            student.setPassword(passwordEncoder.encode(request.getNewPassword().trim()));
        }

        if (request.getFirstName() != null) {
            student.setFirstName(trim(request.getFirstName()));
        }

        if (request.getLastName() != null) {
            student.setLastName(trim(request.getLastName()));
        }

        if (request.getMiddleName() != null) {
            student.setMiddleName(toNull(request.getMiddleName()));
        }

        student.setUsername(username);
        student.setEmail(toNull(request.getEmail()));
        student.setBirthDate(request.getBirthDate());

        userRepository.save(student);

        return "redirect:/student-panel?success=profile";
    }

    @PostMapping("/avatar")
    public String uploadAvatar(
            @RequestParam("avatarFile") MultipartFile avatarFile,
            Authentication authentication
    ) {
        User student = getCurrentUser(authentication);

        try {
            String avatarPath = saveImage(avatarFile, "avatars");
            deleteOldUpload(student.getAvatarPath());

            student.setAvatarPath(avatarPath);
            userRepository.save(student);

            return "redirect:/student-panel?success=avatar";
        } catch (IllegalArgumentException | IOException ex) {
            return "redirect:/student-panel?error=avatar";
        }
    }

    @PostMapping("/avatar/delete")
    public String deleteAvatar(Authentication authentication) {
        User student = getCurrentUser(authentication);

        deleteOldUpload(student.getAvatarPath());
        student.setAvatarPath(null);
        userRepository.save(student);

        return "redirect:/student-panel?success=avatarDeleted";
    }

    @PostMapping("/banner")
    public String uploadBanner(
            @RequestParam("bannerFile") MultipartFile bannerFile,
            Authentication authentication
    ) {
        User student = getCurrentUser(authentication);

        try {
            String bannerPath = saveImage(bannerFile, "banners");
            deleteOldUpload(student.getBannerPath());

            student.setBannerPath(bannerPath);
            userRepository.save(student);

            return "redirect:/student-panel?success=banner";
        } catch (IllegalArgumentException | IOException ex) {
            return "redirect:/student-panel?error=banner";
        }
    }

    @PostMapping("/banner/delete")
    public String deleteBanner(Authentication authentication) {
        User student = getCurrentUser(authentication);

        deleteOldUpload(student.getBannerPath());
        student.setBannerPath(null);
        userRepository.save(student);

        return "redirect:/student-panel?success=bannerDeleted";
    }

    private void addStudentDataToModel(Model model, User student) {
        List<StudentGrade> grades = studentGradeRepository.findByStudent_Id(student.getId());
        List<StudentActivity> activities = studentActivityRepository.findAllByStudent_IdOrderByActivityDateDesc(student.getId());

        double semesterAverage = grades.stream()
                .filter(grade -> grade.getSemesterAverage() != null && grade.getSemesterAverage() > 0)
                .mapToDouble(StudentGrade::getSemesterAverage)
                .average()
                .orElse(0.0);

        double yearAverage = grades.stream()
                .filter(grade -> grade.getYearGrade() != null && grade.getYearGrade() > 0)
                .mapToDouble(grade -> grade.getYearGrade().doubleValue())
                .average()
                .orElse(0.0);

        double bonusPoints = activities.stream()
                .filter(activity -> activity.getPoints() != null)
                .mapToDouble(StudentActivity::getPoints)
                .sum();

        double finalScore = Math.min(5.0, yearAverage + bonusPoints);

        model.addAttribute("student", student);
        model.addAttribute("studentInitials", student.getInitials());
        model.addAttribute("studentFullName", student.getFullName());
        model.addAttribute("studentRole", roleLabel(student.getRole()));

        model.addAttribute("studentGrades", grades);
        model.addAttribute("studentActivities", activities);

        model.addAttribute("statSemAvg", formatStat(semesterAverage));
        model.addAttribute("statYearAvg", formatStat(yearAverage));
        model.addAttribute("statBonusPoints", formatNumber(bonusPoints));
        model.addAttribute("statFinalAvg", finalScore > 0 ? formatNumber(finalScore) : "—");

        model.addAttribute("hasAvatar", hasText(student.getAvatarPath()));
        model.addAttribute("avatarUrl", student.getAvatarPath());
        model.addAttribute("bannerUrl", student.getBannerPath());
    }

    private void addMessageToModel(Model model, String error, String success) {
        if (error != null) {
            model.addAttribute("error", errorMessage(error));
        }

        if (success != null) {
            model.addAttribute("success", successMessage(success));
        }
    }

    private String saveImage(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Файл не вибрано");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Можна завантажувати тільки зображення");
        }

        Path uploadPath = Path.of(System.getProperty("user.dir"), UPLOAD_DIR, folder)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(uploadPath);

        String extension = getExtension(file.getOriginalFilename());
        String fileName = UUID.randomUUID() + extension;

        Path targetPath = uploadPath.resolve(fileName);
        file.transferTo(targetPath.toFile());

        return "/" + UPLOAD_DIR + "/" + folder + "/" + fileName;
    }

    private void deleteOldUpload(String filePath) {
        if (!hasText(filePath) || !filePath.startsWith("/uploads/")) {
            return;
        }

        try {
            Path path = Path.of(System.getProperty("user.dir"), filePath.substring(1))
                    .toAbsolutePath()
                    .normalize();

            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private String getExtension(String fileName) {
        if (!hasText(fileName) || !fileName.contains(".")) {
            return ".jpg";
        }

        String extension = fileName.substring(fileName.lastIndexOf(".")).toLowerCase();

        return switch (extension) {
            case ".jpg", ".jpeg", ".png", ".webp", ".gif" -> extension;
            default -> ".jpg";
        };
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails details)) {
            throw new IllegalStateException("Користувач не авторизований");
        }

        return userRepository.findById(details.getId())
                .orElseThrow(() -> new IllegalStateException("Користувача не знайдено"));
    }

    private String roleLabel(Role role) {
        if (role == null) {
            return "Студент";
        }

        return switch (role) {
            case STUDENT -> "Студент";
            case TEACHER -> "Вчитель";
            case ADMIN -> "Адміністратор";
        };
    }

    private String formatStat(double value) {
        if (value == 0) {
            return "—";
        }

        return formatNumber(value);
    }

    private String formatNumber(double value) {
        double rounded = Math.round(value * 10.0) / 10.0;

        if (rounded == Math.floor(rounded)) {
            return String.valueOf((int) rounded);
        }

        return String.valueOf(rounded);
    }

    private String errorMessage(String error) {
        return switch (error) {
            case "required" -> "Заповни обов'язкові поля";
            case "username" -> "Користувач з таким логіном вже існує";
            case "password" -> "Для зміни пароля потрібно ввести старий і новий пароль";
            case "oldpassword" -> "Старий пароль введено неправильно";
            case "avatar" -> "Не вдалося завантажити аватар";
            case "banner" -> "Не вдалося завантажити шапку профілю";
            default -> "Сталася помилка";
        };
    }

    private String successMessage(String success) {
        return switch (success) {
            case "profile" -> "Профіль успішно оновлено";
            case "avatar" -> "Аватар успішно оновлено";
            case "avatarDeleted" -> "Аватар видалено";
            case "banner" -> "Шапку профілю успішно оновлено";
            case "bannerDeleted" -> "Шапку профілю видалено";
            default -> "Зміни збережено";
        };
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String toNull(String value) {
        String trimmed = trim(value);
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}