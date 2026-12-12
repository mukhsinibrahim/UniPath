package com.advising.planner.repository;

import com.advising.planner.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    Optional<Course> findByCodeIgnoreCase(String code);

    List<Course> findAllByOrderByCodeAsc();

    List<Course> findByCodeContainingIgnoreCaseOrTitleContainingIgnoreCaseOrderByCodeAsc(String code, String title);

    List<Course> findByPrerequisites_Id(Long prerequisiteId);

    long countBySkills_Id(Long skillId);
}
