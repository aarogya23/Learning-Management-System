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

    public List<Long> resolveSubjectIds() {
        if (subjectIds != null && !subjectIds.isEmpty()) {
            return subjectIds;
        }
        return courseIds;
    }
}
