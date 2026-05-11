package com.example.EduHub.service;

import com.example.EduHub.dto.CreateActivityRequest;
import com.example.EduHub.dto.CreateGradeRequest;
import com.example.EduHub.dto.CreateGroupRequest;
import com.example.EduHub.dto.CreateUserRequest;
import com.example.EduHub.entity.AcademicGroup;
import com.example.EduHub.entity.ActivityType;
import com.example.EduHub.entity.Role;
import com.example.EduHub.entity.StudentActivity;
import com.example.EduHub.entity.StudentGrade;
import com.example.EduHub.entity.User;
import com.example.EduHub.repository.AcademicGroupRepository;
import com.example.EduHub.repository.StudentActivityRepository;
import com.example.EduHub.repository.StudentGradeRepository;
import com.example.EduHub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminPanelService {

    private final UserRepository userRepository;
    private final AcademicGroupRepository academicGroupRepository;
    private final StudentGradeRepository studentGradeRepository;
    private final StudentActivityRepository studentActivityRepository;

    private final Set<String> dismissedDashboardKeys =
            Collections.synchronizedSet(new HashSet<>());

    public Map<String, Object> dashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        double bonusPoints = studentActivityRepository.findAll().stream()
                .filter(activity -> activity.getPoints() != null)
                .mapToDouble(StudentActivity::getPoints)
                .sum();

        stats.put("students", userRepository.countByRole(Role.STUDENT));
        stats.put("teachers", userRepository.countByRole(Role.TEACHER));
        stats.put("groups", academicGroupRepository.count());
        stats.put("activitiesCount", studentActivityRepository.count());
        stats.put("bonusPoints", bonusPoints);

        return stats;
    }

    public List<User> getStudents() {
        return userRepository.findByRole(Role.STUDENT);
    }

    public List<User> getTeachers() {
        return userRepository.findByRole(Role.TEACHER);
    }

    public List<User> getAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<AcademicGroup> getGroups() {
        List<AcademicGroup> groups = academicGroupRepository.findAll();

        for (AcademicGroup group : groups) {
            long studentCount = userRepository.countByRoleAndGroupName(Role.STUDENT, group.getName());
            group.setStudentCount(studentCount);
        }

        return groups;
    }

    public List<StudentGrade> getGrades() {
        return studentGradeRepository.findAll();
    }

    public List<StudentActivity> getAllActivities() {
        return studentActivityRepository.findAllByOrderByActivityDateDesc();
    }

    public List<ActivityType> getActivityTypes() {
        return Arrays.asList(ActivityType.values());
    }

    public List<String> getSubjects() {
        return studentGradeRepository.findAll().stream()
                .map(StudentGrade::getSubject)
                .filter(subject -> subject != null && !subject.isBlank())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    public void dismissDashboardEvent(String key) {
        dismissedDashboardKeys.add(key);
    }

    public List<Map<String, Object>> getRecentEvents(int limit) {
        List<Map<String, Object>> events = new ArrayList<>();

        userRepository.findAllByOrderByCreatedAtDesc().stream()
                .limit(limit)
                .forEach(user -> events.add(buildUserEvent(user)));

        academicGroupRepository.findAll()
                .forEach(group -> events.add(buildGroupEvent(group)));

        studentGradeRepository.findAll()
                .forEach(grade -> events.add(buildGradeEvent(grade)));

        studentActivityRepository.findAllByOrderByCreatedAtDesc()
                .forEach(activity -> events.add(buildActivityEvent(activity)));

        events.sort((first, second) -> compareCreatedAt(first.get("createdAt"), second.get("createdAt")));

        return events.stream()
                .filter(event -> !dismissedDashboardKeys.contains((String) event.get("key")))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public void updateGroupStudents(Long groupId, List<Long> studentIds) {
        AcademicGroup group = academicGroupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Групу не знайдено"));

        userRepository.findByGroupName(group.getName()).forEach(user -> {
            if (user.getRole() == Role.STUDENT) {
                user.setGroupName(null);
                userRepository.save(user);
            }
        });

        if (studentIds == null) {
            return;
        }

        studentIds.forEach(studentId -> userRepository.findById(studentId).ifPresent(user -> {
            if (user.getRole() == Role.STUDENT) {
                user.setGroupName(group.getName());
                userRepository.save(user);
            }
        }));
    }

    public List<Map<String, Object>> getGroupStudents(Long groupId) {
        AcademicGroup group = academicGroupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Групу не знайдено"));

        return userRepository.findByGroupName(group.getName()).stream()
                .filter(user -> user.getRole() == Role.STUDENT)
                .map(user -> {
                    Map<String, Object> student = new LinkedHashMap<>();
                    student.put("id", user.getId());
                    student.put("fullName", user.getFullName());
                    return student;
                })
                .collect(Collectors.toList());
    }

    public Map<String, Object> getStudentCurrentGroup(Long studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Студента не знайдено"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groupName", student.getGroupName());

        return result;
    }

    public Map<String, Object> getStudentData(Long studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Студента не знайдено"));

        List<StudentGrade> grades = studentGradeRepository.findByStudent_Id(studentId);
        List<StudentActivity> activities = studentActivityRepository.findAllByStudent_IdOrderByActivityDateDesc(studentId);

        double semAvg = grades.stream()
                .filter(grade -> grade.getSemesterAverage() != null && grade.getSemesterAverage() > 0)
                .mapToDouble(StudentGrade::getSemesterAverage)
                .average()
                .orElse(0.0);

        double yearAvg = grades.stream()
                .filter(grade -> grade.getYearGrade() != null && grade.getYearGrade() > 0)
                .mapToDouble(grade -> grade.getYearGrade().doubleValue())
                .average()
                .orElse(0.0);

        double bonusPoints = activities.stream()
                .filter(activity -> activity.getPoints() != null)
                .mapToDouble(StudentActivity::getPoints)
                .sum();

        double totalScore = roundOneDecimal(yearAvg + bonusPoints);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", student.getId());
        result.put("fullName", student.getFullName());
        result.put("initials", student.getInitials());
        result.put("username", student.getUsername());
        result.put("groupName", student.getGroupName() != null ? student.getGroupName() : "Без групи");
        result.put("semAvg", roundOneDecimal(semAvg));
        result.put("yearAvg", roundOneDecimal(yearAvg));
        result.put("bonusPoints", bonusPoints);
        result.put("totalScore", totalScore);
        result.put("grades", grades);
        result.put("activities", activities);

        return result;
    }

    public User createUser(CreateUserRequest request) {
        String username = normalize(request.getUsername());
        String password = normalize(request.getPassword());

        validateUserCredentials(username, password);

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Користувач з таким логіном вже існує");
        }

        try {
            User user = User.builder()
                    .firstName(normalize(request.getFirstName()))
                    .middleName(normalize(request.getMiddleName()))
                    .lastName(normalize(request.getLastName()))
                    .username(username)
                    .password(password)
                    .email(normalize(request.getEmail()))
                    .role(request.getRole())
                    .groupName(normalize(request.getGroupName()))
                    .enabled(true)
                    .build();

            return userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("Користувач з таким логіном вже існує");
        }
    }

    public User toggleUserEnabled(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Користувача не знайдено"));

        user.setEnabled(!user.isEnabled());

        return userRepository.save(user);
    }

    public User updateUser(Long id, CreateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Користувача не знайдено"));

        String username = normalize(request.getUsername());
        String password = normalize(request.getPassword());

        validateUserCredentials(username, password);

        boolean duplicate = userRepository.findByUsername(username)
                .filter(existing -> !existing.getId().equals(id))
                .isPresent();

        if (duplicate) {
            throw new IllegalArgumentException("Користувач з таким логіном вже існує");
        }

        user.setFirstName(normalize(request.getFirstName()));
        user.setMiddleName(normalize(request.getMiddleName()));
        user.setLastName(normalize(request.getLastName()));
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(normalize(request.getEmail()));
        user.setRole(request.getRole());
        user.setGroupName(normalize(request.getGroupName()));
        user.setEnabled(true);

        return userRepository.save(user);
    }

    public void disableUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Користувача не знайдено"));

        user.setEnabled(false);
        userRepository.save(user);
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    public AcademicGroup createGroup(CreateGroupRequest request) {
        String name = normalize(request.getName());
        String course = normalize(request.getCourse());

        validateGroupFields(name, course);

        if (academicGroupRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Група з такою назвою вже існує");
        }

        try {
            AcademicGroup group = AcademicGroup.builder()
                    .name(name)
                    .course(course)
                    .teacherNames(buildTeacherNames(request.getTeacherIds()))
                    .build();

            AcademicGroup saved = academicGroupRepository.save(group);
            syncTeacherGroups(request.getTeacherIds(), saved.getName());

            return saved;
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("Група з такою назвою вже існує");
        }
    }

    public AcademicGroup updateGroup(Long id, CreateGroupRequest request) {
        AcademicGroup group = academicGroupRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Групу не знайдено"));

        String name = normalize(request.getName());
        String course = normalize(request.getCourse());

        validateGroupFields(name, course);

        boolean duplicate = academicGroupRepository.findByName(name)
                .filter(existing -> !existing.getId().equals(id))
                .isPresent();

        if (duplicate) {
            throw new IllegalArgumentException("Група з такою назвою вже існує");
        }

        String oldName = group.getName();

        group.setName(name);
        group.setCourse(course);
        group.setTeacherNames(buildTeacherNames(request.getTeacherIds()));

        AcademicGroup saved = academicGroupRepository.save(group);

        if (!name.equals(oldName)) {
            userRepository.findByGroupName(oldName).forEach(user -> {
                user.setGroupName(name);
                userRepository.save(user);
            });
        }

        syncTeacherGroups(request.getTeacherIds(), name);

        return saved;
    }

    public void deleteGroup(Long id) {
        AcademicGroup group = academicGroupRepository.findById(id).orElse(null);

        if (group != null) {
            userRepository.findByGroupName(group.getName()).forEach(user -> {
                user.setGroupName(null);
                userRepository.save(user);
            });
        }

        academicGroupRepository.deleteById(id);
    }

    public StudentGrade createGrade(CreateGradeRequest request) {
        User student = userRepository.findById(request.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("Студента не знайдено"));

        String subject = resolveSubject(request);
        validateGradeRequest(request);

        double semesterAverage = calculateAverage(
                request.getFirstSemesterGrade(),
                request.getSecondSemesterGrade()
        );

        int yearGrade = (int) Math.round(semesterAverage);
        double finalScore = semesterAverage;

        StudentGrade grade = StudentGrade.builder()
                .student(student)
                .studentName(student.getFullName())
                .groupName(student.getGroupName())
                .subject(subject)
                .firstSemesterGrade(request.getFirstSemesterGrade())
                .secondSemesterGrade(request.getSecondSemesterGrade())
                .semesterAverage(semesterAverage)
                .yearGrade(yearGrade)
                .finalScore(finalScore)
                .build();

        return studentGradeRepository.save(grade);
    }

    public StudentGrade updateGrade(Long id, CreateGradeRequest request) {
        StudentGrade grade = studentGradeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Оцінку не знайдено"));

        User student = userRepository.findById(request.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("Студента не знайдено"));

        String subject = resolveSubject(request);
        validateGradeRequest(request);

        double semesterAverage = calculateAverage(
                request.getFirstSemesterGrade(),
                request.getSecondSemesterGrade()
        );

        int yearGrade = (int) Math.round(semesterAverage);
        double finalScore = semesterAverage;

        grade.setStudent(student);
        grade.setStudentName(student.getFullName());
        grade.setGroupName(student.getGroupName());
        grade.setSubject(subject);
        grade.setFirstSemesterGrade(request.getFirstSemesterGrade());
        grade.setSecondSemesterGrade(request.getSecondSemesterGrade());
        grade.setSemesterAverage(semesterAverage);
        grade.setYearGrade(yearGrade);
        grade.setFinalScore(finalScore);

        return studentGradeRepository.save(grade);
    }

    public void deleteGrade(Long id) {
        studentGradeRepository.deleteById(id);
    }

    public StudentActivity createActivity(CreateActivityRequest request) {
        validateActivityRequest(request);

        User student = userRepository.findById(request.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("Студента не знайдено"));

        StudentActivity activity = StudentActivity.builder()
                .student(student)
                .studentName(student.getFullName())
                .groupName(student.getGroupName())
                .title(normalize(request.getTitle()))
                .type(request.getType())
                .points(request.getPoints())
                .comment(normalize(request.getComment()))
                .activityDate(request.getActivityDate() != null ? request.getActivityDate() : LocalDate.now())
                .build();

        return studentActivityRepository.save(activity);
    }

    public StudentActivity updateActivity(Long id, CreateActivityRequest request) {
        validateActivityRequest(request);

        StudentActivity activity = studentActivityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Активність не знайдено"));

        User student = userRepository.findById(request.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("Студента не знайдено"));

        activity.setStudent(student);
        activity.setStudentName(student.getFullName());
        activity.setGroupName(student.getGroupName());
        activity.setTitle(normalize(request.getTitle()));
        activity.setType(request.getType());
        activity.setPoints(request.getPoints());
        activity.setComment(normalize(request.getComment()));
        activity.setActivityDate(request.getActivityDate() != null ? request.getActivityDate() : LocalDate.now());

        return studentActivityRepository.save(activity);
    }



    public void deleteActivity(Long id) {
        studentActivityRepository.deleteById(id);
    }

    private Map<String, Object> buildUserEvent(User user) {
        Map<String, Object> event = new LinkedHashMap<>();

        event.put("key", "user-" + user.getId());
        event.put("type", "user");
        event.put("icon", "👤");
        event.put("text", "Додано користувача: " + user.getFullName());
        event.put("meta", "");
        event.put("date", user.getCreatedAt() != null ? user.getCreatedAt().toLocalDate().toString() : "");
        event.put("createdAt", user.getCreatedAt());

        return event;
    }

    private Map<String, Object> buildGroupEvent(AcademicGroup group) {
        Map<String, Object> event = new LinkedHashMap<>();

        event.put("key", "group-" + group.getId());
        event.put("type", "group");
        event.put("icon", "👥");
        event.put("text", "Додано групу: " + group.getName());
        event.put("meta", group.getCourse());
        event.put("date", group.getCreatedAt() != null ? group.getCreatedAt().toLocalDate().toString() : "");
        event.put("createdAt", group.getCreatedAt());

        return event;
    }

    private Map<String, Object> buildGradeEvent(StudentGrade grade) {
        Map<String, Object> event = new LinkedHashMap<>();

        event.put("key", "grade-" + grade.getId());
        event.put("type", "grade");
        event.put("icon", "📝");
        event.put("text", "Оцінка з " + grade.getSubject() + " для " + grade.getStudentName());
        event.put("meta", "Підсумок: " + grade.getFinalScore());
        event.put("date", grade.getCreatedAt() != null ? grade.getCreatedAt().toLocalDate().toString() : "");
        event.put("createdAt", grade.getCreatedAt());

        return event;
    }

    private Map<String, Object> buildActivityEvent(StudentActivity activity) {
        Map<String, Object> event = new LinkedHashMap<>();

        event.put("key", "activity-" + activity.getId());
        event.put("type", "activity");
        event.put("icon", "⭐");
        event.put("text", activity.getTitle() + " — " + activity.getStudentName());
        event.put("meta", activity.getTypeLabel());
        event.put("date", activity.getActivityDate() != null ? activity.getActivityDate().toString() : "");
        event.put("createdAt", activity.getCreatedAt());

        return event;
    }

    private int compareCreatedAt(Object first, Object second) {
        LocalDateTime firstDate = (LocalDateTime) first;
        LocalDateTime secondDate = (LocalDateTime) second;

        if (firstDate == null && secondDate == null) {
            return 0;
        }
        if (firstDate == null) {
            return 1;
        }
        if (secondDate == null) {
            return -1;
        }

        return secondDate.compareTo(firstDate);
    }

    private void validateUserCredentials(String username, String password) {
        if (username.isBlank()) {
            throw new IllegalArgumentException("Логін обов'язковий");
        }
        if (password.isBlank()) {
            throw new IllegalArgumentException("Пароль обов'язковий");
        }
    }

    private void validateGroupFields(String name, String course) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("Назва групи обов'язкова");
        }
        if (course.isBlank()) {
            throw new IllegalArgumentException("Курс обов'язковий");
        }
    }

    private String buildTeacherNames(List<Long> teacherIds) {
        if (teacherIds == null || teacherIds.isEmpty()) {
            return null;
        }

        return teacherIds.stream()
                .map(id -> userRepository.findById(id).map(User::getFullName).orElse(null))
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(", "));
    }

    private void syncTeacherGroups(List<Long> teacherIds, String groupName) {
        List<Long> selectedTeacherIds = teacherIds == null ? List.of() : teacherIds;

        userRepository.findByGroupName(groupName).stream()
                .filter(user -> user.getRole() == Role.TEACHER)
                .filter(user -> !selectedTeacherIds.contains(user.getId()))
                .forEach(user -> {
                    user.setGroupName(null);
                    userRepository.save(user);
                });

        selectedTeacherIds.forEach(teacherId -> userRepository.findById(teacherId).ifPresent(user -> {
            if (user.getRole() == Role.TEACHER) {
                user.setGroupName(groupName);
                userRepository.save(user);
            }
        }));
    }

    private String resolveSubject(CreateGradeRequest request) {
        String subject = normalize(request.getSubject());
        String newSubject = normalize(request.getNewSubject());

        if (!newSubject.isBlank()) {
            subject = newSubject;
        }

        if (subject.isBlank()) {
            throw new IllegalArgumentException("Предмет обов'язковий");
        }

        return subject;
    }

    private void validateGradeRequest(CreateGradeRequest request) {
        validateGrade(request.getFirstSemesterGrade(), "І семестр");
        validateGrade(request.getSecondSemesterGrade(), "ІІ семестр");

        if (request.getYearGrade() != null) {
            validateGrade(request.getYearGrade(), "Річна");
        }
    }

    private void validateGrade(Integer value, String fieldName) {
        if (value == null) {
            return;
        }

        if (value < 1 || value > 5) {
            throw new IllegalArgumentException(fieldName + ": оцінка має бути від 1 до 5");
        }
    }

    private double calculateAverage(Integer first, Integer second) {
        int firstValue = first == null ? 0 : first;
        int secondValue = second == null ? 0 : second;

        if (firstValue == 0 && secondValue == 0) {
            return 0.0;
        }

        return roundOneDecimal((firstValue + secondValue) / 2.0);
    }

    private void validateActivityRequest(CreateActivityRequest request) {
        if (request.getStudentId() == null) {
            throw new IllegalArgumentException("Студент обов'язковий");
        }

        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Назва активності обов'язкова");
        }

        if (request.getType() == null) {
            throw new IllegalArgumentException("Тип активності обов'язковий");
        }

        if (request.getPoints() == null) {
            throw new IllegalArgumentException("Бали обов'язкові");
        }
    }

    private double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}