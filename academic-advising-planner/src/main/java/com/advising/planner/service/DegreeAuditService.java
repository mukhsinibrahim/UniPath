package com.advising.planner.service;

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
import com.advising.planner.model.Role;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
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
 * career skill readiness calculation, and read-only "What-If" scenario simulation.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional(readOnly = true)
public class DegreeAuditService {

    private static final Map<String, Double> GRADE_SCALE = Map.of(
            "A", 4.0,
            "B+", 3.5,
            "B", 3.0,
            "C+", 2.5,
            "C", 2.0,
            "D", 1.0,
            "F", 0.0
    );

    private final UserRepository userRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final StudentContactMethodRepository studentContactMethodRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;

    public DegreeAuditService(
            UserRepository userRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            StudentContactMethodRepository studentContactMethodRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository) {
        this.userRepository = userRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.studentContactMethodRepository = studentContactMethodRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
    }

    /**
     * Resolves the currently authenticated student directly from Spring Security context.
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

    public Double gradeToPoints(String grade) {
        if (grade == null || grade.isBlank()) {
            return null;
        }
        return GRADE_SCALE.get(grade.trim().toUpperCase(Locale.ROOT));
    }

    public boolean isValidGrade(String grade) {
        return gradeToPoints(grade) != null;
    }

    /**
     * Validates that every prerequisite of targetCourse is either COMPLETED (passing)
     * or scheduled in an earlier semester (semesterNumber < targetSemester).
     *
     * @return list of unmet prerequisite descriptions (code + title), empty if satisfied.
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
                        LinkedHashMap::new
                ));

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
     * Computes full GPA, credit audit, career readiness, and action alerts for the authenticated student.
     */
    public StudentDashboardDTO getStudentDashboard() {
        User student = resolveCurrentStudent();
        return buildDashboardDto(student);
    }

    /**
     * Computes chart-ready credit breakdown and career skill readiness data for Chart.js.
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
                dashboard.getRemainingCredits()
        ));

        chart.setTargetCareerTitle(dashboard.getTargetCareerTitle());
        chart.setSkillMatchPercentage(dashboard.getSkillMatchPercentage());
        chart.setMatchedSkills(dashboard.getMatchedSkills());
        chart.setMissingSkills(dashboard.getMissingSkills());
        chart.setSkillChartLabels(List.of("Earned / In-Progress Skills", "Missing Required Skills"));
        chart.setSkillChartCounts(List.of(
                dashboard.getMatchedSkills().size(),
                dashboard.getMissingSkills().size()
        ));

        return chart;
    }

    /**
     * Convenience overload resolving the authenticated student before running the read-only simulation.
     */
    public WhatIfResultDTO simulateWhatIf(WhatIfRequestDTO request) {
        User student = resolveCurrentStudent();
        Long careerId = request != null ? request.getSimulatedCareerId() : null;
        List<Long> extraCourseIds = request != null ? request.getExtraCourseIds() : List.of();
        return simulateWhatIf(student, careerId, extraCourseIds);
    }

    /**
     * Read-only "What-If" scenario simulator implemented using Java Streams without saving anything to MySQL.
     */
    public WhatIfResultDTO simulateWhatIf(User student, Long simulatedCareerId, List<Long> extraCourseIds) {
        assertOwnership(student);

        CareerPath simulatedCareer;
        if (simulatedCareerId != null) {
            simulatedCareer = careerPathRepository.findById(simulatedCareerId)
                    .orElseThrow(() -> new IllegalArgumentException("Career path not found with ID: " + simulatedCareerId));
        } else if (student.getTargetCareer() != null) {
            simulatedCareer = student.getTargetCareer();
        } else {
            throw new IllegalArgumentException("Please select a Career Path to simulate.");
        }

        List<StudentCoursePlan> currentPlans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student);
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

        // Current earned/in-progress skills via Java Streams
        Set<Long> currentSkillIds = currentPlans.stream()
                .filter(this::countsTowardSkills)
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        // Simulated skills = current earned/in-progress skills + hypothetical extra courses' skills
        Set<Long> simulatedSkillIds = java.util.stream.Stream.concat(
                        currentSkillIds.stream(),
                        extraCourses.stream().flatMap(c -> c.getSkills().stream()).map(Skill::getId)
                )
                .collect(Collectors.toSet());

        List<Skill> requiredSkills = simulatedCareer.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();

        int currentReadiness = calculateSkillMatchPercent(requiredSkills, currentSkillIds);
        int simulatedReadiness = calculateSkillMatchPercent(requiredSkills, simulatedSkillIds);

        List<String> matchedSkills = requiredSkills.stream()
                .filter(skill -> simulatedSkillIds.contains(skill.getId()))
                .map(Skill::getName)
                .toList();

        List<String> missingSkills = requiredSkills.stream()
                .filter(skill -> !simulatedSkillIds.contains(skill.getId()))
                .map(Skill::getName)
                .toList();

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
                        extraCourses.stream().map(Course::getId)
                )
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
                    return course.getCode() + " (" + course.getTitle() + ") requires: " + String.join(", ", missingPrereqs);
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
        dto.setGpaPoints(plan.getStatus() == PlanCourseStatus.COMPLETED ? gradeToPoints(plan.getGrade()) : null);
        dto.setPrerequisiteCodes(course.getPrerequisites().stream()
                .map(Course::getCode)
                .sorted()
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

        String standing;
        if (gradedCredits == 0) {
            standing = "No Grades Yet";
        } else if (cumulativeGpa >= 3.5) {
            standing = "Dean's List";
        } else if (cumulativeGpa >= 2.0) {
            standing = "Good Standing";
        } else {
            standing = "Academic Watch";
        }

        int requiredCredits = student.getRequiredCredits() != null ? student.getRequiredCredits() : 120;
        int remainingCredits = Math.max(0, requiredCredits - earnedCredits - inProgressCredits - plannedCredits);
        int degreeProgressPercent = requiredCredits > 0
                ? (int) Math.min(100, Math.round((earnedCredits * 100.0) / requiredCredits))
                : 0;

        // Skill readiness against targetCareer
        CareerPath targetCareer = student.getTargetCareer();
        Set<Long> studentSkillIds = plans.stream()
                .filter(this::countsTowardSkills)
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        int skillMatchPercentage = 0;

        if (targetCareer != null) {
            List<Skill> requiredSkills = targetCareer.getRequiredSkills().stream()
                    .sorted(Comparator.comparing(Skill::getName))
                    .toList();
            matchedSkills = requiredSkills.stream()
                    .filter(s -> studentSkillIds.contains(s.getId()))
                    .map(Skill::getName)
                    .toList();
            missingSkills = requiredSkills.stream()
                    .filter(s -> !studentSkillIds.contains(s.getId()))
                    .map(Skill::getName)
                    .toList();
            skillMatchPercentage = calculateSkillMatchPercent(requiredSkills, studentSkillIds);
        }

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
        dto.setAcademicStanding(standing);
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
        dto.setMatchedSkills(matchedSkills);
        dto.setMissingSkills(missingSkills);
        dto.setPlanStatus(planStatus);
        dto.setPlanStatusLabel(planStatus.getDisplayLabel());
        dto.setAdvisorFeedback(student.getAdvisorFeedback() != null ? student.getAdvisorFeedback() : "");
        dto.setAssignedAdvisorName(student.getAssignedAdvisor() != null && student.getAssignedAdvisor().getFullName() != null
                ? student.getAssignedAdvisor().getFullName()
                : "Pending Assignment");
        dto.setCompletedCourseCount(completedCount);
        dto.setInProgressCourseCount(inProgressCount);
        dto.setPlannedCourseCount(plannedCount);
        dto.setHasPhoneOrWhatsApp(hasPhoneOrWhatsApp);
        dto.setHasUnverifiedPhoneOrWhatsApp(hasUnverifiedPhoneOrWhatsApp);
        dto.setUnverifiedContactCount(unverifiedContactCount);
        dto.setPendingActionCount(pendingActionCount);
        return dto;
    }

    private boolean countsTowardSkills(StudentCoursePlan plan) {
        if (plan.getStatus() == PlanCourseStatus.COMPLETED) {
            return !"F".equalsIgnoreCase(plan.getGrade());
        }
        return plan.getStatus() == PlanCourseStatus.IN_PROGRESS;
    }

    private int calculateSkillMatchPercent(List<Skill> requiredSkills, Set<Long> acquiredSkillIds) {
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return 0;
        }
        long matched = requiredSkills.stream()
                .filter(skill -> acquiredSkillIds.contains(skill.getId()))
                .count();
        return (int) Math.round((matched * 100.0) / requiredSkills.size());
    }
}
