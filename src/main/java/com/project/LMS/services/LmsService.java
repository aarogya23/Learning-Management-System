package com.project.LMS.services;

import com.project.LMS.model.*;
import com.project.LMS.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Core LMS service managing degrees, courses/subjects, teacher assignments,
 * learning materials, assessments, and student submissions.
 */
@Service
public class LmsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DegreeRepository degreeRepository;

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

    // --- Degrees ---
    public Degree createDegree(Degree degree) {
        if (degree.getName() == null || degree.getName().isBlank()) {
            throw new IllegalArgumentException("Degree name is required");
        }
        if (degree.getCode() != null && !degree.getCode().isBlank()
                && degreeRepository.existsByCodeIgnoreCase(degree.getCode().trim())) {
            throw new RuntimeException("Degree code already exists");
        }
        return degreeRepository.save(degree);
    }

    public List<Degree> getAllDegrees() {
        return degreeRepository.findAll();
    }

    public Degree getDegreeById(Long degreeId) {
        return degreeRepository.findById(degreeId)
                .orElseThrow(() -> new RuntimeException("Degree not found"));
    }

    public List<Course> getCoursesByDegree(Long degreeId) {
        getDegreeById(degreeId);
        return courseRepository.findByDegreeId(degreeId);
    }

    /**
     * Assigns or updates a student's degree, academic year, and current semester/trimester.
     */
    public User updateStudentAcademicProgress(Long studentId, Long degreeId, Integer academicYear, Integer currentTerm) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        if (student.getRole() != Role.STUDENT) {
            throw new IllegalArgumentException("Academic year/term can only be updated for a STUDENT");
        }

        Degree degree = degreeId != null ? getDegreeById(degreeId) : student.getDegree();
        validateAcademicProgress(degree, academicYear, currentTerm);

        if (degreeId != null) {
            student.setDegree(degree);
        }
        if (academicYear != null) {
            student.setAcademicYear(academicYear);
        }
        if (currentTerm != null) {
            student.setCurrentTerm(currentTerm);
        }
        return userRepository.save(student);
    }

    public List<Course> getCoursesForStudentDegree(String studentEmail, Integer academicYear, Integer termNumber) {
        User student = getUserByEmail(studentEmail);
        if (student.getDegree() == null) {
            throw new RuntimeException("Student is not assigned to any degree yet");
        }
        if (academicYear != null && termNumber != null) {
            return courseRepository.findByDegreeIdAndAcademicYearAndTermNumber(
                    student.getDegree().getId(), academicYear, termNumber);
        }
        return courseRepository.findByDegreeId(student.getDegree().getId());
    }

    private void validateAcademicProgress(Degree degree, Integer academicYear, Integer currentTerm) {
        if (academicYear != null && academicYear < 1) {
            throw new IllegalArgumentException("Academic year must be at least 1");
        }
        if (currentTerm != null && currentTerm < 1) {
            throw new IllegalArgumentException("Current semester/trimester must be at least 1");
        }
        if (degree != null) {
            if (academicYear != null && degree.getDurationYears() != null
                    && academicYear > degree.getDurationYears()) {
                throw new IllegalArgumentException(
                        "Academic year cannot exceed degree duration (" + degree.getDurationYears() + " years)");
            }
            if (currentTerm != null && degree.getTotalTerms() != null
                    && currentTerm > degree.getTotalTerms()) {
                throw new IllegalArgumentException(
                        "Current term cannot exceed total terms (" + degree.getTotalTerms() + ")");
            }
        }
    }

    // --- Courses / Subjects ---
    public Course createCourse(Course course, Long teacherId) {
        return createCourse(course, teacherId, null);
    }

    public Course createCourse(Course course, Long teacherId, Long degreeId) {
        if (degreeId != null) {
            Degree degree = getDegreeById(degreeId);
            course.setDegree(degree);
        } else if (course.getDegree() != null && course.getDegree().getId() != null) {
            Degree degree = getDegreeById(course.getDegree().getId());
            course.setDegree(degree);
        }

        if (teacherId != null) {
            User teacher = getValidatedTeacher(teacherId);
            course.setTeacher(teacher);
        }
        if (course.getTermNumber() == null && course.getSemester() != null) {
            course.setTermNumber(course.getSemester());
        } else if (course.getSemester() == null && course.getTermNumber() != null) {
            course.setSemester(course.getTermNumber());
        }
        return courseRepository.save(course);
    }

    public Course assignTeacherToCourse(Long courseId, Long teacherId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        User teacher = getValidatedTeacher(teacherId);
        course.setTeacher(teacher);
        return courseRepository.save(course);
    }

    @Transactional
    public List<Course> assignTeacherToCourses(Long teacherId, List<Long> courseIds) {
        User teacher = getValidatedTeacher(teacherId);
        List<Course> courses = courseRepository.findAllById(courseIds);
        if (courses.size() != courseIds.stream().distinct().count()) {
            throw new RuntimeException("One or more subject/course IDs were not found");
        }
        for (Course course : courses) {
            course.setTeacher(teacher);
        }
        return courseRepository.saveAll(courses);
    }

    private User getValidatedTeacher(Long teacherId) {
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("Teacher not found"));
        if (teacher.getRole() != Role.TEACHER) {
            throw new RuntimeException("Assigned user must have TEACHER role");
        }
        return teacher;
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

        if (student.getDegree() != null && course.getDegree() != null
                && !student.getDegree().getId().equals(course.getDegree().getId())) {
            throw new SecurityException("This subject belongs to a different degree than your enrolled degree");
        }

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
