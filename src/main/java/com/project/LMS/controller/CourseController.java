package com.project.LMS.controller;

import com.project.LMS.services.LmsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoints for browsing degrees and their associated subjects/courses.
 */
@RestController
@RequestMapping("/api/courses")
public class CourseController {

    @Autowired
    private LmsService lmsService;

    @GetMapping
    public ResponseEntity<?> getAllCourses() {
        return ResponseEntity.ok(lmsService.getAllCourses());
    }

    @GetMapping("/degrees")
    public ResponseEntity<?> getAllDegrees() {
        return ResponseEntity.ok(lmsService.getAllDegrees());
    }

    @GetMapping("/degrees/{degreeId}")
    public ResponseEntity<?> getCoursesByDegree(@PathVariable Long degreeId) {
        try {
            return ResponseEntity.ok(lmsService.getCoursesByDegree(degreeId));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }
}
