package com.advising.planner.service;

import com.advising.planner.dto.CareerExplorerDTO;
import com.advising.planner.dto.CourseBadgeDTO;
import com.advising.planner.dto.CourseRecommendationDTO;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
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
        return getCareerExplorerCards(false);
    }

    public List<CareerExplorerDTO> getCareerExplorerCards(boolean showAll) {
        User student = degreeAuditService.resolveCurrentStudent();
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student);

        Set<Long> plannedCourseIds = plans.stream()
                .map(StudentCoursePlan::getCourse)
                .filter(java.util.Objects::nonNull)
                .map(Course::getId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        Long targetCareerId = student.getTargetCareer() != null ? student.getTargetCareer().getId() : null;
        AcademicProgram program = student.getAcademicProgram();
        Set<Long> programCareerIds = (program != null && program.getCareerPaths() != null)
                ? program.getCareerPaths().stream()
                        .map(CareerPath::getId)
                        .filter(java.util.Objects::nonNull)
                        .collect(Collectors.toSet())
                : Set.of();

        List<CareerPath> baseCareers;
        if (!showAll && program != null && !program.getCareerPaths().isEmpty()) {
            Set<CareerPath> scoped = new LinkedHashSet<>(program.getCareerPaths());
            if (student.getTargetCareer() != null) {
                scoped.add(student.getTargetCareer());
            }
            baseCareers = scoped.stream()
                    .sorted(Comparator.comparing(CareerPath::getTitle))
                    .toList();
        } else {
            baseCareers = careerPathRepository.findAllByOrderByTitleAsc();
        }

        return baseCareers.stream()
                .map(career -> toExplorerDto(career, plans, plannedCourseIds, targetCareerId, programCareerIds))
                .sorted(Comparator.comparing(CareerExplorerDTO::isTargetCareer).reversed()
                        .thenComparing(CareerExplorerDTO::isProgramAligned).reversed()
                        .thenComparingInt(CareerExplorerDTO::getReadinessPercent).reversed()
                        .thenComparing(CareerExplorerDTO::getTitle))
                .toList();
    }

    public List<CourseRecommendationDTO> getRecommendedCourses() {
        User student = degreeAuditService.resolveCurrentStudent();
        return recommendationStrategy.recommendCourses(student);
    }

    private CareerExplorerDTO toExplorerDto(
            CareerPath career,
            List<StudentCoursePlan> plans,
            Set<Long> plannedCourseIds,
            Long targetCareerId,
            Set<Long> programCareerIds) {

        DegreeAuditService.CareerReadinessBreakdown breakdown =
                DegreeAuditService.computeCareerReadiness(career, plans);

        List<CourseBadgeDTO> recommendedCourses = career.getRecommendedCourses().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .map(c -> new CourseBadgeDTO(
                        c.getId(),
                        c.getCode(),
                        c.getTitle(),
                        c.getCredits(),
                        c.getCategory(),
                        plannedCourseIds.contains(c.getId())))
                .toList();

        CareerExplorerDTO dto = new CareerExplorerDTO();
        dto.setId(career.getId());
        dto.setTitle(career.getTitle());
        dto.setDescription(career.getDescription());
        dto.setAverageSalaryRange(career.getAverageSalaryRange());
        dto.setDemandLevel(career.getDemandLevel());
        dto.setTargetCareer(targetCareerId != null && targetCareerId.equals(career.getId()));
        dto.setProgramAligned(career.getId() != null && programCareerIds.contains(career.getId()));
        dto.setReadinessPercent(breakdown.weightedReadinessPercent());
        dto.setProjectedReadinessPercent(breakdown.projectedReadinessPercent());
        dto.setAcquiredSkills(breakdown.acquiredSkills());
        dto.setInProgressSkills(breakdown.inProgressSkills());
        dto.setMissingSkills(breakdown.missingSkills());
        dto.setRecommendedCourseCodes(career.getRecommendedCourses().stream()
                .map(Course::getCode)
                .sorted()
                .toList());
        dto.setRecommendedCourses(recommendedCourses);
        return dto;
    }
}
