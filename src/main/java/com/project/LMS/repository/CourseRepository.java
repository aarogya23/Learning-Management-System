package com.project.LMS.repository;

import com.project.LMS.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByStudentsId(Long studentId);
    List<Course> findByTeacherId(Long teacherId);
    List<Course> findByDegreeId(Long degreeId);
    List<Course> findByDegreeIdAndAcademicYearAndTermNumber(Long degreeId, Integer academicYear, Integer termNumber);
}
