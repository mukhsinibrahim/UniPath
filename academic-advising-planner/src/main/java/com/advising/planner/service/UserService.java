package com.advising.planner.service;

import com.advising.planner.dto.AdvisorRegistrationDto;
import com.advising.planner.dto.StudentRegistrationDto;
import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.AdvisorProfile;
import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.AdvisorProfileRepository;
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
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            AcademicProgramRepository academicProgramRepository,
            AdvisorProfileRepository advisorProfileRepository,
            FileStorageService fileStorageService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.academicProgramRepository = academicProgramRepository;
        this.advisorProfileRepository = advisorProfileRepository;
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
        if (dto.getAcademicProgramId() != null) {
            programEntity = academicProgramRepository.findById(dto.getAcademicProgramId())
                    .orElseThrow(() -> new IllegalArgumentException("Selected academic program was not found."));
        } else if (dto.getProgram() != null && !dto.getProgram().isBlank()) {
            String trimmedProgram = dto.getProgram().trim();
            programEntity = academicProgramRepository.findByNameIgnoreCase(trimmedProgram)
                    .or(() -> academicProgramRepository.findByCodeIgnoreCase(trimmedProgram))
                    .orElse(null);
        } else {
            throw new IllegalArgumentException("Academic program is required.");
        }

        AcademicLevel resolvedLevel = dto.getAcademicLevel() != null
                ? dto.getAcademicLevel()
                : (programEntity != null ? programEntity.getLevel() : AcademicLevel.BACHELOR_DEGREE);

        String resolvedProgramName = programEntity != null
                ? programEntity.getName()
                : dto.getProgram().trim();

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

        return userRepository.save(student);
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
