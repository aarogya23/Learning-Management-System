package com.project.LMS.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Represents an LMS user account (Admin, Teacher, or Student).
 */
@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;

    @Column(unique = true, nullable = false)
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(255) default 'STUDENT'")
    private Role role = Role.STUDENT;

    /** Degree program the student is enrolled in (applicable for STUDENT users). */
    @ManyToOne
    @JoinColumn(name = "degree_id")
    private Degree degree;

    /** Current academic year (e.g. 1, 2, 3, 4) for a student. */
    private Integer academicYear;

    /** Current semester or trimester number for a student. */
    private Integer currentTerm;

    private LocalDateTime createdAt = LocalDateTime.now();
}
