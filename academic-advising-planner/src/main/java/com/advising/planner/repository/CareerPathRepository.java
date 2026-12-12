package com.advising.planner.repository;

import com.advising.planner.model.CareerPath;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CareerPathRepository extends JpaRepository<CareerPath, Long> {

    boolean existsByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCaseAndIdNot(String title, Long id);

    List<CareerPath> findAllByOrderByTitleAsc();

    List<CareerPath> findByTitleContainingIgnoreCaseOrDemandLevelContainingIgnoreCaseOrderByTitleAsc(String title, String demandLevel);

    List<CareerPath> findByRecommendedCourses_Id(Long courseId);

    long countByRequiredSkills_Id(Long skillId);
}
