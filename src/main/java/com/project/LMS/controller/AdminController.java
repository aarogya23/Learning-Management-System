package com.project.LMS.controller;

import com.project.LMS.dto.CreateUserRequest;
import com.project.LMS.model.Course;
import com.project.LMS.model.Degree;
import com.project.LMS.model.Role;
import com.project.LMS.model.User;
import com.project.LMS.services.AuthService;
import com.project.LMS.services.LmsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin-only endpoints for managing users, degrees, subjects/courses, and teacher assignments.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AuthService authService;

    @Autowired
    private LmsService lmsService;

    @PostMapping("/teachers")
    public ResponseEntity<?> createTeacher(@RequestBody CreateUserRequest request) {
        try {
            return ResponseEntity.ok(createUserWithDetails(request, Role.TEACHER));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/students")
    public ResponseEntity<?> createStudent(@RequestBody CreateUserRequest request) {
        try {
            return ResponseEntity.ok(createUserWithDetails(request, Role.STUDENT));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody CreateUserRequest request) {
        try {
            Role targetRole = request.getRole() != null ? request.getRole() : Role.STUDENT;
            return ResponseEntity.ok(createUserWithDetails(request, targetRole));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private Map<String, Object> createUserWithDetails(CreateUserRequest request, Role targetRole) {
        List<Long> subjectIds = request.resolveSubjectIds();
        if (subjectIds != null && !subjectIds.isEmpty() && targetRole != Role.TEACHER) {
            throw new IllegalArgumentException("Subjects can only be assigned when creating a TEACHER");
        }
        if ((request.getDegreeId() != null || request.getAcademicYear() != null || request.getCurrentTerm() != null)
                && targetRole != Role.STUDENT) {
            throw new IllegalArgumentException("Degree, year, and semester/trimester can only be set for a STUDENT");
        }

        User user = new User();
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        user.setRole(targetRole);

        User created = authService.createCredential(user, targetRole);
        if (targetRole == Role.STUDENT && (request.getDegreeId() != null
                || request.getAcademicYear() != null
                || request.getCurrentTerm() != null)) {
            created = lmsService.updateStudentAcademicProgress(
                    created.getId(),
                    request.getDegreeId(),
                    request.getAcademicYear(),
                    request.getCurrentTerm()
            );
        }

        List<Course> assignedSubjects = (subjectIds != null && !subjectIds.isEmpty())
                ? lmsService.assignTeacherToCourses(created.getId(), subjectIds)
                : List.of();

        return Map.of(
                "user", created,
                "assignedSubjects", assignedSubjects
        );
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(authService.getAllUsers());
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(authService.getUserById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody User user) {
        try {
            return ResponseEntity.ok(authService.updateUser(id, user));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        try {
            authService.deleteUser(id);
            return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/degrees")
    public ResponseEntity<?> createDegree(@RequestBody Degree degree) {
        try {
            return ResponseEntity.ok(lmsService.createDegree(degree));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/degrees")
    public ResponseEntity<?> getAllDegrees() {
        return ResponseEntity.ok(lmsService.getAllDegrees());
    }

    @PostMapping("/degrees/{degreeId}/courses")
    public ResponseEntity<?> createCourseInDegree(
            @PathVariable Long degreeId,
            @RequestBody Course course,
            @RequestParam(required = false) Long teacherId
    ) {
        try {
            return ResponseEntity.ok(lmsService.createCourse(course, teacherId, degreeId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/courses")
    public ResponseEntity<?> createCourse(
            @RequestBody Course course,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long degreeId
    ) {
        try {
            return ResponseEntity.ok(lmsService.createCourse(course, teacherId, degreeId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/courses/{courseId}/teacher/{teacherId}")
    public ResponseEntity<?> assignTeacherToCourse(
            @PathVariable Long courseId,
            @PathVariable Long teacherId
    ) {
        try {
            return ResponseEntity.ok(lmsService.assignTeacherToCourse(courseId, teacherId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/students/{studentId}/academic")
    public ResponseEntity<?> updateStudentAcademic(
            @PathVariable Long studentId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            Long degreeId = body.get("degreeId") != null ? ((Number) body.get("degreeId")).longValue() : null;
            Integer academicYear = body.get("academicYear") != null ? ((Number) body.get("academicYear")).intValue() : null;
            Integer currentTerm = body.get("currentTerm") != null ? ((Number) body.get("currentTerm")).intValue() : null;
            return ResponseEntity.ok(lmsService.updateStudentAcademicProgress(studentId, degreeId, academicYear, currentTerm));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
