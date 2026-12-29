package com.project.LMS.dto;

import com.project.LMS.model.Role;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Request payload used by Admin endpoints to create a user and optionally assign
 * related subject/course IDs when creating a teacher.
 */
@Getter
@Setter
@NoArgsConstructor
public class CreateUserRequest {

    private String fullName;
    private String email;
    private String password;
    private Role role;

    /** Subject/course IDs to assign when creating a teacher. */
    private List<Long> subjectIds;

    /** Alias for subjectIds when clients send courseIds. */
    private List<Long> courseIds;

    /** Degree ID to enroll a student into during user creation. */
    private Long degreeId;

    /** Student's starting/current academic year (e.g. 1, 2, 3, 4). */
    private Integer academicYear;

    /** Student's starting/current semester or trimester number. */
    private Integer currentTerm;

    public List<Long> resolveSubjectIds() {
        if (subjectIds != null && !subjectIds.isEmpty()) {
            return subjectIds;
        }
        return courseIds;
    }
}
