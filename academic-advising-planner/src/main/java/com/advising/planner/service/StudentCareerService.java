package com.advising.planner.service;

import com.advising.planner.dto.CareerExplorerDTO;
import com.advising.planner.dto.CourseRecommendationDTO;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Student-only service powering the Career Path Explorer with skill gap readiness
 * and rule-based course recommendations.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional(readOnly = true)
public class StudentCareerService {

    private final CareerPathRepository careerPathRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final DegreeAuditService degreeAuditService;
    private final RecommendationStrategy recommendationStrategy;

    public StudentCareerService(
            CareerPathRepository careerPathRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            DegreeAuditService degreeAuditService,
            RecommendationStrategy recommendationStrategy) {
        this.careerPathRepository = careerPathRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.degreeAuditService = degreeAuditService;
        this.recommendationStrategy = recommendationStrategy;
    }

    public List<CareerExplorerDTO> getCareerExplorerCards() {
        User student = degreeAuditService.resolveCurrentStudent();
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student);

        Set<Long> studentSkillIds = plans.stream()
                .filter(p -> p.getStatus() == PlanCourseStatus.IN_PROGRESS
                        || (p.getStatus() == PlanCourseStatus.COMPLETED && !"F".equalsIgnoreCase(p.getGrade())))
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        Long targetCareerId = student.getTargetCareer() != null ? student.getTargetCareer().getId() : null;

        return careerPathRepository.findAllByOrderByTitleAsc().stream()
                .map(career -> toExplorerDto(career, studentSkillIds, targetCareerId))
                .sorted(Comparator.comparing(CareerExplorerDTO::isTargetCareer).reversed()
                        .thenComparingInt(CareerExplorerDTO::getReadinessPercent).reversed()
                        .thenComparing(CareerExplorerDTO::getTitle))
                .toList();
    }

    public List<CourseRecommendationDTO> getRecommendedCourses() {
        User student = degreeAuditService.resolveCurrentStudent();
        return recommendationStrategy.recommendCourses(student);
    }

    private CareerExplorerDTO toExplorerDto(CareerPath career, Set<Long> studentSkillIds, Long targetCareerId) {
        List<Skill> required = career.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();

        List<String> acquired = required.stream()
                .filter(s -> studentSkillIds.contains(s.getId()))
                .map(Skill::getName)
                .toList();

        List<String> missing = required.stream()
                .filter(s -> !studentSkillIds.contains(s.getId()))
                .map(Skill::getName)
                .toList();

        int readiness = required.isEmpty()
                ? 0
                : (int) Math.round((acquired.size() * 100.0) / required.size());

        CareerExplorerDTO dto = new CareerExplorerDTO();
        dto.setId(career.getId());
        dto.setTitle(career.getTitle());
        dto.setDescription(career.getDescription());
        dto.setAverageSalaryRange(career.getAverageSalaryRange());
        dto.setDemandLevel(career.getDemandLevel());
        dto.setTargetCareer(targetCareerId != null && targetCareerId.equals(career.getId()));
        dto.setReadinessPercent(readiness);
        dto.setAcquiredSkills(acquired);
        dto.setMissingSkills(missing);
        dto.setRecommendedCourseCodes(career.getRecommendedCourses().stream()
                .map(Course::getCode)
                .sorted()
                .toList());
        return dto;
    }
}
