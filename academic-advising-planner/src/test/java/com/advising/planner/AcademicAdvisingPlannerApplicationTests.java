package com.advising.planner;

import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AcademicAdvisingPlannerApplicationTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdvisorProfileRepository advisorProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @Transactional
    void contextLoadsAndSeedsDemoAccounts() {
        User admin = userRepository.findByEmail("admin@portal.edu").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(passwordEncoder.matches("admin123", admin.getPassword())).isTrue();

        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();
        assertThat(advisor.getRole()).isEqualTo(Role.ADVISOR);
        assertThat(advisor.getDepartment()).isEqualTo("Computer Science");
        assertThat(passwordEncoder.matches("advisor123", advisor.getPassword())).isTrue();
        assertThat(advisorProfileRepository.findByUser(advisor)).isPresent();

        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(student.getRole()).isEqualTo(Role.STUDENT);
        assertThat(student.getRegistrationNumber()).isEqualTo("CS-2026-001");
        assertThat(student.getProgram()).isEqualTo("BSc in Computer Science");
        assertThat(student.getAcademicProgram()).isNotNull();
        assertThat(student.getAcademicProgram().getCode()).isEqualTo("BCS");
        assertThat(student.getCurrentYear()).isEqualTo(2);
        assertThat(passwordEncoder.matches("student123", student.getPassword())).isTrue();
    }
}
