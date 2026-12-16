package com.advising.planner.service;

import com.advising.planner.dto.AdvisorDashboardDTO;
import com.advising.planner.dto.AdvisorStudentSummaryDTO;
import com.advising.planner.dto.AppointmentDTO;
import com.advising.planner.dto.ContactMethodDTO;
import com.advising.planner.dto.CourseBadgeDTO;
import com.advising.planner.dto.PlanCourseDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.event.PlanReviewedEvent;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AdvisorProfile;
import com.advising.planner.model.AppointmentStatus;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.PlanReviewHistory;
import com.advising.planner.model.Role;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.AppointmentRepository;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.PlanReviewHistoryRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Advisor-only service managing the Advisor Dashboard, assigned student cohorts,
 * degree plan review & approval workflow, and masked contact visibility.
 */
@Service
@PreAuthorize("hasRole('ADVISOR')")
@Transactional
public class AdvisorService {

    private static final Logger log = LoggerFactory.getLogger(AdvisorService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+[1-9]\\d{8,14}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final AdvisorProfileRepository advisorProfileRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final StudentContactMethodRepository contactMethodRepository;
    private final AppointmentRepository appointmentRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final PlanReviewHistoryRepository planReviewHistoryRepository;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    public AdvisorService(
            UserRepository userRepository,
            AdvisorProfileRepository advisorProfileRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            StudentContactMethodRepository contactMethodRepository,
            AppointmentRepository appointmentRepository,
            NotificationDeliveryLogRepository deliveryLogRepository,
            PlanReviewHistoryRepository planReviewHistoryRepository,
            AppointmentService appointmentService,
            NotificationService notificationService,
            FileStorageService fileStorageService,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.advisorProfileRepository = advisorProfileRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.contactMethodRepository = contactMethodRepository;
        this.appointmentRepository = appointmentRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.planReviewHistoryRepository = planReviewHistoryRepository;
        this.appointmentService = appointmentService;
        this.notificationService = notificationService;
        this.fileStorageService = fileStorageService;
        this.passwordEncoder = passwordEncoder;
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
        dto.setRecentNotifications(notificationService.getRecentNotificationsForCurrentUser());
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

        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        student.setPlanStatus(decision);
        if (!trimmedFeedback.isEmpty()) {
            student.setAdvisorFeedback(trimmedFeedback);
            student.setAdvisorFeedbackAt(now);
        }
        User saved = userRepository.save(student);

        planReviewHistoryRepository.save(new PlanReviewHistory(
                saved,
                advisor.getFullName(),
                "ADVISOR",
                decision,
                trimmedFeedback.isEmpty() ? "Degree plan approved." : trimmedFeedback,
                now
        ));

        eventPublisher.publishEvent(new PlanReviewedEvent(
                saved.getId(),
                advisor.getId(),
                decision,
                saved.getAdvisorFeedback()
        ));

        return toStudentSummaryDto(saved);
    }

    /**
     * Verifies all self-reported COMPLETED grades for an assigned student.
     */
    public AdvisorStudentSummaryDTO verifyStudentGrades(Long studentId) {
        User advisor = resolveCurrentAdvisor();
        if (studentId == null) {
            throw new IllegalArgumentException("Student ID is required.");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found."));

        if (student.getAssignedAdvisor() == null
                || !student.getAssignedAdvisor().getId().equals(advisor.getId())) {
            throw new AccessDeniedException("You can only verify grades for students assigned to you.");
        }

        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);
        List<StudentCoursePlan> toVerify = plans.stream()
                .filter(p -> p.getStatus() == PlanCourseStatus.COMPLETED && !p.isGradeVerified())
                .toList();

        if (!toVerify.isEmpty()) {
            toVerify.forEach(p -> p.setGradeVerified(true));
            studentCoursePlanRepository.saveAll(toVerify);
        }

        return toStudentSummaryDto(student);
    }

    private AdvisorStudentSummaryDTO toStudentSummaryDto(User student) {
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);

        int gradedCredits = 0;
        double qualityPoints = 0.0;
        int earnedCredits = 0;
        long unverifiedCompletedCount = 0;
        for (StudentCoursePlan plan : plans) {
            if (plan.getCourse() == null) {
                continue;
            }
            int credits = plan.getCourse().getCredits() != null ? plan.getCourse().getCredits() : 0;
            if (plan.getStatus() == PlanCourseStatus.COMPLETED) {
                if (!plan.isGradeVerified()) {
                    unverifiedCompletedCount++;
                }
                Double pts = DegreeAuditService.resolveGradePoints(plan.getGrade());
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
        String classification = DegreeAuditService.classifyGpa(gpa, gradedCredits);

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
        dto.setAvatarUrl(student.getAvatarUrl());
        dto.setRegistrationNumber(student.getRegistrationNumber());
        dto.setProgram(student.getProgram());
        dto.setCurrentYear(student.getCurrentYear());
        dto.setCumulativeGpa(gpa);
        dto.setDegreeClassification(classification);
        if (student.getAcademicLevel() != null) {
            dto.setAcademicLevelLabel(student.getAcademicLevel().getDisplayLabel());
        } else if (student.getAcademicProgram() != null && student.getAcademicProgram().getLevel() != null) {
            dto.setAcademicLevelLabel(student.getAcademicProgram().getLevel().getDisplayLabel());
        }
        dto.setUnverifiedCompletedCount(unverifiedCompletedCount);
        dto.setEarnedCredits(earnedCredits);
        dto.setRequiredCredits(student.getRequiredCredits());

        CareerPath targetCareer = student.getTargetCareer();
        if (targetCareer != null) {
            Set<Long> plannedCourseIds = plans.stream()
                    .map(StudentCoursePlan::getCourse)
                    .filter(Objects::nonNull)
                    .map(Course::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            DegreeAuditService.CareerReadinessBreakdown readiness =
                    DegreeAuditService.computeCareerReadiness(targetCareer, plans);

            dto.setTargetCareerTitle(targetCareer.getTitle());
            dto.setCareerTitle(targetCareer.getTitle());
            dto.setCareerDemandLevel(targetCareer.getDemandLevel());
            dto.setCareerSalaryRange(targetCareer.getAverageSalaryRange());
            dto.setCareerDescription(targetCareer.getDescription());
            dto.setWeightedReadinessPercent(readiness.weightedReadinessPercent());
            dto.setProjectedReadinessPercent(readiness.projectedReadinessPercent());
            dto.setAcquiredSkills(readiness.acquiredSkills());
            dto.setInProgressSkills(readiness.inProgressSkills());
            dto.setMissingSkills(readiness.missingSkills());
            dto.setRecommendedCareerCourses(targetCareer.getRecommendedCourses().stream()
                    .sorted(Comparator.comparing(Course::getCode))
                    .map(c -> new CourseBadgeDTO(
                            c.getId(),
                            c.getCode(),
                            c.getTitle(),
                            c.getCredits(),
                            c.getCategory(),
                            plannedCourseIds.contains(c.getId())))
                    .toList());
        } else {
            dto.setTargetCareerTitle("Not Selected");
        }

        dto.setPlanStatus(student.getPlanStatus());
        dto.setPlanStatusLabel(student.getPlanStatus().getDisplayLabel());
        dto.setAdvisorFeedback(student.getAdvisorFeedback());
        dto.setAdvisorFeedbackAt(student.getAdvisorFeedbackAt());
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
        dto.setGradeVerified(plan.isGradeVerified());
        dto.setGpaPoints(plan.getStatus() == PlanCourseStatus.COMPLETED ? DegreeAuditService.resolveGradePoints(plan.getGrade()) : null);
        dto.setPrerequisiteCodes(course.getPrerequisites().stream().map(Course::getCode).sorted().toList());
        dto.setPrerequisites(course.getPrerequisites().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .map(p -> new CourseBadgeDTO(p.getId(), p.getCode(), p.getTitle(), p.getCredits(), p.getCategory(), false))
                .toList());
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
        dto.setAvatarUrl(advisor.getAvatarUrl());
        dto.setAssignedStudentCount(assignedCount);
        advisorProfileRepository.findByUser(advisor).ifPresent(profile -> {
            dto.setAcademicRank(profile.getAcademicRank());
            dto.setInstitutionStatus(profile.getInstitutionStatus());
            dto.setHighestQualification(profile.getHighestQualification());
            dto.setYearsOfExperience(profile.getYearsOfExperience());
            dto.setSpecialization(profile.getSpecialization());
            dto.setBioSummary(profile.getBioSummary());
            dto.setCvFileUrl(profile.getCvFileUrl());
            dto.setApprovalStatus(profile.getApprovalStatus());
        });
        return dto;
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getAdvisorProfileDto() {
        User advisor = resolveCurrentAdvisor();
        long assignedCount = userRepository.countByAssignedAdvisor_Id(advisor.getId());
        return toAdvisorUserDto(advisor, assignedCount);
    }

    public String updateAdvisorAvatar(MultipartFile avatarFile) {
        User advisor = resolveCurrentAdvisor();
        String avatarUrl = fileStorageService.storeAvatar(avatarFile);
        advisor.setAvatarUrl(avatarUrl);
        userRepository.save(advisor);
        return avatarUrl;
    }

    public UserResponseDTO updateAdvisorCredentials(
            String fullName,
            String department,
            String academicRank,
            String institutionStatus,
            String highestQualification,
            Integer yearsOfExperience,
            String specialization,
            String bioSummary,
            MultipartFile cvFile) {

        User advisor = resolveCurrentAdvisor();
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (academicRank == null || academicRank.isBlank()) {
            throw new IllegalArgumentException("Academic rank is required.");
        }
        if (institutionStatus == null || institutionStatus.isBlank()) {
            throw new IllegalArgumentException("Institution status is required.");
        }
        if (highestQualification == null || highestQualification.isBlank()) {
            throw new IllegalArgumentException("Highest qualification is required.");
        }

        advisor.setFullName(fullName.trim());
        advisor.setDepartment(department != null && !department.isBlank() ? department.trim() : null);
        userRepository.save(advisor);

        AdvisorProfile profile = advisorProfileRepository.findByUser(advisor).orElseGet(() -> {
            AdvisorProfile created = new AdvisorProfile();
            created.setUser(advisor);
            created.setApprovalStatus("APPROVED");
            return created;
        });

        profile.setAcademicRank(academicRank.trim());
        profile.setInstitutionStatus(institutionStatus.trim());
        profile.setHighestQualification(highestQualification.trim());
        profile.setYearsOfExperience(yearsOfExperience != null && yearsOfExperience >= 0 ? yearsOfExperience : 1);
        profile.setSpecialization(specialization != null && !specialization.isBlank() ? specialization.trim() : null);
        profile.setBioSummary(bioSummary != null && !bioSummary.isBlank() ? bioSummary.trim() : null);

        if (cvFile != null && !cvFile.isEmpty()) {
            profile.setCvFileUrl(fileStorageService.storeAdvisorCv(cvFile));
        }
        advisorProfileRepository.save(profile);

        return getAdvisorProfileDto();
    }

    @Transactional(readOnly = true)
    public List<ContactMethodDTO> getAdvisorContacts() {
        User advisor = resolveCurrentAdvisor();
        return contactMethodRepository.findByStudentOrderByTypeAsc(advisor).stream()
                .map(c -> toRawContactDto(c, null))
                .toList();
    }

    public ContactMethodDTO addOrUpdateAdvisorContact(ContactMethodDTO dto) {
        User advisor = resolveCurrentAdvisor();
        if (!dto.isConsentGiven()) {
            throw new IllegalArgumentException(
                    "Explicit opt-in consent is required to receive advising alerts.");
        }
        String normalizedValue = validateAndNormalizeContactValue(dto.getType(), dto.getValue());
        StudentContactMethod contact = contactMethodRepository
                .findByStudentAndTypeAndValueIgnoreCase(advisor, dto.getType(), normalizedValue)
                .orElseGet(StudentContactMethod::new);

        String otpCode = String.format("%06d", RANDOM.nextInt(1_000_000));
        contact.setStudent(advisor);
        contact.setType(dto.getType());
        contact.setValue(normalizedValue);
        contact.setVerified(false);
        contact.setActive(true);
        contact.setConsentGivenAt(LocalDateTime.now());
        contact.setOtpCode(otpCode);

        StudentContactMethod saved = contactMethodRepository.save(contact);
        log.info("Demo OTP generated for advisor [{}] channel [{} - {}]: {}",
                advisor.getEmail(), saved.getType(), saved.getValue(), otpCode);
        return toRawContactDto(saved, otpCode);
    }

    public ContactMethodDTO verifyAdvisorContactOtp(Long contactId, String code) {
        User advisor = resolveCurrentAdvisor();
        StudentContactMethod contact = findOwnedAdvisorContact(advisor, contactId);
        if (code == null || code.isBlank() || contact.getOtpCode() == null || !contact.getOtpCode().equals(code.trim())) {
            throw new IllegalArgumentException("Invalid verification code. Please check the OTP and try again.");
        }
        contact.setVerified(true);
        contact.setOtpCode(null);
        return toRawContactDto(contactMethodRepository.save(contact), null);
    }

    public ContactMethodDTO resendAdvisorContactOtp(Long contactId) {
        User advisor = resolveCurrentAdvisor();
        StudentContactMethod contact = findOwnedAdvisorContact(advisor, contactId);
        String otpCode = String.format("%06d", RANDOM.nextInt(1_000_000));
        contact.setVerified(false);
        contact.setOtpCode(otpCode);
        return toRawContactDto(contactMethodRepository.save(contact), otpCode);
    }

    public ContactMethodDTO toggleAdvisorContactActive(Long contactId) {
        User advisor = resolveCurrentAdvisor();
        StudentContactMethod contact = findOwnedAdvisorContact(advisor, contactId);
        contact.setActive(!contact.isActive());
        return toRawContactDto(contactMethodRepository.save(contact), null);
    }

    public void deleteAdvisorContact(Long contactId) {
        User advisor = resolveCurrentAdvisor();
        StudentContactMethod contact = findOwnedAdvisorContact(advisor, contactId);
        contactMethodRepository.delete(contact);
    }

    public void changeAdvisorPassword(String currentPassword, String newPassword, String confirmPassword) {
        User advisor = resolveCurrentAdvisor();
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, advisor.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters long.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("New password and confirmation password do not match.");
        }
        advisor.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(advisor);
    }

    private StudentContactMethod findOwnedAdvisorContact(User advisor, Long contactId) {
        return contactMethodRepository.findByIdAndStudent(contactId, advisor)
                .orElseThrow(() -> {
                    if (contactMethodRepository.existsById(contactId)) {
                        return new AccessDeniedException("You cannot access another advisor's contact methods.");
                    }
                    return new IllegalArgumentException("Contact method not found.");
                });
    }

    private String validateAndNormalizeContactValue(ContactType type, String rawValue) {
        if (type == null) {
            throw new IllegalArgumentException("Contact channel type is required.");
        }
        String trimmed = rawValue == null ? "" : rawValue.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Contact phone number or email is required.");
        }
        if (type == ContactType.EMAIL) {
            String normalizedEmail = trimmed.toLowerCase(Locale.ROOT);
            if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
                throw new IllegalArgumentException("Please enter a valid email address.");
            }
            return normalizedEmail;
        }
        String compactPhone = trimmed.replaceAll("[\\s()-]", "");
        if (!PHONE_PATTERN.matcher(compactPhone).matches()) {
            throw new IllegalArgumentException(
                    "Phone/WhatsApp numbers must use international format starting with + (e.g. +255712345678).");
        }
        return compactPhone;
    }

    private ContactMethodDTO toRawContactDto(StudentContactMethod contact, String demoOtpCode) {
        ContactMethodDTO dto = new ContactMethodDTO();
        dto.setId(contact.getId());
        dto.setType(contact.getType());
        dto.setTypeLabel(contact.getType().getDisplayLabel());
        dto.setValue(contact.getValue());
        dto.setVerified(contact.isVerified());
        dto.setActive(contact.isActive());
        dto.setConsentGiven(contact.getConsentGivenAt() != null);
        dto.setConsentGivenAt(contact.getConsentGivenAt());
        dto.setDemoOtpCode(demoOtpCode);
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
