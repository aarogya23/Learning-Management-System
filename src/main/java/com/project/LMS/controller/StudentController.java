package com.project.LMS.controller;

import com.project.LMS.model.Submission;
import com.project.LMS.model.User;
import com.project.LMS.services.LmsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Student endpoints for degree/year/term info, course enrollment, materials, assessments, and submissions.
 */
@RestController
@RequestMapping("/api/student")
public class StudentController {

    @Autowired
    private LmsService lmsService;

    @GetMapping("/academic")
    public ResponseEntity<?> myAcademicInfo(Authentication auth) {
        User student = lmsService.getUserByEmail(auth.getName());
        Map<String, Object> info = new HashMap<>();
        info.put("email", student.getEmail());
        info.put("fullName", student.getFullName());
        info.put("degree", student.getDegree());
        info.put("academicYear", student.getAcademicYear());
        info.put("currentTerm", student.getCurrentTerm());
        info.put("termType", student.getDegree() != null ? student.getDegree().getAcademicTermType() : null);
        return ResponseEntity.ok(info);
    }

    @GetMapping("/degree/courses")
    public ResponseEntity<?> myDegreeCourses(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer term,
            Authentication auth
    ) {
        try {
            return ResponseEntity.ok(lmsService.getCoursesForStudentDegree(auth.getName(), year, term));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/courses/{courseId}/select")
    public ResponseEntity<?> selectCourse(@PathVariable Long courseId, Authentication auth) {
        try {
            return ResponseEntity.ok(lmsService.selectCourse(courseId, auth.getName()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/courses")
    public ResponseEntity<?> myCourses(Authentication auth) {
        return ResponseEntity.ok(lmsService.getStudentCourses(auth.getName()));
    }

    @GetMapping("/courses/{courseId}/materials")
    public ResponseEntity<?> getMaterials(@PathVariable Long courseId, Authentication auth) {
        try {
            return ResponseEntity.ok(lmsService.getCourseMaterialsForStudent(courseId, auth.getName()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/courses/{courseId}/assessments")
    public ResponseEntity<?> getAssessments(@PathVariable Long courseId, Authentication auth) {
        try {
            return ResponseEntity.ok(lmsService.getCourseAssessmentsForStudent(courseId, auth.getName()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/assessments/{assessmentId}/submit")
    public ResponseEntity<?> submitAssessment(
            @PathVariable Long assessmentId,
            @RequestBody Submission submission,
            Authentication auth
    ) {
        try {
            return ResponseEntity.ok(lmsService.submitAssessment(assessmentId, submission, auth.getName()));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/submissions")
    public ResponseEntity<?> mySubmissions(Authentication auth) {
        return ResponseEntity.ok(lmsService.getStudentSubmissions(auth.getName()));
    }
}
