package com.advising.planner;

import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.Opportunity;
import com.advising.planner.model.OpportunityType;
import com.advising.planner.model.Role;
import com.advising.planner.model.Skill;
import com.advising.planner.model.User;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.SkillRepository;
import com.advising.planner.repository.UserRepository;
import com.advising.planner.service.AdminUserService;
import com.advising.planner.service.CourseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class Milestone2IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CareerPathRepository careerPathRepository;

    @Autowired
    private OpportunityRepository opportunityRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseService courseService;

    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void dataSeederSeedsAcademicAndCareerCatalog() {
        assertThat(skillRepository.count()).isGreaterThanOrEqualTo(8);
        assertThat(courseRepository.count()).isGreaterThanOrEqualTo(6);
        assertThat(careerPathRepository.count()).isGreaterThanOrEqualTo(3);
        assertThat(opportunityRepository.count()).isGreaterThanOrEqualTo(3);

        Course cs201 = courseRepository.findByCodeIgnoreCase("CS201").orElseThrow();
        assertThat(cs201.getTitle()).contains("Data Structures");
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentCannotAccessAdminRoutesOrServices() throws Exception {
        assertThatThrownBy(() -> courseService.getAllCourses(null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> adminUserService.listAdvisors())
                .isInstanceOf(AccessDeniedException.class);

        mockMvc.perform(get("/admin/courses")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/careers")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/opportunities")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorCannotAccessAdminRoutesOrServices() throws Exception {
        assertThatThrownBy(() -> adminUserService.getDashboardStats())
                .isInstanceOf(AccessDeniedException.class);

        mockMvc.perform(get("/admin/courses")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void adminPagesRenderSeededData() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(content().string(containsString("Total Courses")))
                .andExpect(content().string(containsString("Active Career Paths")));

        mockMvc.perform(get("/admin/courses"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/courses"))
                .andExpect(content().string(containsString("CS201")))
                .andExpect(content().string(containsString("Data Structures and Algorithms")));

        mockMvc.perform(get("/admin/careers"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/careers"))
                .andExpect(content().string(containsString("Backend Software Engineer")))
                .andExpect(content().string(containsString("Cybersecurity Specialist")));

        mockMvc.perform(get("/admin/opportunities"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/opportunities"))
                .andExpect(content().string(containsString("Backend Software Engineering Intern")));

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users"))
                .andExpect(content().string(containsString("Dr. Sarah Jenkins")))
                .andExpect(content().string(containsString("Alex Rivera")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void courseCrudAndPrerequisiteValidationWork() throws Exception {
        Course cs101 = courseRepository.findByCodeIgnoreCase("CS101").orElseThrow();
        Skill java = skillRepository.findByNameIgnoreCase("Java").orElseThrow();

        // Create new course
        mockMvc.perform(post("/admin/courses")
                        .with(csrf())
                        .param("code", "CS410")
                        .param("title", "Distributed Cloud Systems")
                        .param("description", "Microservices and fault-tolerant systems.")
                        .param("credits", "4")
                        .param("semesterOffered", "Semester 2")
                        .param("category", "Elective")
                        .param("prerequisiteIds", cs101.getId().toString())
                        .param("skillIds", java.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses"))
                .andExpect(flash().attributeExists("successMessage"));

        Course created = courseRepository.findByCodeIgnoreCase("CS410").orElseThrow();
        assertThat(created.getPrerequisites()).extracting(Course::getCode).containsExactly("CS101");
        assertThat(created.getSkills()).extracting(Skill::getName).containsExactly("Java");

        // Duplicate course code rejected
        mockMvc.perform(post("/admin/courses")
                        .with(csrf())
                        .param("code", "cs410")
                        .param("title", "Duplicate Course")
                        .param("credits", "3")
                        .param("semesterOffered", "Semester 1")
                        .param("category", "Core"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/courses"))
                .andExpect(model().attribute("showCourseModal", true))
                .andExpect(model().attributeExists("errorMessage"));

        // Self-prerequisite rejected on update
        mockMvc.perform(post("/admin/courses/" + created.getId())
                        .with(csrf())
                        .param("code", "CS410")
                        .param("title", "Distributed Cloud Systems")
                        .param("credits", "4")
                        .param("semesterOffered", "Semester 2")
                        .param("category", "Elective")
                        .param("prerequisiteIds", created.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/courses"))
                .andExpect(model().attributeExists("errorMessage"));

        // Cannot delete CS101 while it is a prerequisite for other courses
        mockMvc.perform(post("/admin/courses/" + cs101.getId() + "/delete")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses"))
                .andExpect(flash().attributeExists("errorMessage"));

        // Delete CS410 cleanly
        mockMvc.perform(post("/admin/courses/" + created.getId() + "/delete")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses"))
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(courseRepository.findByCodeIgnoreCase("CS410")).isEmpty();
    }

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void skillCreateAndSafeDeleteWork() throws Exception {
        Skill inUseSkill = skillRepository.findByNameIgnoreCase("Java").orElseThrow();

        // Deleting a skill in use must fail safely with error flash message
        mockMvc.perform(post("/admin/skills/" + inUseSkill.getId() + "/delete")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses?skills=true"))
                .andExpect(flash().attributeExists("errorMessage"));
        assertThat(skillRepository.findById(inUseSkill.getId())).isPresent();

        // Create unused skill
        mockMvc.perform(post("/admin/skills")
                        .with(csrf())
                        .param("name", "Docker")
                        .param("category", "Technical"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses?skills=true"))
                .andExpect(flash().attributeExists("successMessage"));

        Skill docker = skillRepository.findByNameIgnoreCase("Docker").orElseThrow();

        // Delete unused skill succeeds
        mockMvc.perform(post("/admin/skills/" + docker.getId() + "/delete")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses?skills=true"))
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(skillRepository.findByNameIgnoreCase("Docker")).isEmpty();
    }

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void careerPathAndOpportunityCrudWork() throws Exception {
        Skill java = skillRepository.findByNameIgnoreCase("Java").orElseThrow();
        Course cs301 = courseRepository.findByCodeIgnoreCase("CS301").orElseThrow();

        // Create Career Path
        mockMvc.perform(post("/admin/careers")
                        .with(csrf())
                        .param("title", "Cloud Platform Architect")
                        .param("description", "Designs distributed cloud systems and deployment pipelines.")
                        .param("averageSalaryRange", "$95,000 - $140,000 / yr")
                        .param("demandLevel", "High")
                        .param("requiredSkillIds", java.getId().toString())
                        .param("recommendedCourseIds", cs301.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/careers"))
                .andExpect(flash().attributeExists("successMessage"));

        CareerPath createdCareer = careerPathRepository.findAllByOrderByTitleAsc().stream()
                .filter(c -> c.getTitle().equals("Cloud Platform Architect"))
                .findFirst()
                .orElseThrow();
        assertThat(createdCareer.getRequiredSkills()).extracting(Skill::getName).containsExactly("Java");
        assertThat(createdCareer.getRecommendedCourses()).extracting(Course::getCode).containsExactly("CS301");

        // Create Opportunity
        mockMvc.perform(post("/admin/opportunities")
                        .with(csrf())
                        .param("title", "Cloud Architecture Capstone")
                        .param("organization", "EduPath Innovation Lab")
                        .param("type", OpportunityType.PROJECT.name())
                        .param("location", "Remote")
                        .param("deadline", "2027-06-15")
                        .param("description", "Build a cloud-native academic advising microservice.")
                        .param("applicationUrl", "https://portal.edu/projects/cloud")
                        .param("requiredSkillIds", java.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/opportunities"))
                .andExpect(flash().attributeExists("successMessage"));

        Opportunity createdOpp = opportunityRepository.findAllByOrderByDeadlineAscTitleAsc().stream()
                .filter(o -> o.getTitle().equals("Cloud Architecture Capstone"))
                .findFirst()
                .orElseThrow();
        assertThat(createdOpp.getType()).isEqualTo(OpportunityType.PROJECT);
        assertThat(createdOpp.getRequiredSkills()).extracting(Skill::getName).containsExactly("Java");
    }

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void advisorCreationAndStudentAssignmentWork() throws Exception {
        String advisorEmail = "dr.vance@portal.edu";

        // Create advisor (role must be hardcoded to ADVISOR, password BCrypt-encoded)
        mockMvc.perform(post("/admin/users/advisors")
                        .with(csrf())
                        .param("fullName", "Dr. Marcus Vance")
                        .param("email", advisorEmail)
                        .param("department", "Software Engineering")
                        .param("temporaryPassword", "TempPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?tab=advisors"))
                .andExpect(flash().attributeExists("successMessage"));

        User advisor = userRepository.findByEmail(advisorEmail).orElseThrow();
        assertThat(advisor.getRole()).isEqualTo(Role.ADVISOR);
        assertThat(advisor.getDepartment()).isEqualTo("Software Engineering");
        assertThat(passwordEncoder.matches("TempPass123", advisor.getPassword())).isTrue();

        // Duplicate advisor email rejected
        mockMvc.perform(post("/admin/users/advisors")
                        .with(csrf())
                        .param("fullName", "Duplicate Advisor")
                        .param("email", advisorEmail)
                        .param("department", "CS")
                        .param("temporaryPassword", "TempPass123"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users"))
                .andExpect(model().attribute("showAdvisorModal", true))
                .andExpect(model().attributeExists("errorMessage"));

        // Assign student@portal.edu to the newly created advisor
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        mockMvc.perform(post("/admin/users/students/" + student.getId() + "/assign-advisor")
                        .with(csrf())
                        .param("advisorId", advisor.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?tab=students"))
                .andExpect(flash().attributeExists("successMessage"));

        User updatedStudent = userRepository.findById(student.getId()).orElseThrow();
        assertThat(updatedStudent.getAssignedAdvisor()).isNotNull();
        assertThat(updatedStudent.getAssignedAdvisor().getId()).isEqualTo(advisor.getId());
    }
}
