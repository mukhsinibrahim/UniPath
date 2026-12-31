package com.advising.planner;

import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class Milestone1IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void publicRoutesAndStaticAssetsAreAccessible() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Academic Advising Portal")))
                .andExpect(content().string(containsString("Sign In")))
                .andExpect(content().string(containsString("Demo Portal Accounts")))
                .andExpect(content().string(containsString("class=\"login-art\"")))
                .andExpect(content().string(containsString("class=\"safari-footer\"")))
                .andExpect(content().string(containsString("preload-transitions")))
                .andExpect(content().string(containsString("localStorage.getItem('edupath-theme')")))
                .andExpect(content().string(containsString("ui-state.js")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("You have been signed out safely."))));

        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("Student Account Registration")));

        mockMvc.perform(get("/css/style.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("--ocean-600: #006bb6")));
    }

    @Test
    void unauthenticatedDashboardAccessRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void loginRedirectsEachRoleToExpectedDashboard() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "student@portal.edu")
                        .param("password", "student123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/dashboard"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "advisor@portal.edu")
                        .param("password", "advisor123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/dashboard"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "admin@portal.edu")
                        .param("password", "admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentDashboardRendersAndBlocksOtherRoles() throws Exception {
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/dashboard"))
                .andExpect(content().string(containsString("Alex Rivera")))
                .andExpect(content().string(containsString("CS-2026-001")))
                .andExpect(content().string(containsString("Awaiting Your Action")));

        mockMvc.perform(get("/advisor/dashboard"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorDashboardRendersAndBlocksOtherRoles() throws Exception {
        mockMvc.perform(get("/advisor/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("advisor/dashboard"))
                .andExpect(content().string(containsString("Dr. Sarah Jenkins")))
                .andExpect(content().string(containsString("Computer Science")));

        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void adminDashboardRendersAndBlocksOtherRoles() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(content().string(containsString("Portal Administrator")))
                .andExpect(content().string(containsString("Users &amp; Advisors Directory")));

        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/advisor/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentRegistrationAlwaysAssignsStudentRoleAndValidatesInput() throws Exception {
        String newEmail = "new.student@portal.edu";

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Jordan Taylor")
                        .param("email", newEmail)
                        .param("registrationNumber", "CS-2026-099")
                        .param("program", "BSc Computer Science")
                        .param("currentYear", "1")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123")
                        .param("role", "ADMIN")) // Attempted role tampering must be ignored
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User created = userRepository.findByEmail(newEmail).orElseThrow();
        assertThat(created.getRole()).isEqualTo(Role.STUDENT);
        assertThat(created.getRegistrationNumber()).isEqualTo("CS-2026-099");

        // Duplicate email rejected
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Duplicate Student")
                        .param("email", newEmail)
                        .param("registrationNumber", "CS-2026-100")
                        .param("program", "BSc Computer Science")
                        .param("currentYear", "2")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationDto", "email"));

        // Password mismatch rejected
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Mismatch Student")
                        .param("email", "mismatch@portal.edu")
                        .param("registrationNumber", "CS-2026-101")
                        .param("program", "BSc Software Engineering")
                        .param("currentYear", "3")
                        .param("password", "secret123")
                        .param("confirmPassword", "different123"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationDto", "confirmPassword"));
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void logoutRedirectsToCleanLoginPage() throws Exception {
        mockMvc.perform(post("/logout").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
