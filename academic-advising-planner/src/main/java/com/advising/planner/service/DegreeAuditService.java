package com.advising.planner.service;

import com.advising.planner.dto.CourseBadgeDTO;
import com.advising.planner.dto.PlanCourseDTO;
import com.advising.planner.dto.ProgressChartDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.dto.WhatIfRequestDTO;
import com.advising.planner.dto.WhatIfResultDTO;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.ProgramRequestStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.ProgramRequestRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Student-only service providing GPA/credit audits, prerequisite validation,
 * career skill readiness calculation, and read-only "What-If" scenario
 * simulation.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional(readOnly = true)
public class DegreeAuditService {

    private static final Map<String, Double> GRADE_SCALE = Map.of(
            "A", 5.0,
            "B+", 4.0,
            "B", 3.0,
            "C", 2.0,
            "D", 1.0,
            "F", 0.0);

    private final UserRepository userRepository;
    private final AdvisorProfileRepository advisorProfileRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final StudentContactMethodRepository studentContactMethodRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final ProgramRequestRepository programRequestRepository;

    public DegreeAuditService(
            UserRepository userRepository,
            AdvisorProfileRepository advisorProfileRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            StudentContactMethodRepository studentContactMethodRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            ProgramRequestRepository programRequestRepository) {
        this.userRepository = userRepository;
        this.advisorProfileRepository = advisorProfileRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.studentContactMethodRepository = studentContactMethodRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.programRequestRepository = programRequestRepository;
    }

    public record CareerReadinessBreakdown(
            int weightedReadinessPercent,
            int projectedReadinessPercent,
            List<String> acquiredSkills,
            List<String> inProgressSkills,
            List<String> missingSkills) {
    }

    /**
     * Computes weighted career readiness:
     * 1.0 for COMPLETED (non-F) courses, 0.5 for IN_PROGRESS courses, and 0.0 for
     * PLANNED courses
     * (with PLANNED included separately in projectedReadinessPercent).
     */
    public static CareerReadinessBreakdown computeCareerReadiness(CareerPath career, List<StudentCoursePlan> plans) {
        if (career == null || career.getRequiredSkills() == null || career.getRequiredSkills().isEmpty()) {
            return new CareerReadinessBreakdown(0, 0, List.of(), List.of(), List.of());
        }

        List<StudentCoursePlan> safePlans = plans != null ? plans : List.of();
        Set<Long> completedSkillIds = safePlans.stream()
                .filter(p -> p.getCourse() != null
                        && p.getStatus() == PlanCourseStatus.COMPLETED
                        && !"F".equalsIgnoreCase(p.getGrade()))
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        Set<Long> inProgressSkillIds = safePlans.stream()
                .filter(p -> p.getCourse() != null && p.getStatus() == PlanCourseStatus.IN_PROGRESS)
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        Set<Long> plannedSkillIds = safePlans.stream()
                .filter(p -> p.getCourse() != null && p.getStatus() == PlanCourseStatus.PLANNED)
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        List<Skill> requiredSkills = career.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();

        List<String> acquired = new ArrayList<>();
        List<String> inProgress = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        double weightedSum = 0.0;
        int projectedCount = 0;

        for (Skill skill : requiredSkills) {
            Long id = skill.getId();
            boolean isCompleted = completedSkillIds.contains(id);
            boolean isInProgress = !isCompleted && inProgressSkillIds.contains(id);
            boolean isPlanned = plannedSkillIds.contains(id);

            if (isCompleted) {
                weightedSum += 1.0;
                acquired.add(skill.getName());
            } else if (isInProgress) {
                weightedSum += 0.5;
                inProgress.add(skill.getName());
            } else {
                missing.add(skill.getName());
            }

            if (isCompleted || isInProgress || isPlanned) {
                projectedCount++;
            }
        }

        int total = requiredSkills.size();
        int weightedPercent = (int) Math.round((weightedSum * 100.0) / total);
        int projectedPercent = (int) Math.round((projectedCount * 100.0) / total);
        return new CareerReadinessBreakdown(weightedPercent, projectedPercent, acquired, inProgress, missing);
    }

    /**
     * Resolves the currently authenticated student directly from Spring Security
     * context.
     */
    public User resolveCurrentStudent() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Authentication is required to access student resources.");
        }

        String normalizedEmail = authentication.getName().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new AccessDeniedException("Authenticated student account not found."));

        if (user.getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only student accounts can access this resource.");
        }
        return user;
    }

    /**
     * Verifies that the supplied User matches the currently authenticated student.
     */
    public void assertOwnership(User student) {
        User currentStudent = resolveCurrentStudent();
        if (student == null || student.getId() == null || !student.getId().equals(currentStudent.getId())) {
            throw new AccessDeniedException("You are not authorized to access another student's records.");
        }
    }

    public static Double resolveGradePoints(String grade) {
        if (grade == null || grade.isBlank()) {
            return null;
        }
        return GRADE_SCALE.get(grade.trim().toUpperCase(Locale.ROOT));
    }

    public static String classifyGpa(double gpa, int gradedCredits) {
        if (gradedCredits == 0) {
            return "No Grades Yet";
        }
        if (gpa >= 4.40) {
            return "First Class";
        }
        if (gpa >= 3.50) {
            return "Upper Second";
        }
        if (gpa >= 2.70) {
            return "Lower Second";
        }
        if (gpa >= 2.00) {
            return "Pass";
        }
        return "Below Pass";
    }

    public Double gradeToPoints(String grade) {
        return resolveGradePoints(grade);
    }

    public boolean isValidGrade(String grade) {
        return gradeToPoints(grade) != null;
    }

    /**
     * Validates that every prerequisite of targetCourse is either COMPLETED
     * (passing)
     * or scheduled in an earlier semester (semesterNumber < targetSemester).
     *
     * @return list of unmet prerequisite descriptions (code + title), empty if
     *         satisfied.
     */
    public List<String> validatePrerequisites(User student, Course targetCourse, int targetSemester) {
        assertOwnership(student);
        if (targetCourse == null || targetCourse.getPrerequisites().isEmpty()) {
            return List.of();
        }

        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student);
        Map<Long, StudentCoursePlan> planByCourseId = plans.stream()
                .collect(Collectors.toMap(
                        p -> p.getCourse().getId(),
                        p -> p,
                        (first, second) -> first,
                        LinkedHashMap::new));

        return targetCourse.getPrerequisites().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .filter(prereq -> !isPrerequisiteSatisfied(planByCourseId.get(prereq.getId()), targetSemester))
                .map(prereq -> prereq.getCode() + " (" + prereq.getTitle() + ")")
                .toList();
    }

    private boolean isPrerequisiteSatisfied(StudentCoursePlan prereqPlan, int targetSemester) {
        if (prereqPlan == null) {
            return false;
        }
        if (prereqPlan.getStatus() == PlanCourseStatus.COMPLETED) {
            return !"F".equalsIgnoreCase(prereqPlan.getGrade());
        }
        return prereqPlan.getSemesterNumber() < targetSemester;
    }

    /**
     * Computes full GPA, credit audit, career readiness, and action alerts for the
     * authenticated student.
     */
    public StudentDashboardDTO getStudentDashboard() {
        User student = resolveCurrentStudent();
        return buildDashboardDto(student);
    }

    /**
     * Computes chart-ready credit breakdown and career skill readiness data for
     * Chart.js.
     */
    public ProgressChartDTO getProgressChartData() {
        StudentDashboardDTO dashboard = getStudentDashboard();

        ProgressChartDTO chart = new ProgressChartDTO();
        chart.setEarnedCredits(dashboard.getEarnedCredits());
        chart.setInProgressCredits(dashboard.getInProgressCredits());
        chart.setPlannedCredits(dashboard.getPlannedCredits());
        chart.setRemainingCredits(dashboard.getRemainingCredits());
        chart.setRequiredCredits(dashboard.getRequiredCredits());
        chart.setCoreCredits(dashboard.getCoreCredits());
        chart.setElectiveCredits(dashboard.getElectiveCredits());
        chart.setCreditLabels(List.of("Completed", "In Progress", "Planned", "Remaining"));
        chart.setCreditValues(List.of(
                dashboard.getEarnedCredits(),
                dashboard.getInProgressCredits(),
                dashboard.getPlannedCredits(),
                dashboard.getRemainingCredits()));

        chart.setTargetCareerTitle(dashboard.getTargetCareerTitle());
        chart.setSkillMatchPercentage(dashboard.getSkillMatchPercentage());
        chart.setProjectedReadinessPercent(dashboard.getProjectedReadinessPercent());
        chart.setMatchedSkills(dashboard.getMatchedSkills());
        chart.setMissingSkills(dashboard.getMissingSkills());
        chart.setSkillChartLabels(List.of("Earned / In-Progress Skills", "Missing Required Skills"));
        chart.setSkillChartCounts(List.of(
                dashboard.getMatchedSkills().size(),
                dashboard.getMissingSkills().size()));

        return chart;
    }

    /**
     * Convenience overload resolving the authenticated student before running the
     * read-only simulation.
     */
    public WhatIfResultDTO simulateWhatIf(WhatIfRequestDTO request) {
        User student = resolveCurrentStudent();
        Long careerId = request != null ? request.getSimulatedCareerId() : null;
        List<Long> extraCourseIds = request != null ? request.getExtraCourseIds() : List.of();
        return simulateWhatIf(student, careerId, extraCourseIds);
    }

    /**
     * Read-only "What-If" scenario simulator implemented using Java Streams without
     * saving anything to MySQL.
     */
    public WhatIfResultDTO simulateWhatIf(User student, Long simulatedCareerId, List<Long> extraCourseIds) {
        assertOwnership(student);

        CareerPath simulatedCareer;
        if (simulatedCareerId != null) {
            simulatedCareer = careerPathRepository.findById(simulatedCareerId)
                    .orElseThrow(
                            () -> new IllegalArgumentException("Career path not found with ID: " + simulatedCareerId));
        } else if (student.getTargetCareer() != null) {
            simulatedCareer = student.getTargetCareer();
        } else {
            throw new IllegalArgumentException("Please select a Career Path to simulate.");
        }

        List<StudentCoursePlan> currentPlans = studentCoursePlanRepository
                .findByStudentOrderBySemesterNumberAsc(student);
        Set<Long> existingCourseIds = currentPlans.stream()
                .map(p -> p.getCourse().getId())
                .collect(Collectors.toSet());

        List<Course> extraCourses = (extraCourseIds == null ? List.<Long>of() : extraCourseIds).stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(id -> courseRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + id)))
                .sorted(Comparator.comparing(Course::getCode))
                .toList();

        // Current weighted readiness (COMPLETED = 1.0, IN_PROGRESS = 0.5, PLANNED =
        // 0.0)
        Set<Long> completedSkillIds = currentPlans.stream()
                .filter(p -> p.getCourse() != null
                        && p.getStatus() == PlanCourseStatus.COMPLETED
                        && !"F".equalsIgnoreCase(p.getGrade()))
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        Set<Long> inProgressSkillIds = currentPlans.stream()
                .filter(p -> p.getCourse() != null && p.getStatus() == PlanCourseStatus.IN_PROGRESS)
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        Set<Long> extraSkillIds = extraCourses.stream()
                .flatMap(c -> c.getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        List<Skill> requiredSkills = simulatedCareer.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();

        CareerReadinessBreakdown currentBreakdown = computeCareerReadiness(simulatedCareer, currentPlans);
        int currentReadiness = currentBreakdown.weightedReadinessPercent();

        double simWeightedSum = 0.0;
        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        for (Skill skill : requiredSkills) {
            Long id = skill.getId();
            double weight;
            if (completedSkillIds.contains(id) || extraSkillIds.contains(id)) {
                weight = 1.0;
            } else if (inProgressSkillIds.contains(id)) {
                weight = 0.5;
            } else {
                weight = 0.0;
            }
            simWeightedSum += weight;
            if (weight > 0.0) {
                matchedSkills.add(skill.getName());
            } else {
                missingSkills.add(skill.getName());
            }
        }
        int simulatedReadiness = requiredSkills.isEmpty()
                ? 0
                : (int) Math.round((simWeightedSum * 100.0) / requiredSkills.size());

        int currentTotalCredits = currentPlans.stream()
                .filter(p -> !(p.getStatus() == PlanCourseStatus.COMPLETED && "F".equalsIgnoreCase(p.getGrade())))
                .mapToInt(p -> p.getCourse().getCredits())
                .sum();

        int addedCredits = extraCourses.stream()
                .filter(c -> !existingCourseIds.contains(c.getId()))
                .mapToInt(Course::getCredits)
                .sum();

        Set<Long> combinedCourseIds = java.util.stream.Stream.concat(
                existingCourseIds.stream(),
                extraCourses.stream().map(Course::getId))
                .collect(Collectors.toSet());

        List<String> prerequisiteWarnings = extraCourses.stream()
                .map(course -> {
                    List<String> missingPrereqs = course.getPrerequisites().stream()
                            .sorted(Comparator.comparing(Course::getCode))
                            .filter(prereq -> !combinedCourseIds.contains(prereq.getId()))
                            .map(prereq -> prereq.getCode() + " (" + prereq.getTitle() + ")")
                            .toList();
                    if (missingPrereqs.isEmpty()) {
                        return null;
                    }
                    return course.getCode() + " (" + course.getTitle() + ") requires: "
                            + String.join(", ", missingPrereqs);
                })
                .filter(Objects::nonNull)
                .toList();

        WhatIfResultDTO result = new WhatIfResultDTO();
        result.setSimulatedCareerId(simulatedCareer.getId());
        result.setSimulatedCareerTitle(simulatedCareer.getTitle());
        result.setCurrentSkillReadinessPercent(currentReadiness);
        result.setSimulatedSkillReadinessPercent(simulatedReadiness);
        result.setReadinessDeltaPercent(simulatedReadiness - currentReadiness);
        result.setMatchedSkills(matchedSkills);
        result.setMissingSkills(missingSkills);
        result.setCurrentTotalCredits(currentTotalCredits);
        result.setSimulatedTotalCredits(currentTotalCredits + addedCredits);
        result.setAddedCredits(addedCredits);
        result.setExtraCourseCodes(extraCourses.stream().map(Course::getCode).toList());
        result.setPrerequisiteWarnings(prerequisiteWarnings);

        return result;
    }

    public UserResponseDTO toUserResponseDto(User user) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        dto.setRegistrationNumber(user.getRegistrationNumber());
        dto.setProgram(user.getProgram());
        dto.setCurrentYear(user.getCurrentYear());
        dto.setDepartment(user.getDepartment());
        dto.setEnabled(user.isEnabled());
        dto.setAccountStatus(user.getAccountStatus());
        dto.setAvatarUrl(user.getAvatarUrl());
        if (user.getAcademicProgram() != null) {
            dto.setAcademicProgramId(user.getAcademicProgram().getId());
            dto.setAcademicProgramCode(user.getAcademicProgram().getCode());
            dto.setAcademicProgramName(user.getAcademicProgram().getName());
            if (user.getAcademicProgram().getLevel() != null) {
                dto.setAcademicLevelLabel(user.getAcademicProgram().getLevel().getDisplayLabel());
            }
        }
        if (user.getAcademicLevel() != null) {
            dto.setAcademicLevelLabel(user.getAcademicLevel().getDisplayLabel());
        }
        if (user.getAssignedAdvisor() != null) {
            dto.setAssignedAdvisorId(user.getAssignedAdvisor().getId());
            dto.setAssignedAdvisorName(user.getAssignedAdvisor().getFullName());
        }
        return dto;
    }

    public PlanCourseDTO toPlanCourseDto(StudentCoursePlan plan) {
        Course course = plan.getCourse();
        PlanCourseDTO dto = new PlanCourseDTO();
        dto.setId(plan.getId());
        dto.setCourseId(course.getId());
        dto.setCourseCode(course.getCode());
        dto.setCourseTitle(course.getTitle());
        dto.setCredits(course.getCredits());
        dto.setCategory(course.getCategory());
        dto.setSemesterOffered(course.getSemesterOffered());
        dto.setSemesterNumber(plan.getSemesterNumber());
        dto.setStatus(plan.getStatus());
        dto.setStatusLabel(plan.getStatus().getDisplayLabel());
        dto.setGrade(plan.getGrade());
        dto.setGradeVerified(plan.isGradeVerified());
        dto.setGpaPoints(plan.getStatus() == PlanCourseStatus.COMPLETED ? gradeToPoints(plan.getGrade()) : null);
        dto.setPrerequisiteCodes(course.getPrerequisites().stream()
                .map(Course::getCode)
                .sorted()
                .toList());
        dto.setPrerequisites(course.getPrerequisites().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .map(p -> new CourseBadgeDTO(p.getId(), p.getCode(), p.getTitle(), p.getCredits(), p.getCategory(),
                        false))
                .toList());
        dto.setSkillNames(course.getSkills().stream()
                .map(Skill::getName)
                .sorted()
                .toList());
        return dto;
    }

    private StudentDashboardDTO buildDashboardDto(User student) {
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);
        List<StudentContactMethod> contacts = studentContactMethodRepository.findByStudentOrderByTypeAsc(student);

        int gradedCredits = 0;
        double qualityPoints = 0.0;
        int earnedCredits = 0;
        int inProgressCredits = 0;
        int plannedCredits = 0;
        int coreCredits = 0;
        int electiveCredits = 0;
        int completedCount = 0;
        int inProgressCount = 0;
        int plannedCount = 0;

        for (StudentCoursePlan plan : plans) {
            if (plan.getCourse() == null) {
                continue;
            }
            int credits = plan.getCourse().getCredits() != null ? plan.getCourse().getCredits() : 0;
            String category = plan.getCourse().getCategory();
            PlanCourseStatus status = plan.getStatus() != null ? plan.getStatus() : PlanCourseStatus.PLANNED;

            if ("Core".equalsIgnoreCase(category)) {
                coreCredits += credits;
            } else {
                electiveCredits += credits;
            }

            if (status == PlanCourseStatus.COMPLETED) {
                completedCount++;
                Double points = gradeToPoints(plan.getGrade());
                if (points != null) {
                    gradedCredits += credits;
                    qualityPoints += points * credits;
                }
                if (!"F".equalsIgnoreCase(plan.getGrade())) {
                    earnedCredits += credits;
                }
            } else if (status == PlanCourseStatus.IN_PROGRESS) {
                inProgressCount++;
                inProgressCredits += credits;
            } else {
                plannedCount++;
                plannedCredits += credits;
            }
        }

        double cumulativeGpa = gradedCredits > 0
                ? BigDecimal.valueOf(qualityPoints / gradedCredits).setScale(2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        String classification = classifyGpa(cumulativeGpa, gradedCredits);

        int requiredCredits = student.getRequiredCredits() != null ? student.getRequiredCredits() : 120;
        int remainingCredits = Math.max(0, requiredCredits - earnedCredits - inProgressCredits - plannedCredits);
        int degreeProgressPercent = requiredCredits > 0
                ? (int) Math.min(100, Math.round((earnedCredits * 100.0) / requiredCredits))
                : 0;

        // Skill readiness against targetCareer (weighted: COMPLETED=1.0, IN_PROGRESS=0.5, PLANNED=0.0)
        CareerPath targetCareer = student.getTargetCareer();
        CareerReadinessBreakdown readinessBreakdown = computeCareerReadiness(targetCareer, plans);

        List<String> acquiredSkills = readinessBreakdown.acquiredSkills();
        List<String> inProgressSkills = readinessBreakdown.inProgressSkills();
        List<String> matchedSkills = java.util.stream.Stream.concat(acquiredSkills.stream(), inProgressSkills.stream())
                .sorted()
                .toList();
        List<String> missingSkills = readinessBreakdown.missingSkills();
        int skillMatchPercentage = readinessBreakdown.weightedReadinessPercent();
        int projectedReadinessPercent = readinessBreakdown.projectedReadinessPercent();

        Set<Long> plannedCourseIds = plans.stream()
                .map(StudentCoursePlan::getCourse)
                .filter(Objects::nonNull)
                .map(Course::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<CourseBadgeDTO> targetCareerRecommendedCourses = targetCareer == null
                ? List.of()
                : targetCareer.getRecommendedCourses().stream()
                        .sorted(Comparator.comparing(Course::getCode))
                        .map(c -> new CourseBadgeDTO(
                                c.getId(),
                                c.getCode(),
                                c.getTitle(),
                                c.getCredits(),
                                c.getCategory(),
                                plannedCourseIds.contains(c.getId())))
                        .toList();

        boolean hasPhoneOrWhatsApp = contacts.stream()
                .anyMatch(c -> c.getType() == ContactType.PHONE_SMS || c.getType() == ContactType.WHATSAPP);
        boolean hasUnverifiedPhoneOrWhatsApp = contacts.stream()
                .anyMatch(c -> (c.getType() == ContactType.PHONE_SMS || c.getType() == ContactType.WHATSAPP) && !c.isVerified());
        long unverifiedContactCount = contacts.stream().filter(c -> !c.isVerified()).count();

        AcademicPlanStatus planStatus = student.getPlanStatus() != null ? student.getPlanStatus() : AcademicPlanStatus.DRAFT;
        int pendingActionCount = 0;
        if (planStatus == AcademicPlanStatus.DRAFT || planStatus == AcademicPlanStatus.NEEDS_REVISION) {
            pendingActionCount++;
        }
        if (hasUnverifiedPhoneOrWhatsApp || !hasPhoneOrWhatsApp) {
            pendingActionCount++;
        }

        StudentDashboardDTO dto = new StudentDashboardDTO();
        dto.setCurrentUser(toUserResponseDto(student));
        dto.setCumulativeGpa(cumulativeGpa);
        dto.setGradedCredits(gradedCredits);
        dto.setAcademicStanding(classification);
        dto.setDegreeClassification(classification);
        if (student.getAcademicProgram() != null) {
            dto.setAcademicProgramCode(student.getAcademicProgram().getCode());
            dto.setAcademicProgramName(student.getAcademicProgram().getName());
            if (student.getAcademicProgram().getLevel() != null) {
                dto.setAcademicLevelLabel(student.getAcademicProgram().getLevel().getDisplayLabel());
            }
        } else {
            programRequestRepository
                    .findFirstByRequestedByAndStatusOrderByCreatedAtDesc(student, ProgramRequestStatus.PENDING)
                    .ifPresent(req -> {
                        dto.setHasPendingProgramRequest(true);
                        dto.setPendingProgramRequestName(req.getRequestedName());
                        dto.setPendingProgramRequestLevel(req.getRequestedLevel());
                    });
        }
        if (student.getAcademicLevel() != null) {
            dto.setAcademicLevelLabel(student.getAcademicLevel().getDisplayLabel());
        }
        dto.setEarnedCredits(earnedCredits);
        dto.setInProgressCredits(inProgressCredits);
        dto.setPlannedCredits(plannedCredits);
        dto.setRemainingCredits(remainingCredits);
        dto.setRequiredCredits(requiredCredits);
        dto.setDegreeProgressPercent(degreeProgressPercent);
        dto.setCoreCredits(coreCredits);
        dto.setElectiveCredits(electiveCredits);
        dto.setTargetCareerId(targetCareer != null ? targetCareer.getId() : null);
        dto.setTargetCareerTitle(targetCareer != null && targetCareer.getTitle() != null
                ? targetCareer.getTitle()
                : "Not Selected");
        dto.setSkillMatchPercentage(skillMatchPercentage);
        dto.setProjectedReadinessPercent(projectedReadinessPercent);
        dto.setAcquiredSkills(acquiredSkills);
        dto.setInProgressSkills(inProgressSkills);
        dto.setMatchedSkills(matchedSkills);
        dto.setMissingSkills(missingSkills);
        dto.setTargetCareerRecommendedCourses(targetCareerRecommendedCourses);
        dto.setPlanStatus(planStatus);
        dto.setPlanStatusLabel(planStatus.getDisplayLabel());
        dto.setAdvisorFeedback(student.getAdvisorFeedback() != null ? student.getAdvisorFeedback() : "");
        dto.setAdvisorFeedbackAt(student.getAdvisorFeedbackAt());
        dto.setAssignedAdvisorName(student.getAssignedAdvisor() != null && student.getAssignedAdvisor().getFullName() != null
                ? student.getAssignedAdvisor().getFullName()
                : "Pending Assignment");

        if (student.getAssignedAdvisor() != null) {
            dto.setAssignedAdvisorCard(buildAdvisorCardDto(student.getAssignedAdvisor()));
        }
        dto.setCompletedCourseCount(completedCount);
        dto.setInProgressCourseCount(inProgressCount);
        dto.setPlannedCourseCount(plannedCount);
        dto.setHasPhoneOrWhatsApp(hasPhoneOrWhatsApp);
        dto.setHasUnverifiedPhoneOrWhatsApp(hasUnverifiedPhoneOrWhatsApp);
        dto.setUnverifiedContactCount(unverifiedContactCount);
        dto.setPendingActionCount(pendingActionCount);
        return dto;
    }

    private UserResponseDTO buildAdvisorCardDto(User advisor) {
        UserResponseDTO card = toUserResponseDto(advisor);
        advisorProfileRepository.findByUser(advisor).ifPresent(profile -> {
            card.setAcademicRank(profile.getAcademicRank());
            card.setInstitutionStatus(profile.getInstitutionStatus());
            card.setHighestQualification(profile.getHighestQualification());
            card.setYearsOfExperience(profile.getYearsOfExperience());
            card.setSpecialization(profile.getSpecialization());
            card.setBioSummary(profile.getBioSummary());
            card.setCvFileUrl(profile.getCvFileUrl());
            card.setApprovalStatus(profile.getApprovalStatus());
        });
        return card;
    }
}
