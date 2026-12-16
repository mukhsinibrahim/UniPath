package com.advising.planner.service;

import com.advising.planner.dto.CourseBadgeDTO;
import com.advising.planner.dto.CourseRecommendationDTO;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Rule-based course recommendation engine weighted by missing target career skills (+30 pts each),
 * satisfied prerequisites (+20 pts), and career-recommended course alignment (+10 pts).
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional(readOnly = true)
public class CareerWeightedRecommendationService implements RecommendationStrategy {

    private static final int MISSING_SKILL_WEIGHT = 30;
    private static final int PREREQ_MET_WEIGHT = 20;
    private static final int CAREER_RECOMMENDED_WEIGHT = 10;
    private static final int MAX_RECOMMENDATIONS = 6;

    private final CourseRepository courseRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final DegreeAuditService degreeAuditService;

    public CareerWeightedRecommendationService(
            CourseRepository courseRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            DegreeAuditService degreeAuditService) {
        this.courseRepository = courseRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.degreeAuditService = degreeAuditService;
    }

    @Override
    public List<CourseRecommendationDTO> recommendCourses(User student) {
        degreeAuditService.assertOwnership(student);

        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);
        Map<Long, StudentCoursePlan> planByCourseId = plans.stream()
                .filter(p -> p.getCourse() != null)
                .collect(Collectors.toMap(
                        p -> p.getCourse().getId(),
                        p -> p,
                        (first, second) -> first,
                        LinkedHashMap::new
                ));

        Set<Long> acquiredSkillIds = plans.stream()
                .filter(this::countsTowardSkills)
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        CareerPath targetCareer = student.getTargetCareer();
        Set<Long> missingTargetSkillIds = targetCareer == null
                ? Set.of()
                : targetCareer.getRequiredSkills().stream()
                        .map(Skill::getId)
                        .filter(id -> !acquiredSkillIds.contains(id))
                        .collect(Collectors.toSet());

        Set<Long> careerRecommendedCourseIds = targetCareer == null
                ? Set.of()
                : targetCareer.getRecommendedCourses().stream()
                        .map(Course::getId)
                        .collect(Collectors.toSet());

        int baselineNextSemester = plans.stream()
                .filter(p -> p.getStatus() == PlanCourseStatus.COMPLETED || p.getStatus() == PlanCourseStatus.IN_PROGRESS)
                .map(StudentCoursePlan::getSemesterNumber)
                .filter(java.util.Objects::nonNull)
                .max(Integer::compareTo)
                .map(maxSem -> Math.min(8, maxSem + 1))
                .orElse(1);

        List<Course> allCourses = courseRepository.findAllByOrderByCodeAsc();
        List<CourseRecommendationDTO> recommendations = new ArrayList<>();

        for (Course course : allCourses) {
            if (planByCourseId.containsKey(course.getId())) {
                continue;
            }

            List<String> missingSkillsCovered = course.getSkills().stream()
                    .filter(skill -> missingTargetSkillIds.contains(skill.getId()))
                    .map(Skill::getName)
                    .sorted()
                    .toList();

            List<Course> missingPrereqCourses = course.getPrerequisites().stream()
                    .sorted(Comparator.comparing(Course::getCode))
                    .filter(prereq -> !isPrerequisiteSatisfiedForRecommendation(planByCourseId.get(prereq.getId())))
                    .toList();

            List<String> missingPrereqs = missingPrereqCourses.stream()
                    .map(prereq -> prereq.getCode() + " (" + prereq.getTitle() + ")")
                    .toList();

            List<CourseBadgeDTO> missingPrereqBadges = missingPrereqCourses.stream()
                    .map(prereq -> new CourseBadgeDTO(prereq.getId(), prereq.getCode(), prereq.getTitle(),
                            prereq.getCredits(), prereq.getCategory(), planByCourseId.containsKey(prereq.getId())))
                    .toList();

            boolean prereqsMet = missingPrereqs.isEmpty();
            boolean careerRecommended = careerRecommendedCourseIds.contains(course.getId());

            int score = (missingSkillsCovered.size() * MISSING_SKILL_WEIGHT)
                    + (prereqsMet ? PREREQ_MET_WEIGHT : 0)
                    + (careerRecommended ? CAREER_RECOMMENDED_WEIGHT : 0);

            int maxPrereqSemester = course.getPrerequisites().stream()
                    .map(prereq -> planByCourseId.get(prereq.getId()))
                    .filter(java.util.Objects::nonNull)
                    .map(StudentCoursePlan::getSemesterNumber)
                    .filter(java.util.Objects::nonNull)
                    .max(Integer::compareTo)
                    .orElse(0);
            int suggestedSemester = Math.min(8, Math.max(baselineNextSemester, maxPrereqSemester + 1));

            CourseRecommendationDTO dto = new CourseRecommendationDTO();
            dto.setCourseId(course.getId());
            dto.setCourseCode(course.getCode());
            dto.setCourseTitle(course.getTitle());
            dto.setCredits(course.getCredits());
            dto.setCategory(course.getCategory());
            dto.setSemesterOffered(course.getSemesterOffered());
            dto.setScore(score);
            dto.setMissingSkillsCovered(missingSkillsCovered);
            dto.setPrerequisitesMet(prereqsMet);
            dto.setMissingPrerequisites(missingPrereqs);
            dto.setMissingPrerequisiteBadges(missingPrereqBadges);
            dto.setRecommendedByCareer(careerRecommended);
            dto.setSuggestedSemester(suggestedSemester);
            dto.setReason(buildPlainEnglishReason(missingSkillsCovered, prereqsMet, missingPrereqs, careerRecommended, targetCareer));
            recommendations.add(dto);
        }

        return recommendations.stream()
                .sorted(Comparator.comparingInt(CourseRecommendationDTO::getScore).reversed()
                        .thenComparing(Comparator.comparingInt((CourseRecommendationDTO r) -> r.getMissingSkillsCovered().size()).reversed())
                        .thenComparing(CourseRecommendationDTO::getCourseCode))
                .limit(MAX_RECOMMENDATIONS)
                .toList();
    }

    private boolean countsTowardSkills(StudentCoursePlan plan) {
        if (plan.getStatus() == PlanCourseStatus.COMPLETED) {
            return !"F".equalsIgnoreCase(plan.getGrade());
        }
        return plan.getStatus() == PlanCourseStatus.IN_PROGRESS;
    }

    private boolean isPrerequisiteSatisfiedForRecommendation(StudentCoursePlan prereqPlan) {
        if (prereqPlan == null) {
            return false;
        }
        if (prereqPlan.getStatus() == PlanCourseStatus.COMPLETED) {
            return !"F".equalsIgnoreCase(prereqPlan.getGrade());
        }
        return prereqPlan.getStatus() == PlanCourseStatus.IN_PROGRESS;
    }

    private String buildPlainEnglishReason(
            List<String> missingSkillsCovered,
            boolean prereqsMet,
            List<String> missingPrereqs,
            boolean careerRecommended,
            CareerPath targetCareer) {

        List<String> parts = new ArrayList<>();
        if (!missingSkillsCovered.isEmpty()) {
            parts.add("Builds " + missingSkillsCovered.size() + " missing skill"
                    + (missingSkillsCovered.size() > 1 ? "s" : "") + ": "
                    + String.join(", ", missingSkillsCovered));
        } else if (careerRecommended && targetCareer != null) {
            parts.add("Recommended for " + targetCareer.getTitle());
        } else {
            parts.add("Broadens technical degree electives");
        }

        if (prereqsMet) {
            parts.add("Prerequisites met");
        } else {
            parts.add("Missing prereq: " + String.join(", ", missingPrereqs));
        }

        if (careerRecommended && !missingSkillsCovered.isEmpty() && targetCareer != null) {
            parts.add("Career track core");
        }
        return String.join(" \u2022 ", parts);
    }
}
