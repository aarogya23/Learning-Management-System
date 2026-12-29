package com.project.LMS;

import com.project.LMS.controller.AdminController;
import com.project.LMS.dto.CreateUserRequest;
import com.project.LMS.model.Course;
import com.project.LMS.model.Degree;
import com.project.LMS.model.Role;
import com.project.LMS.model.User;
import com.project.LMS.repository.CourseRepository;
import com.project.LMS.repository.DegreeRepository;
import com.project.LMS.repository.UserRepository;
import com.project.LMS.services.AuthService;
import com.project.LMS.services.LmsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DegreeAndTeacherAssignmentTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private DegreeRepository degreeRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private LmsService lmsService;

    @Mock
    private AuthService authService;

    @Mock
    private LmsService mockedLmsService;

    @InjectMocks
    private AdminController adminController;

    @Test
    void createsDegreeAndLinksMultipleSubjects() {
        Degree bit = new Degree();
        bit.setId(1L);
        bit.setName("Bachelor of Information Technology");
        bit.setCode("BIT");
        bit.setLevel("BACHELOR");
        bit.setFaculty("IT");

        when(degreeRepository.existsByCodeIgnoreCase("BIT")).thenReturn(false);
        when(degreeRepository.save(bit)).thenReturn(bit);
        when(degreeRepository.findById(1L)).thenReturn(Optional.of(bit));
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));

        Degree savedDegree = lmsService.createDegree(bit);
        assertEquals("IT", savedDegree.getFaculty());

        Course javaSubject = new Course();
        javaSubject.setTitle("Object-Oriented Programming");
        javaSubject.setSubjectCode("IT-101");
        javaSubject.setSemester(1);

        Course savedSubject = lmsService.createCourse(javaSubject, null, 1L);
        assertEquals(bit, savedSubject.getDegree());
        assertEquals("IT-101", savedSubject.getSubjectCode());
    }

    @Test
    void adminCreatesTeacherAndAssignsRelatedSubjects() {
        User createdTeacher = new User();
        createdTeacher.setId(5L);
        createdTeacher.setFullName("Prof. Alan");
        createdTeacher.setEmail("alan@lms.com");
        createdTeacher.setRole(Role.TEACHER);

        Course subject1 = new Course();
        subject1.setId(10L);
        subject1.setTitle("Data Structures");
        subject1.setTeacher(createdTeacher);

        Course subject2 = new Course();
        subject2.setId(11L);
        subject2.setTitle("Operating Systems");
        subject2.setTeacher(createdTeacher);

        when(authService.createCredential(any(User.class), eq(Role.TEACHER))).thenReturn(createdTeacher);
        when(mockedLmsService.assignTeacherToCourses(5L, List.of(10L, 11L)))
                .thenReturn(List.of(subject1, subject2));

        CreateUserRequest request = new CreateUserRequest();
        request.setFullName("Prof. Alan");
        request.setEmail("alan@lms.com");
        request.setPassword("secret123");
        request.setSubjectIds(List.of(10L, 11L));

        ResponseEntity<?> response = adminController.createTeacher(request);
        assertEquals(200, response.getStatusCode().value());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertNotNull(body);
        assertEquals(createdTeacher, body.get("user"));
        assertEquals(List.of(subject1, subject2), body.get("assignedSubjects"));
    }

    @Test
    void rejectsAssigningSubjectsWhenCreatingNonTeacher() {
        CreateUserRequest request = new CreateUserRequest();
        request.setFullName("Student Sam");
        request.setEmail("sam@lms.com");
        request.setPassword("secret123");
        request.setRole(Role.STUDENT);
        request.setSubjectIds(List.of(10L));

        ResponseEntity<?> response = adminController.createUser(request);
        assertEquals(400, response.getStatusCode().value());
        verifyNoInteractions(authService);
    }
}
