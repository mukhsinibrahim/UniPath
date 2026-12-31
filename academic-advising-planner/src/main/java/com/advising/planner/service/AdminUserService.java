package com.advising.planner.service;

import com.advising.planner.dto.AdminDashboardStatsDTO;
import com.advising.planner.dto.AdvisorCreateDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.model.AdvisorProfile;
import com.advising.planner.model.ProgramRequestStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.ProgramRequestRepository;
import com.advising.planner.repository.SkillRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Admin-only service for dashboard metrics, advisor account creation,
 * advisor application approval/rejection, advisor deactivation/retirement, and student-advisor assignment.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class AdminUserService {

    private final UserRepository userRepository;
    private final AdvisorProfileRepository advisorProfileRepository;
    private final AcademicProgramRepository academicProgramRepository;
    private final ProgramRequestRepository programRequestRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final OpportunityRepository opportunityRepository;
    private final SkillRepository skillRepository;
    private final InAppNotificationChannel inAppNotificationChannel;
    private final EmailNotificationChannel emailNotificationChannel;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(
            UserRepository userRepository,
            AdvisorProfileRepository advisorProfileRepository,
            AcademicProgramRepository academicProgramRepository,
            ProgramRequestRepository programRequestRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            OpportunityRepository opportunityRepository,
            SkillRepository skillRepository,
            InAppNotificationChannel inAppNotificationChannel,
            EmailNotificationChannel emailNotificationChannel,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.advisorProfileRepository = advisorProfileRepository;
        this.academicProgramRepository = academicProgramRepository;
        this.programRequestRepository = programRequestRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.opportunityRepository = opportunityRepository;
        this.skillRepository = skillRepository;
        this.inAppNotificationChannel = inAppNotificationChannel;
        this.emailNotificationChannel = emailNotificationChannel;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AdminDashboardStatsDTO getDashboardStats() {
        AdminDashboardStatsDTO stats = new AdminDashboardStatsDTO(
                userRepository.countByRole(Role.STUDENT),
                userRepository.countByRole(Role.ADVISOR),
                courseRepository.count(),
                careerPathRepository.count(),
                opportunityRepository.count(),
                skillRepository.count(),
                userRepository.count()
        );
        stats.setActivePrograms(academicProgramRepository.countByActiveTrue());
        stats.setPendingProgramRequests(programRequestRepository.countByStatus(ProgramRequestStatus.PENDING));
        return stats;
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getUserByEmail(String email) {
        String normalized = normalizeEmail(email);
        User user = userRepository.findByEmail(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("User not found for email: " + normalized));
        return toDto(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> listAllUsers() {
        return userRepository.findAllByOrderByIdAsc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> listAdvisors() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.ADVISOR).stream()
                .filter(u -> !"PENDING_APPROVAL".equalsIgnoreCase(u.getAccountStatus())
                        && !"REJECTED".equalsIgnoreCase(u.getAccountStatus()))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> listActiveAdvisors() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.ADVISOR).stream()
                .filter(u -> u.isEnabled() && "ACTIVE".equalsIgnoreCase(u.getAccountStatus()))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> listPendingAdvisorApplications() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.ADVISOR).stream()
                .filter(u -> "PENDING_APPROVAL".equalsIgnoreCase(u.getAccountStatus())
                        || advisorProfileRepository.findByUser(u)
                                .map(p -> "PENDING".equalsIgnoreCase(p.getApprovalStatus()))
                                .orElse(false))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponseDTO> listStudents() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.STUDENT).stream()
                .map(this::toDto)
                .toList();
    }

    public UserResponseDTO createAdvisor(AdvisorCreateDTO dto) {
        String normalizedEmail = normalizeEmail(dto.getEmail());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with email '" + normalizedEmail + "' already exists.");
        }

        User advisor = new User();
        advisor.setFullName(dto.getFullName().trim());
        advisor.setEmail(normalizedEmail);
        advisor.setPassword(passwordEncoder.encode(dto.getTemporaryPassword()));
        // Enforce ROLE_ADVISOR on the server side
        advisor.setRole(Role.ADVISOR);
        advisor.setDepartment(dto.getDepartment().trim());
        advisor.setEnabled(true);
        advisor.setAccountStatus("ACTIVE");

        User saved = userRepository.save(advisor);

        AdvisorProfile profile = new AdvisorProfile(
                saved,
                "Lecturer",
                "Department of " + saved.getDepartment(),
                "MSc",
                1,
                null,
                null,
                null,
                "APPROVED"
        );
        advisorProfileRepository.save(profile);

        return toDto(saved);
    }

    public UserResponseDTO approveAdvisorApplication(Long advisorUserId) {
        User advisor = findAdvisorUser(advisorUserId);
        advisor.setEnabled(true);
        advisor.setAccountStatus("ACTIVE");
        User saved = userRepository.save(advisor);

        AdvisorProfile profile = advisorProfileRepository.findByUser(saved).orElse(null);
        if (profile != null) {
            profile.setApprovalStatus("APPROVED");
            advisorProfileRepository.save(profile);
        }

        String subject = "Advisor Application Approved";
        String body = "Welcome to EduPath, " + saved.getFullName()
                + "! Your Academic Advisor application has been approved by the Administrator. You may now sign in to your Advisor Workspace.";
        inAppNotificationChannel.dispatch(saved, subject, body, saved.getEmail(), "/advisor/dashboard");
        emailNotificationChannel.dispatch(saved, subject, body, saved.getEmail());

        return toDto(saved);
    }

    public UserResponseDTO rejectAdvisorApplication(Long advisorUserId) {
        User advisor = findAdvisorUser(advisorUserId);
        advisor.setEnabled(false);
        advisor.setAccountStatus("REJECTED");
        User saved = userRepository.save(advisor);

        AdvisorProfile profile = advisorProfileRepository.findByUser(saved).orElse(null);
        if (profile != null) {
            profile.setApprovalStatus("REJECTED");
            advisorProfileRepository.save(profile);
        }

        String subject = "Advisor Application Update";
        String body = "Hello " + saved.getFullName()
                + ", your Academic Advisor application was not approved at this time. Please contact the portal administrator for further details.";
        emailNotificationChannel.dispatch(saved, subject, body, saved.getEmail());

        return toDto(saved);
    }

    public UserResponseDTO deactivateAdvisor(Long advisorUserId, String status) {
        User advisor = findAdvisorUser(advisorUserId);
        String targetStatus = "RETIRED".equalsIgnoreCase(status) ? "RETIRED" : "DEACTIVATED";
        advisor.setEnabled(false);
        advisor.setAccountStatus(targetStatus);
        User saved = userRepository.save(advisor);
        return toDto(saved);
    }

    public UserResponseDTO reactivateAdvisor(Long advisorUserId) {
        User advisor = findAdvisorUser(advisorUserId);
        advisor.setEnabled(true);
        advisor.setAccountStatus("ACTIVE");
        User saved = userRepository.save(advisor);

        AdvisorProfile profile = advisorProfileRepository.findByUser(saved).orElse(null);
        if (profile != null && !"APPROVED".equalsIgnoreCase(profile.getApprovalStatus())) {
            profile.setApprovalStatus("APPROVED");
            advisorProfileRepository.save(profile);
        }
        return toDto(saved);
    }

    public UserResponseDTO assignAdvisor(Long studentId, Long advisorId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with ID: " + studentId));
        if (student.getRole() != Role.STUDENT) {
            throw new IllegalArgumentException("Selected user is not a student account.");
        }

        if (advisorId == null) {
            throw new IllegalArgumentException("Please select an advisor to assign.");
        }

        User advisor = userRepository.findById(advisorId)
                .orElseThrow(() -> new IllegalArgumentException("Advisor not found with ID: " + advisorId));
        if (advisor.getRole() != Role.ADVISOR) {
            throw new IllegalArgumentException("Selected user is not an advisor account.");
        }
        if (!advisor.isEnabled() || !"ACTIVE".equalsIgnoreCase(advisor.getAccountStatus())) {
            throw new IllegalArgumentException("Cannot assign a student to an inactive or pending advisor.");
        }

        student.setAssignedAdvisor(advisor);
        User saved = userRepository.save(student);
        return toDto(saved);
    }

    private User findAdvisorUser(Long advisorUserId) {
        if (advisorUserId == null) {
            throw new IllegalArgumentException("Advisor ID is required.");
        }
        User advisor = userRepository.findById(advisorUserId)
                .orElseThrow(() -> new IllegalArgumentException("Advisor not found with ID: " + advisorUserId));
        if (advisor.getRole() != Role.ADVISOR) {
            throw new IllegalArgumentException("Selected user is not an advisor account.");
        }
        return advisor;
    }

    private UserResponseDTO toDto(User user) {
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

        if (user.getRole() == Role.ADVISOR && user.getId() != null) {
            dto.setAssignedStudentCount(userRepository.countByAssignedAdvisor_Id(user.getId()));
            advisorProfileRepository.findByUser(user).ifPresent(profile -> {
                dto.setAcademicRank(profile.getAcademicRank());
                dto.setInstitutionStatus(profile.getInstitutionStatus());
                dto.setHighestQualification(profile.getHighestQualification());
                dto.setYearsOfExperience(profile.getYearsOfExperience());
                dto.setSpecialization(profile.getSpecialization());
                dto.setBioSummary(profile.getBioSummary());
                dto.setCvFileUrl(profile.getCvFileUrl());
                dto.setApprovalStatus(profile.getApprovalStatus());
            });
        }

        return dto;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
