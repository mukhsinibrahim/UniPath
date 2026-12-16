package com.advising.planner.repository;

import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicProgram;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AcademicProgramRepository extends JpaRepository<AcademicProgram, Long> {

    Optional<AcademicProgram> findByCodeIgnoreCase(String code);

    Optional<AcademicProgram> findByNameIgnoreCase(String name);

    List<AcademicProgram> findAllByOrderByNameAsc();

    List<AcademicProgram> findByLevelOrderByNameAsc(AcademicLevel level);

    List<AcademicProgram> findByCourses_Id(Long courseId);

    List<AcademicProgram> findByCareerPaths_Id(Long careerPathId);
}
