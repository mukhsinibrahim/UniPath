package com.advising.planner.service;

import com.advising.planner.dto.AdvisorRegistrationDto;
import com.advising.planner.dto.StudentRegistrationDto;
import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.AdvisorProfile;
import com.advising.planner.model.ProgramRequest;
import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.ProgramRequestRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;

/**
 * Service handling student and advisor self-registration and user account queries.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final AcademicProgramRepository academicProgramRepository;
    private final AdvisorProfileRepository advisorProfileRepository;
    private final ProgramRequestRepository programRequestRepository;
    private final InAppNotificationChannel inAppNotificationChannel;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            AcademicProgramRepository academicProgramRepository,
            AdvisorProfileRepository advisorProfileRepository,
            ProgramRequestRepository programRequestRepository,
            InAppNotificationChannel inAppNotificationChannel,
            FileStorageService fileStorageService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.academicProgramRepository = academicProgramRepository;
        this.advisorProfileRepository = advisorProfileRepository;
        this.programRequestRepository = programRequestRepository;
        this.inAppNotificationChannel = inAppNotificationChannel;
        this.fileStorageService = fileStorageService;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean existsByEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return userRepository.existsByEmail(normalizeEmail(email));
    }

    @Transactional
    public User registerStudent(StudentRegistrationDto dto) {
        String normalizedEmail = normalizeEmail(dto.getEmail());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (dto.getPassword() == null || !dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }

        AcademicProgram programEntity = null;
        String requestedProgramName = null;
        String requestedQualificationLevel = null;
        String requestedDepartment = null;
        boolean createPendingRequest = false;

        Long selectedProgramId = dto.resolveSelectedProgramId();
        if (selectedProgramId != null) {
            programEntity = academicProgramRepository.findById(selectedProgramId)
                    .orElseThrow(() -> new IllegalArgumentException("Selected academic program was not found."));
            if (!programEntity.isActive()) {
                throw new IllegalArgumentException("Selected academic program is archived and no longer accepting new registrations.");
            }
        } else if (dto.getRequestedProgramName() != null && !dto.getRequestedProgramName().isBlank()) {
            requestedProgramName = dto.getRequestedProgramName().trim();
            if (requestedProgramName.length() < 3 || requestedProgramName.length() > 120) {
                throw new IllegalArgumentException("Requested program name must be between 3 and 120 characters.");
            }
            requestedQualificationLevel = (dto.getRequestedQualificationLevel() != null && !dto.getRequestedQualificationLevel().isBlank())
                    ? dto.getRequestedQualificationLevel().trim()
                    : AcademicLevel.BACHELOR_DEGREE.getDisplayLabel();
            requestedDepartment = (dto.getRequestedDepartment() != null && !dto.getRequestedDepartment().isBlank())
                    ? dto.getRequestedDepartment().trim()
                    : null;

            // Smart Duplicate Guard: match existing active program case-insensitively by name or code
            String lookupName = requestedProgramName;
            programEntity = academicProgramRepository.findByNameIgnoreCaseAndActiveTrue(lookupName)
                    .or(() -> academicProgramRepository.findByCodeIgnoreCaseAndActiveTrue(lookupName))
                    .orElse(null);

            if (programEntity == null) {
                createPendingRequest = true;
            }
        } else if (dto.getProgram() != null && !dto.getProgram().isBlank()) {
            String trimmedProgram = dto.getProgram().trim();
            programEntity = academicProgramRepository.findByNameIgnoreCaseAndActiveTrue(trimmedProgram)
                    .or(() -> academicProgramRepository.findByCodeIgnoreCaseAndActiveTrue(trimmedProgram))
                    .orElse(null);
        } else {
            throw new IllegalArgumentException("Academic program is required.");
        }

        AcademicLevel resolvedLevel;
        if (dto.getAcademicLevel() != null) {
            resolvedLevel = dto.getAcademicLevel();
        } else if (programEntity != null && programEntity.getLevel() != null) {
            resolvedLevel = programEntity.getLevel();
        } else if (requestedQualificationLevel != null) {
            resolvedLevel = AcademicProgramService.parseAcademicLevel(requestedQualificationLevel);
        } else {
            resolvedLevel = AcademicLevel.BACHELOR_DEGREE;
        }

        String resolvedProgramName;
        if (programEntity != null) {
            resolvedProgramName = programEntity.getName();
        } else if (createPendingRequest) {
            resolvedProgramName = null;
        } else {
            resolvedProgramName = dto.getProgram().trim();
        }

        int requiredCredits = programEntity != null && programEntity.getRequiredCredits() != null
                ? programEntity.getRequiredCredits()
                : resolvedLevel.getDefaultRequiredCredits();

        User student = new User();
        student.setFullName(dto.getFullName().trim());
        student.setEmail(normalizedEmail);
        student.setPassword(passwordEncoder.encode(dto.getPassword()));
        // Enforce student-only registration at the service boundary
        student.setRole(Role.STUDENT);
        student.setRegistrationNumber(dto.getRegistrationNumber().trim());
        student.setAcademicProgram(programEntity);
        student.setProgram(resolvedProgramName);
        student.setAcademicLevel(resolvedLevel);
        student.setCurrentYear(dto.getCurrentYear());
        student.setPlanStatus(AcademicPlanStatus.DRAFT);
        student.setRequiredCredits(requiredCredits);
        student.setEnabled(true);
        student.setAccountStatus("ACTIVE");

        User savedStudent = userRepository.save(student);

        if (createPendingRequest) {
            ProgramRequest request = new ProgramRequest(
                    requestedProgramName,
                    requestedQualificationLevel,
                    requestedDepartment,
                    savedStudent
            );
            programRequestRepository.save(request);

            List<User> activeAdmins = userRepository.findByRoleAndEnabledTrueAndAccountStatusIgnoreCase(Role.ADMIN, "ACTIVE");
            String title = "New Unlisted Program Request";
            String body = savedStudent.getFullName() + " (" + savedStudent.getEmail()
                    + ") requested unlisted program '" + requestedProgramName
                    + "' (" + requestedQualificationLevel + "). Review and create, map, or dismiss it.";
            for (User admin : activeAdmins) {
                inAppNotificationChannel.dispatch(admin, title, body, admin.getEmail(), "/admin/programs");
            }
        }

        return savedStudent;
    }

    /**
     * Registers an Academic Advisor application in PENDING_APPROVAL state with a strictly validated PDF CV.
     */
    @Transactional
    public User registerAdvisor(AdvisorRegistrationDto dto, MultipartFile cvFile) {
        String normalizedEmail = normalizeEmail(dto.getEmail());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (dto.getPassword() == null || !dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match.");
        }

        String cvUrl = fileStorageService.storeAdvisorCv(cvFile);

        User advisor = new User();
        advisor.setFullName(dto.getFullName().trim());
        advisor.setEmail(normalizedEmail);
        advisor.setPassword(passwordEncoder.encode(dto.getPassword()));
        advisor.setRole(Role.ADVISOR);
        advisor.setDepartment(dto.getDepartment().trim());
        advisor.setEnabled(false);
        advisor.setAccountStatus("PENDING_APPROVAL");

        User savedUser = userRepository.save(advisor);

        AdvisorProfile profile = new AdvisorProfile(
                savedUser,
                dto.getAcademicRank().trim(),
                dto.getInstitutionStatus().trim(),
                dto.getHighestQualification().trim(),
                dto.getYearsOfExperience() != null ? dto.getYearsOfExperience() : 1,
                dto.getSpecialization() != null && !dto.getSpecialization().isBlank() ? dto.getSpecialization().trim() : null,
                dto.getBioSummary() != null && !dto.getBioSummary().isBlank() ? dto.getBioSummary().trim() : null,
                cvUrl,
                "PENDING"
        );
        advisorProfileRepository.save(profile);

        return savedUser;
    }

    public User getByEmail(String email) {
        String normalized = normalizeEmail(email);
        return userRepository.findByEmail(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("User not found for email: " + normalized));
    }

    public long countByRole(Role role) {
        return userRepository.countByRole(role);
    }

    public List<User> findAllUsers() {
        return userRepository.findAllByOrderByIdAsc();
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
