package com.advising.planner.service;

import com.advising.planner.dto.AdminDashboardStatsDTO;
import com.advising.planner.dto.AdvisorCreateDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.OpportunityRepository;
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
 * Admin-only service for dashboard metrics, advisor account creation, and student-advisor assignment.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class AdminUserService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final OpportunityRepository opportunityRepository;
    private final SkillRepository skillRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(
            UserRepository userRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            OpportunityRepository opportunityRepository,
            SkillRepository skillRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.opportunityRepository = opportunityRepository;
        this.skillRepository = skillRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AdminDashboardStatsDTO getDashboardStats() {
        return new AdminDashboardStatsDTO(
                userRepository.countByRole(Role.STUDENT),
                userRepository.countByRole(Role.ADVISOR),
                courseRepository.count(),
                careerPathRepository.count(),
                opportunityRepository.count(),
                skillRepository.count(),
                userRepository.count()
        );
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

        User saved = userRepository.save(advisor);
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

        student.setAssignedAdvisor(advisor);
        User saved = userRepository.save(student);
        return toDto(saved);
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

        if (user.getAssignedAdvisor() != null) {
            dto.setAssignedAdvisorId(user.getAssignedAdvisor().getId());
            dto.setAssignedAdvisorName(user.getAssignedAdvisor().getFullName());
        }

        if (user.getRole() == Role.ADVISOR && user.getId() != null) {
            dto.setAssignedStudentCount(userRepository.countByAssignedAdvisor_Id(user.getId()));
        }

        return dto;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
