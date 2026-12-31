package com.advising.planner.service;

import com.advising.planner.dto.CareerPathDTO;
import com.advising.planner.dto.CourseBadgeDTO;
import com.advising.planner.dto.CourseDTO;
import com.advising.planner.dto.PlanCourseDTO;
import com.advising.planner.dto.PlanReviewHistoryDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.event.PlanSubmittedEvent;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.PlanReviewHistory;
import com.advising.planner.model.ProgramRequest;
import com.advising.planner.model.ProgramRequestStatus;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.PlanReviewHistoryRepository;
import com.advising.planner.repository.ProgramRequestRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Student-only service managing degree course planning, prerequisite enforcement,
 * target career selection, and advisor approval submission.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional
public class StudentPlannerService {

    private final UserRepository userRepository;
    private final AcademicProgramRepository academicProgramRepository;
    private final ProgramRequestRepository programRequestRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final PlanReviewHistoryRepository planReviewHistoryRepository;
    private final DegreeAuditService degreeAuditService;
    private final ApplicationEventPublisher eventPublisher;

    public StudentPlannerService(
            UserRepository userRepository,
            AcademicProgramRepository academicProgramRepository,
            ProgramRequestRepository programRequestRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            PlanReviewHistoryRepository planReviewHistoryRepository,
            DegreeAuditService degreeAuditService,
            ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.academicProgramRepository = academicProgramRepository;
        this.programRequestRepository = programRequestRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.planReviewHistoryRepository = planReviewHistoryRepository;
        this.degreeAuditService = degreeAuditService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getCurrentStudentDto() {
        return degreeAuditService.toUserResponseDto(degreeAuditService.resolveCurrentStudent());
    }

    @Transactional(readOnly = true)
    public List<PlanCourseDTO> getPlanCourses() {
        User student = degreeAuditService.resolveCurrentStudent();
        return studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student)
                .stream()
                .map(degreeAuditService::toPlanCourseDto)
                .toList();
    }

    /**
     * Returns the concrete set of course IDs currently saved in student_course_plans for the logged-in student.
     */
    @Transactional(readOnly = true)
    public Set<Long> getPlannedCourseIds() {
        User student = degreeAuditService.resolveCurrentStudent();
        return studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student)
                .stream()
                .map(StudentCoursePlan::getCourse)
                .filter(java.util.Objects::nonNull)
                .map(Course::getId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Transactional(readOnly = true)
    public List<PlanCourseDTO> getTranscriptCourses() {
        return getPlanCourses().stream()
                .filter(c -> c.getStatus() == PlanCourseStatus.COMPLETED || c.getStatus() == PlanCourseStatus.IN_PROGRESS)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CourseDTO> getCourseCatalog(String searchQuery, String category) {
        return getCourseCatalog(searchQuery, category, false);
    }

    @Transactional(readOnly = true)
    public List<CourseDTO> getCourseCatalog(String searchQuery, String category, boolean showAll) {
        User student = degreeAuditService.resolveCurrentStudent();
        AcademicProgram program = student.getAcademicProgram();

        List<Course> baseCourses;
        if (!showAll && program != null && !program.getCourses().isEmpty()) {
            baseCourses = program.getCourses().stream()
                    .sorted(Comparator.comparing(Course::getCode))
                    .toList();
        } else {
            baseCourses = courseRepository.findAllByOrderByCodeAsc();
        }

        String trimmedQuery = (searchQuery != null && !searchQuery.isBlank())
                ? searchQuery.trim().toLowerCase(Locale.ROOT)
                : null;

        return baseCourses.stream()
                .filter(c -> trimmedQuery == null
                        || (c.getCode() != null && c.getCode().toLowerCase(Locale.ROOT).contains(trimmedQuery))
                        || (c.getTitle() != null && c.getTitle().toLowerCase(Locale.ROOT).contains(trimmedQuery)))
                .filter(c -> category == null || category.isBlank()
                        || category.equalsIgnoreCase("ALL")
                        || c.getCategory().equalsIgnoreCase(category.trim()))
                .map(this::toCourseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AcademicProgram> getActivePrograms() {
        return academicProgramRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public boolean hasProgramCourses() {
        AcademicProgram program = degreeAuditService.resolveCurrentStudent().getAcademicProgram();
        return program != null && !program.getCourses().isEmpty();
    }

    @Transactional(readOnly = true)
    public ProgramRequest getLatestProgramRequestForCurrentStudent() {
        User student = degreeAuditService.resolveCurrentStudent();
        return programRequestRepository.findFirstByRequestedByOrderByCreatedAtDesc(student).orElse(null);
    }

    /**
     * Allows a student (e.g., after a pending or dismissed program request) to select an active program.
     */
    public AcademicProgram selectActiveProgram(Long programId) {
        User student = degreeAuditService.resolveCurrentStudent();
        if (programId == null) {
            throw new IllegalArgumentException("Please select an active academic program.");
        }
        AcademicProgram program = academicProgramRepository.findById(programId)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found."));
        if (!program.isActive()) {
            throw new IllegalArgumentException("Selected academic program is archived. Please choose an active program.");
        }

        student.setAcademicProgram(program);
        student.setProgram(program.getName());
        student.setAcademicLevel(program.getLevel());
        if (program.getRequiredCredits() != null) {
            student.setRequiredCredits(program.getRequiredCredits());
        }
        userRepository.save(student);

        List<ProgramRequest> pending = programRequestRepository.findByRequestedByAndStatus(
                student, ProgramRequestStatus.PENDING);
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        for (ProgramRequest req : pending) {
            req.setStatus(ProgramRequestStatus.MAPPED);
            req.setResolvedProgram(program);
            req.setResolvedAt(now);
            req.setAdminNote("Student selected active program from Profile.");
            programRequestRepository.save(req);
        }

        return program;
    }

    @Transactional(readOnly = true)
    public List<CareerPathDTO> getAllCareers() {
        return careerPathRepository.findAllByOrderByTitleAsc().stream()
                .map(this::toCareerDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CareerPathDTO> getCareersForCurrentStudent(boolean showAll) {
        User student = degreeAuditService.resolveCurrentStudent();
        AcademicProgram program = student.getAcademicProgram();
        if (showAll || program == null || program.getCareerPaths().isEmpty()) {
            return getAllCareers();
        }
        Set<CareerPath> scoped = new LinkedHashSet<>(program.getCareerPaths());
        if (student.getTargetCareer() != null) {
            scoped.add(student.getTargetCareer());
        }
        return scoped.stream()
                .sorted(Comparator.comparing(CareerPath::getTitle))
                .map(this::toCareerDto)
                .toList();
    }

    /**
     * Adds a course to the authenticated student's degree plan after duplicate and prerequisite checks.
     * Resets an APPROVED or PENDING_APPROVAL plan back to DRAFT upon modification.
     */
    public PlanCourseDTO addCourseToPlan(Long courseId, Integer semesterNumber, PlanCourseStatus status, String grade) {
        User student = degreeAuditService.resolveCurrentStudent();

        if (courseId == null) {
            throw new IllegalArgumentException("Please select a course to add.");
        }
        if (semesterNumber == null || semesterNumber < 1 || semesterNumber > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Course status is required.");
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + courseId));

        if (studentCoursePlanRepository.existsByStudentAndCourse(student, course)) {
            throw new IllegalArgumentException(
                    course.getCode() + " (" + course.getTitle() + ") is already in your degree plan.");
        }

        List<String> missingPrereqs = degreeAuditService.validatePrerequisites(student, course, semesterNumber);
        if (!missingPrereqs.isEmpty()) {
            throw new IllegalStateException(
                    "Prerequisite check failed for " + course.getCode() + " in Semester " + semesterNumber
                            + ". Complete or schedule in an earlier semester: "
                            + String.join(", ", missingPrereqs) + ".");
        }

        String normalizedGrade = normalizeGradeForStatus(status, grade);

        StudentCoursePlan plan = new StudentCoursePlan(student, course, semesterNumber, status, normalizedGrade);
        StudentCoursePlan saved = studentCoursePlanRepository.save(plan);

        resetPlanStatusIfEditedAfterApproval(student);
        return degreeAuditService.toPlanCourseDto(saved);
    }

    /**
     * Removes a course entry owned by the authenticated student.
     */
    public void removeCourseFromPlan(Long planId) {
        User student = degreeAuditService.resolveCurrentStudent();
        StudentCoursePlan plan = studentCoursePlanRepository.findByIdAndStudent(planId, student)
                .orElseThrow(() -> {
                    if (studentCoursePlanRepository.existsById(planId)) {
                        return new AccessDeniedException("You cannot modify another student's degree plan.");
                    }
                    return new IllegalArgumentException("Planned course entry not found.");
                });

        studentCoursePlanRepository.delete(plan);
        resetPlanStatusIfEditedAfterApproval(student);
    }

    /**
     * Auto-populates starter courses from the student's AcademicProgram into Semesters 1-8
     * in prerequisite-respecting waves if the student's roadmap is currently empty.
     */
    public int autoPopulateProgramRoadmap() {
        User student = degreeAuditService.resolveCurrentStudent();
        if (studentCoursePlanRepository.countByStudent(student) > 0) {
            throw new IllegalStateException(
                    "Your degree roadmap already contains scheduled courses. Remove existing courses first to reload the program roadmap.");
        }

        AcademicProgram program = student.getAcademicProgram();
        if (program == null && student.getProgram() != null && !student.getProgram().isBlank()) {
            program = academicProgramRepository.findByNameIgnoreCase(student.getProgram().trim()).orElse(null);
        }

        List<Course> basePool = (program != null && !program.getCourses().isEmpty())
                ? program.getCourses().stream().sorted(Comparator.comparing(Course::getCode)).toList()
                : courseRepository.findAllByOrderByCodeAsc();

        List<Course> starterCandidates = basePool.stream()
                .filter(c -> "Core".equalsIgnoreCase(c.getCategory()))
                .sorted(Comparator.comparing(Course::getCode))
                .toList();
        if (starterCandidates.isEmpty()) {
            starterCandidates = basePool;
        }
        if (starterCandidates.isEmpty()) {
            throw new IllegalStateException("No starter courses are configured for your academic program.");
        }

        Map<Long, Integer> assignedSemesterByCourseId = new LinkedHashMap<>();
        List<Course> remaining = new ArrayList<>(starterCandidates);

        boolean progress = true;
        while (progress && !remaining.isEmpty()) {
            progress = false;
            List<Course> nextRemaining = new ArrayList<>();
            for (Course course : remaining) {
                boolean allPrereqsScheduled = course.getPrerequisites().stream()
                        .allMatch(prereq -> assignedSemesterByCourseId.containsKey(prereq.getId()));
                if (!allPrereqsScheduled) {
                    nextRemaining.add(course);
                    continue;
                }

                int maxPrereqSem = course.getPrerequisites().stream()
                        .map(prereq -> assignedSemesterByCourseId.get(prereq.getId()))
                        .max(Integer::compareTo)
                        .orElse(0);
                if (maxPrereqSem >= 8) {
                    continue;
                }

                int targetSem = maxPrereqSem + 1;
                if ("Semester 1".equalsIgnoreCase(course.getSemesterOffered()) && targetSem % 2 == 0 && targetSem < 8) {
                    targetSem++;
                } else if ("Semester 2".equalsIgnoreCase(course.getSemesterOffered()) && targetSem % 2 != 0 && targetSem < 8) {
                    targetSem++;
                }

                studentCoursePlanRepository.save(
                        new StudentCoursePlan(student, course, targetSem, PlanCourseStatus.PLANNED, null));
                assignedSemesterByCourseId.put(course.getId(), targetSem);
                progress = true;
            }
            remaining = nextRemaining;
        }

        if (assignedSemesterByCourseId.isEmpty()) {
            throw new IllegalStateException("Could not schedule starter courses due to unmet prerequisites.");
        }

        resetPlanStatusIfEditedAfterApproval(student);
        return assignedSemesterByCourseId.size();
    }

    @Transactional(readOnly = true)
    public List<PlanReviewHistoryDTO> getPlanReviewHistory() {
        User student = degreeAuditService.resolveCurrentStudent();
        return planReviewHistoryRepository.findByStudentOrderByCreatedAtDesc(student).stream()
                .map(entry -> {
                    PlanReviewHistoryDTO dto = new PlanReviewHistoryDTO();
                    dto.setId(entry.getId());
                    dto.setActorName(entry.getActorName());
                    dto.setActorRole(entry.getActorRole());
                    dto.setStatus(entry.getStatus());
                    dto.setStatusLabel(entry.getStatus() != null ? entry.getStatus().getDisplayLabel() : "");
                    dto.setComment(entry.getComment());
                    dto.setCreatedAt(entry.getCreatedAt());
                    return dto;
                })
                .toList();
    }

    /**
     * Updates the authenticated student's target career path.
     * Preserves any previous advisorFeedback; when the student already has a planned roadmap and
     * was APPROVED or NEEDS_REVISION, moves planStatus to PENDING_APPROVAL and notifies the advisor.
     */
    public CareerPathDTO updateTargetCareer(Long careerPathId) {
        User student = degreeAuditService.resolveCurrentStudent();
        if (careerPathId == null) {
            throw new IllegalArgumentException("Please select a target career path.");
        }

        CareerPath careerPath = careerPathRepository.findById(careerPathId)
                .orElseThrow(() -> new IllegalArgumentException("Career path not found with ID: " + careerPathId));

        student.setTargetCareer(careerPath);
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);
        AcademicPlanStatus previousStatus = student.getPlanStatus();
        boolean triggersReapproval = !plans.isEmpty()
                && (previousStatus == AcademicPlanStatus.APPROVED || previousStatus == AcademicPlanStatus.NEEDS_REVISION);

        if (triggersReapproval) {
            student.setPlanStatus(AcademicPlanStatus.PENDING_APPROVAL);
        }

        User saved = userRepository.save(student);

        if (triggersReapproval) {
            String reason = "Updated target career to " + careerPath.getTitle() + " — pending advisor re-approval.";
            planReviewHistoryRepository.save(new PlanReviewHistory(
                    saved,
                    saved.getFullName(),
                    "STUDENT",
                    AcademicPlanStatus.PENDING_APPROVAL,
                    reason,
                    ZonedDateTime.now(ZoneOffset.UTC)
            ));
            publishPlanSubmitted(saved, plans, reason);
        }

        return toCareerDto(careerPath);
    }

    /**
     * Submits the authenticated student's plan for advisor review while preserving prior advisor feedback.
     */
    public void submitPlanForApproval() {
        User student = degreeAuditService.resolveCurrentStudent();
        if (student.getPlanStatus() == AcademicPlanStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Your degree plan is already pending advisor approval.");
        }
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);
        if (plans.isEmpty()) {
            throw new IllegalStateException("Add at least one course to your degree plan before submitting for approval.");
        }
        student.setPlanStatus(AcademicPlanStatus.PENDING_APPROVAL);
        User saved = userRepository.save(student);

        String reason = "Submitted degree plan (" + plans.size() + " course(s)) for advisor review.";
        planReviewHistoryRepository.save(new PlanReviewHistory(
                saved,
                saved.getFullName(),
                "STUDENT",
                AcademicPlanStatus.PENDING_APPROVAL,
                reason,
                ZonedDateTime.now(ZoneOffset.UTC)
        ));

        publishPlanSubmitted(saved, plans, reason);
    }

    private void publishPlanSubmitted(User student, List<StudentCoursePlan> plans, String reason) {
        if (student.getAssignedAdvisor() == null) {
            return;
        }
        CareerPath career = student.getTargetCareer();
        DegreeAuditService.CareerReadinessBreakdown readiness =
                DegreeAuditService.computeCareerReadiness(career, plans);

        eventPublisher.publishEvent(new PlanSubmittedEvent(
                student.getId(),
                student.getAssignedAdvisor().getId(),
                student.getFullName(),
                student.getEmail(),
                student.getRegistrationNumber(),
                student.getProgram() != null ? student.getProgram() : "Unassigned Program",
                plans.size(),
                career != null ? career.getTitle() : "Not Selected",
                career != null ? career.getDemandLevel() : null,
                career != null ? career.getAverageSalaryRange() : null,
                career != null ? career.getDescription() : null,
                readiness.weightedReadinessPercent(),
                readiness.projectedReadinessPercent(),
                readiness.missingSkills(),
                reason
        ));
    }

    private void resetPlanStatusIfEditedAfterApproval(User student) {
        AcademicPlanStatus currentStatus = student.getPlanStatus();
        if (currentStatus == AcademicPlanStatus.APPROVED || currentStatus == AcademicPlanStatus.PENDING_APPROVAL) {
            student.setPlanStatus(AcademicPlanStatus.DRAFT);
            userRepository.save(student);
        }
    }

    private String normalizeGradeForStatus(PlanCourseStatus status, String grade) {
        if (status != PlanCourseStatus.COMPLETED) {
            return null;
        }
        if (grade == null || grade.isBlank()) {
            return "B";
        }
        String normalized = grade.trim().toUpperCase(Locale.ROOT);
        if (!degreeAuditService.isValidGrade(normalized)) {
            throw new IllegalArgumentException(
                    "Invalid grade '" + grade + "'. Allowed grades: A, B+, B, C, D, F.");
        }
        return normalized;
    }

    private CourseDTO toCourseDto(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setCode(course.getCode());
        dto.setTitle(course.getTitle());
        dto.setDescription(course.getDescription());
        dto.setCredits(course.getCredits());
        dto.setSemesterOffered(course.getSemesterOffered());
        dto.setCategory(course.getCategory());
        dto.setPrerequisiteCodes(course.getPrerequisites().stream()
                .map(Course::getCode)
                .sorted()
                .toList());
        dto.setPrerequisites(course.getPrerequisites().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .map(p -> new CourseBadgeDTO(p.getId(), p.getCode(), p.getTitle(), p.getCredits(), p.getCategory(), false))
                .toList());
        dto.setSkillNames(course.getSkills().stream()
                .map(Skill::getName)
                .sorted()
                .toList());
        return dto;
    }

    private CareerPathDTO toCareerDto(CareerPath careerPath) {
        CareerPathDTO dto = new CareerPathDTO();
        dto.setId(careerPath.getId());
        dto.setTitle(careerPath.getTitle());
        dto.setDescription(careerPath.getDescription());
        dto.setAverageSalaryRange(careerPath.getAverageSalaryRange());
        dto.setDemandLevel(careerPath.getDemandLevel());
        dto.setRequiredSkillNames(careerPath.getRequiredSkills().stream()
                .map(Skill::getName)
                .sorted()
                .toList());
        dto.setRecommendedCourseCodes(careerPath.getRecommendedCourses().stream()
                .map(Course::getCode)
                .sorted()
                .toList());
        dto.setRecommendedCourseIds(careerPath.getRecommendedCourses().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .map(Course::getId)
                .toList());
        return dto;
    }
}
