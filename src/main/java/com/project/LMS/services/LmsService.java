package com.project.LMS.services;

import com.project.LMS.model.*;
import com.project.LMS.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LmsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private LearningMaterialRepository materialRepository;

    @Autowired
    private AssessmentRepository assessmentRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    // --- Courses ---
    public Course createCourse(Course course, Long teacherId) {
        if (teacherId != null) {
            User teacher = userRepository.findById(teacherId)
                    .orElseThrow(() -> new RuntimeException("Teacher not found"));
            if (teacher.getRole() != Role.TEACHER) {
                throw new RuntimeException("Assigned user must have TEACHER role");
            }
            course.setTeacher(teacher);
        }
        return courseRepository.save(course);
    }

    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    // --- Teacher: Learning Materials & Formative Assessments ---
    public LearningMaterial addMaterial(Long courseId, LearningMaterial material, String teacherEmail) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        User teacher = getUserByEmail(teacherEmail);

        material.setCourse(course);
        material.setUploadedBy(teacher);
        return materialRepository.save(material);
    }

    public Assessment assignAssessment(Long courseId, Assessment assessment, String teacherEmail) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        User teacher = getUserByEmail(teacherEmail);

        assessment.setCourse(course);
        assessment.setCreatedBy(teacher);
        return assessmentRepository.save(assessment);
    }

    public List<Submission> getSubmissionsForAssessment(Long assessmentId) {
        return submissionRepository.findByAssessmentId(assessmentId);
    }

    public Submission checkSubmission(Long submissionId, Integer marks, String feedback) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));

        submission.setMarks(marks);
        submission.setFeedback(feedback);
        submission.setChecked(true);
        return submissionRepository.save(submission);
    }

    // --- Student: Course Selection, Resources & Submissions ---
    public Course selectCourse(Long courseId, String studentEmail) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        User student = getUserByEmail(studentEmail);

        course.getStudents().add(student);
        return courseRepository.save(course);
    }

    public List<Course> getStudentCourses(String studentEmail) {
        User student = getUserByEmail(studentEmail);
        return courseRepository.findByStudentsId(student.getId());
    }

    public List<LearningMaterial> getCourseMaterialsForStudent(Long courseId, String studentEmail) {
        verifyStudentEnrolled(courseId, studentEmail);
        return materialRepository.findByCourseId(courseId);
    }

    public List<Assessment> getCourseAssessmentsForStudent(Long courseId, String studentEmail) {
        verifyStudentEnrolled(courseId, studentEmail);
        return assessmentRepository.findByCourseId(courseId);
    }

    public Submission submitAssessment(Long assessmentId, Submission submission, String studentEmail) {
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new RuntimeException("Assessment not found"));
        User student = getUserByEmail(studentEmail);

        verifyStudentEnrolled(assessment.getCourse().getId(), studentEmail);

        submission.setAssessment(assessment);
        submission.setStudent(student);
        submission.setChecked(false);
        return submissionRepository.save(submission);
    }

    public List<Submission> getStudentSubmissions(String studentEmail) {
        User student = getUserByEmail(studentEmail);
        return submissionRepository.findByStudentId(student.getId());
    }

    private void verifyStudentEnrolled(Long courseId, String studentEmail) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        User student = getUserByEmail(studentEmail);

        boolean enrolled = course.getStudents().stream()
                .anyMatch(s -> s.getId().equals(student.getId()));
        if (!enrolled) {
            throw new SecurityException("You must select/enroll in this course to access its resources");
        }
    }
}
