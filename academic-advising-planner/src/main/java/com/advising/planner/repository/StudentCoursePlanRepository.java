package com.advising.planner.repository;

import com.advising.planner.model.Course;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentCoursePlanRepository extends JpaRepository<StudentCoursePlan, Long> {

    List<StudentCoursePlan> findByStudentOrderBySemesterNumberAsc(User student);

    List<StudentCoursePlan> findByStudentOrderBySemesterNumberAscCourse_CodeAsc(User student);

    boolean existsByStudentAndCourse(User student, Course course);

    Optional<StudentCoursePlan> findByIdAndStudent(Long id, User student);

    long countByStudent(User student);

    boolean existsByCourse_Id(Long courseId);
}
