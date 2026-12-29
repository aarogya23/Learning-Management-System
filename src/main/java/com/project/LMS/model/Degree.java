package com.project.LMS.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a university degree program (e.g. Bachelor of IT, Bachelor of Science)
 * that groups multiple subjects/courses under a faculty or discipline.
 */
@Entity
@Table(name = "degree")
@Getter
@Setter
@NoArgsConstructor
public class Degree {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(unique = true)
    private String code;

    /** Degree level such as BACHELOR, MASTER, or DIPLOMA. */
    private String level;

    /** Faculty or stream such as IT, Science, or Management. */
    private String faculty;

    /** Optional department or specialization name. */
    private String department;

    /** Academic term system: SEMESTER, TRIMESTER, or YEARLY. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(50) default 'SEMESTER'")
    private AcademicTermType academicTermType = AcademicTermType.SEMESTER;

    /** Total program duration in years (e.g. 3 or 4). */
    private Integer durationYears;

    /** Total number of semesters or trimesters in the degree (e.g. 8 semesters or 12 trimesters). */
    private Integer totalTerms;

    private String description;

    @JsonIgnore
    @OneToMany(mappedBy = "degree")
    private List<Course> subjects = new ArrayList<>();

    private LocalDateTime createdAt = LocalDateTime.now();
}
