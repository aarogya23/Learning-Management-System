package com.project.LMS.repository;

import com.project.LMS.model.Degree;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository for managing {@link Degree} entities.
 */
public interface DegreeRepository extends JpaRepository<Degree, Long> {

    List<Degree> findByFacultyIgnoreCase(String faculty);

    List<Degree> findByLevelIgnoreCase(String level);

    boolean existsByCodeIgnoreCase(String code);
}
