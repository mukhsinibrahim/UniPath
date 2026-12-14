package com.advising.planner.service;

import com.advising.planner.dto.AdvisorDashboardDTO;
import com.advising.planner.dto.AdvisorStudentSummaryDTO;
import com.advising.planner.dto.AppointmentDTO;
import com.advising.planner.dto.ContactMethodDTO;
import com.advising.planner.dto.PlanCourseDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.event.PlanReviewedEvent;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AppointmentStatus;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.AppointmentRepository;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Advisor-only service managing the Advisor Dashboard, assigned student cohorts,
 * degree plan review & approval workflow, and masked contact visibility.
 */
@Service
@PreAuthorize("hasRole('ADVISOR')")
@Transactional
public class AdvisorService {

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
    private final StudentContactMethodRepository contactMethodRepository;
    private final AppointmentRepository appointmentRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final AppointmentService appointmentService;
    private final ApplicationEventPublisher eventPublisher;

    public AdvisorService(
            UserRepository userRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            StudentContactMethodRepository contactMethodRepository,
            AppointmentRepository appointmentRepository,
            NotificationDeliveryLogRepository deliveryLogRepository,
            AppointmentService appointmentService,
            ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.contactMethodRepository = contactMethodRepository;
        this.appointmentRepository = appointmentRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.appointmentService = appointmentService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public AdvisorDashboardDTO getAdvisorDashboard() {
        User advisor = resolveCurrentAdvisor();
        List<AdvisorStudentSummaryDTO> assignedStudents = getAssignedStudents();

        List<AdvisorStudentSummaryDTO> pendingPlanStudents = assignedStudents.stream()
                .filter(s -> s.getPlanStatus() == AcademicPlanStatus.PENDING_APPROVAL
                        || s.getPlanStatus() == AcademicPlanStatus.NEEDS_REVISION)
                .toList();

        List<AppointmentDTO> upcomingAppointments = appointmentRepository
                .findByAdvisorAndStatusInAndSlot_StartTimeUtcAfterOrderBySlot_StartTimeUtcAsc(
                        advisor,
                        List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED),
                        ZonedDateTime.now(ZoneOffset.UTC))
                .stream()
                .map(a -> appointmentService.toAppointmentDto(a, false))
                .toList();

        long pendingReviewCount = userRepository.countByAssignedAdvisorAndPlanStatus(
                advisor, AcademicPlanStatus.PENDING_APPROVAL);

        AdvisorDashboardDTO dto = new AdvisorDashboardDTO();
        dto.setCurrentUser(toAdvisorUserDto(advisor, assignedStudents.size()));
        dto.setAssignedStudentsCount(assignedStudents.size());
        dto.setPlansAwaitingReviewCount(pendingReviewCount);
        dto.setUpcomingSessionsCount(upcomingAppointments.size());
        dto.setDispatchedNotificationsCount(deliveryLogRepository.count());
        dto.setPendingPlanStudents(pendingPlanStudents);
        dto.setUpcomingAppointments(upcomingAppointments);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<AdvisorStudentSummaryDTO> getAssignedStudents() {
        User advisor = resolveCurrentAdvisor();
        return userRepository.findByAssignedAdvisorOrderByFullNameAsc(advisor).stream()
                .map(this::toStudentSummaryDto)
                .toList();
    }

    /**
     * Approves or requests revisions on an assigned student's degree plan and emits PlanReviewedEvent.
     */
    public AdvisorStudentSummaryDTO reviewStudentPlan(Long studentId, AcademicPlanStatus decision, String advisorFeedback) {
        User advisor = resolveCurrentAdvisor();
        if (studentId == null) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        if (decision != AcademicPlanStatus.APPROVED && decision != AcademicPlanStatus.NEEDS_REVISION) {
            throw new IllegalArgumentException("Plan review decision must be APPROVED or NEEDS_REVISION.");
        }

        String trimmedFeedback = advisorFeedback != null ? advisorFeedback.trim() : "";
        if (decision == AcademicPlanStatus.NEEDS_REVISION && trimmedFeedback.isEmpty()) {
            throw new IllegalArgumentException("Please provide revision feedback when requesting changes.");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found."));

        if (student.getAssignedAdvisor() == null
                || !student.getAssignedAdvisor().getId().equals(advisor.getId())) {
            throw new AccessDeniedException("You can only review plans for students assigned to you.");
        }

        student.setPlanStatus(decision);
        student.setAdvisorFeedback(trimmedFeedback.isEmpty() ? null : trimmedFeedback);
        User saved = userRepository.save(student);

        eventPublisher.publishEvent(new PlanReviewedEvent(
                saved.getId(),
                advisor.getId(),
                decision,
                saved.getAdvisorFeedback()
        ));

        return toStudentSummaryDto(saved);
    }

    private AdvisorStudentSummaryDTO toStudentSummaryDto(User student) {
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);

        int gradedCredits = 0;
        double qualityPoints = 0.0;
        int earnedCredits = 0;
        for (StudentCoursePlan plan : plans) {
            if (plan.getCourse() == null) {
                continue;
            }
            int credits = plan.getCourse().getCredits() != null ? plan.getCourse().getCredits() : 0;
            if (plan.getStatus() == PlanCourseStatus.COMPLETED) {
                Double pts = plan.getGrade() != null ? GRADE_SCALE.get(plan.getGrade().trim().toUpperCase(Locale.ROOT)) : null;
                if (pts != null) {
                    gradedCredits += credits;
                    qualityPoints += pts * credits;
                }
                if (!"F".equalsIgnoreCase(plan.getGrade())) {
                    earnedCredits += credits;
                }
            }
        }

        double gpa = gradedCredits > 0
                ? BigDecimal.valueOf(qualityPoints / gradedCredits).setScale(2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        List<PlanCourseDTO> planDtos = plans.stream()
                .map(this::toPlanCourseDto)
                .toList();

        Map<Integer, List<PlanCourseDTO>> semesterMap = new LinkedHashMap<>();
        for (int sem = 1; sem <= 8; sem++) {
            final int s = sem;
            List<PlanCourseDTO> semCourses = planDtos.stream()
                    .filter(c -> c.getSemesterNumber() != null && c.getSemesterNumber() == s)
                    .toList();
            if (!semCourses.isEmpty()) {
                semesterMap.put(s, semCourses);
            }
        }

        // Mask phone/WhatsApp values before returning in any Advisor-facing DTO
        List<ContactMethodDTO> maskedContacts = contactMethodRepository.findByStudentOrderByTypeAsc(student).stream()
                .map(this::toMaskedContactDto)
                .toList();

        AdvisorStudentSummaryDTO dto = new AdvisorStudentSummaryDTO();
        dto.setStudentId(student.getId());
        dto.setFullName(student.getFullName());
        dto.setEmail(student.getEmail());
        dto.setRegistrationNumber(student.getRegistrationNumber());
        dto.setProgram(student.getProgram());
        dto.setCurrentYear(student.getCurrentYear());
        dto.setCumulativeGpa(gpa);
        dto.setEarnedCredits(earnedCredits);
        dto.setRequiredCredits(student.getRequiredCredits());
        dto.setTargetCareerTitle(student.getTargetCareer() != null ? student.getTargetCareer().getTitle() : "Not Selected");
        dto.setPlanStatus(student.getPlanStatus());
        dto.setPlanStatusLabel(student.getPlanStatus().getDisplayLabel());
        dto.setAdvisorFeedback(student.getAdvisorFeedback());
        dto.setPlannedCourses(planDtos);
        dto.setSemesterMap(semesterMap);
        dto.setMaskedContacts(maskedContacts);
        return dto;
    }

    private PlanCourseDTO toPlanCourseDto(StudentCoursePlan plan) {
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
        dto.setPrerequisiteCodes(course.getPrerequisites().stream().map(Course::getCode).sorted().toList());
        dto.setSkillNames(course.getSkills().stream().map(Skill::getName).sorted().toList());
        return dto;
    }

    private ContactMethodDTO toMaskedContactDto(StudentContactMethod contact) {
        ContactMethodDTO dto = new ContactMethodDTO();
        dto.setId(contact.getId());
        dto.setType(contact.getType());
        dto.setTypeLabel(contact.getType().getDisplayLabel());
        dto.setValue(ContactMaskingUtil.maskContact(contact.getType(), contact.getValue()));
        dto.setVerified(contact.isVerified());
        dto.setActive(contact.isActive());
        dto.setConsentGiven(contact.getConsentGivenAt() != null);
        dto.setConsentGivenAt(contact.getConsentGivenAt());
        return dto;
    }

    private UserResponseDTO toAdvisorUserDto(User advisor, long assignedCount) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(advisor.getId());
        dto.setFullName(advisor.getFullName());
        dto.setEmail(advisor.getEmail());
        dto.setRole(advisor.getRole());
        dto.setDepartment(advisor.getDepartment());
        dto.setAssignedStudentCount(assignedCount);
        return dto;
    }

    private User resolveCurrentAdvisor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new AccessDeniedException("Authentication is required.");
        }
        String email = auth.getName().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Authenticated advisor account not found."));
        if (user.getRole() != Role.ADVISOR) {
            throw new AccessDeniedException("Only advisor accounts can access this resource.");
        }
        return user;
    }
}
