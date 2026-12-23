package com.project.LMS.controller;

import com.project.LMS.model.Assessment;
import com.project.LMS.model.LearningMaterial;
import com.project.LMS.services.LmsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/teacher")
public class TeacherController {

    @Autowired
    private LmsService lmsService;

    @PostMapping("/courses/{courseId}/materials")
    public ResponseEntity<?> addMaterial(
            @PathVariable Long courseId,
            @RequestBody LearningMaterial material,
            Authentication auth
    ) {
        try {
            return ResponseEntity.ok(lmsService.addMaterial(courseId, material, auth.getName()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/courses/{courseId}/assessments")
    public ResponseEntity<?> assignAssessment(
            @PathVariable Long courseId,
            @RequestBody Assessment assessment,
            Authentication auth
    ) {
        try {
            return ResponseEntity.ok(lmsService.assignAssessment(courseId, assessment, auth.getName()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/assessments/{assessmentId}/submissions")
    public ResponseEntity<?> getSubmissions(@PathVariable Long assessmentId) {
        return ResponseEntity.ok(lmsService.getSubmissionsForAssessment(assessmentId));
    }

    @PutMapping("/submissions/{submissionId}/check")
    public ResponseEntity<?> checkSubmission(
            @PathVariable Long submissionId,
            @RequestBody Map<String, Object> body
    ) {
        try {
            Integer marks = body.get("marks") != null ? ((Number) body.get("marks")).intValue() : null;
            String feedback = (String) body.get("feedback");
            return ResponseEntity.ok(lmsService.checkSubmission(submissionId, marks, feedback));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
