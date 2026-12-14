package com.advising.planner.service;

import com.advising.planner.dto.StudentRegistrationDto;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Service handling student registration and user account queries.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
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

        User student = new User();
        student.setFullName(dto.getFullName().trim());
        student.setEmail(normalizedEmail);
        student.setPassword(passwordEncoder.encode(dto.getPassword()));
        // Enforce student-only registration at the service boundary
        student.setRole(Role.STUDENT);
        student.setRegistrationNumber(dto.getRegistrationNumber().trim());
        student.setProgram(dto.getProgram().trim());
        student.setCurrentYear(dto.getCurrentYear());
        student.setPlanStatus(AcademicPlanStatus.DRAFT);
        student.setRequiredCredits(120);

        return userRepository.save(student);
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
