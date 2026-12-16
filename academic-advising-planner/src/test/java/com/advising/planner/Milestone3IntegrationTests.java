package com.advising.planner;

import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import com.advising.planner.service.DegreeAuditService;
import com.advising.planner.service.StudentContactService;
import com.advising.planner.service.StudentPlannerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class Milestone3IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CareerPathRepository careerPathRepository;

    @Autowired
    private AcademicProgramRepository academicProgramRepository;

    @Autowired
    private StudentCoursePlanRepository studentCoursePlanRepository;

    @Autowired
    private StudentContactMethodRepository studentContactMethodRepository;

    @Autowired
    private DegreeAuditService degreeAuditService;

    @Autowired
    private StudentPlannerService studentPlannerService;

    @Autowired
    private StudentContactService studentContactService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @Transactional
    void dataSeederPopulatesDefaultStudentPlanCareerAndEmailContact() {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(student.getTargetCareer()).isNotNull();
        assertThat(student.getTargetCareer().getTitle()).isEqualTo("Backend Software Engineer");
        assertThat(student.getPlanStatus()).isEqualTo(AcademicPlanStatus.DRAFT);
        assertThat(student.getRequiredCredits()).isEqualTo(360);

        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student);
        assertThat(plans).hasSize(4);
        assertThat(plans).extracting(p -> p.getCourse().getCode())
                .containsExactly("CS101", "CS205", "CS201", "CS210");

        List<StudentContactMethod> contacts = studentContactMethodRepository.findByStudentOrderByTypeAsc(student);
        assertThat(contacts).hasSize(1);
        assertThat(contacts.get(0).getType()).isEqualTo(ContactType.EMAIL);
        assertThat(contacts.get(0).isVerified()).isTrue();
    }

    @Test
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void adminCannotAccessStudentRoutesOrServices() throws Exception {
        assertThatThrownBy(() -> degreeAuditService.getStudentDashboard())
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> studentPlannerService.getPlanCourses())
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> studentContactService.getContactMethods())
                .isInstanceOf(AccessDeniedException.class);

        mockMvc.perform(get("/student/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/student/planner")).andExpect(status().isForbidden());
        mockMvc.perform(get("/student/profile")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/progress")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/student/what-if")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorCannotAccessStudentRoutesOrServices() throws Exception {
        assertThatThrownBy(() -> degreeAuditService.getProgressChartData())
                .isInstanceOf(AccessDeniedException.class);

        mockMvc.perform(get("/student/planner")).andExpect(status().isForbidden());
        mockMvc.perform(get("/student/profile")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/progress")).andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    @WithMockUser(username = "other.student@portal.edu", roles = "STUDENT")
    void studentOwnershipChecksBlockCrossStudentModification() {
        User otherStudent = new User(
                "Other Student",
                "other.student@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.STUDENT
        );
        otherStudent.setRegistrationNumber("CS-2026-888");
        otherStudent.setProgram("BSc Computer Science");
        otherStudent.setCurrentYear(1);
        userRepository.save(otherStudent);

        User alex = userRepository.findByEmail("student@portal.edu").orElseThrow();
        StudentCoursePlan alexPlan = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(alex).get(0);
        StudentContactMethod alexContact = studentContactMethodRepository.findByStudentOrderByTypeAsc(alex).get(0);

        assertThatThrownBy(() -> studentPlannerService.removeCourseFromPlan(alexPlan.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> studentContactService.toggleActive(alexContact.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> studentContactService.deleteContactMethod(alexContact.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> studentContactService.verifyOtp(alex, alexContact.getId(), "123456"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentDashboardAndProgressApiReturnComputedMetrics() throws Exception {
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/dashboard"))
                .andExpect(content().string(containsString("Alex Rivera")))
                .andExpect(content().string(containsString("CS-2026-001")))
                .andExpect(content().string(containsString("4.50")))
                .andExpect(content().string(containsString("First Class")))
                .andExpect(content().string(containsString("Backend Software Engineer")))
                .andExpect(content().string(containsString("Spring Boot")));

        mockMvc.perform(get("/api/student/progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.earnedCredits").value(6))
                .andExpect(jsonPath("$.inProgressCredits").value(4))
                .andExpect(jsonPath("$.plannedCredits").value(3))
                .andExpect(jsonPath("$.remainingCredits").value(347))
                .andExpect(jsonPath("$.skillMatchPercentage").value(63))
                .andExpect(jsonPath("$.projectedReadinessPercent").value(75))
                .andExpect(jsonPath("$.missingSkills", hasItem("Spring Boot")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void plannerValidatesPrerequisitesDuplicatesAndPlanSubmissionStatus() throws Exception {
        Course cs301 = courseRepository.findByCodeIgnoreCase("CS301").orElseThrow();
        Course cs101 = courseRepository.findByCodeIgnoreCase("CS101").orElseThrow();

        // CS301 requires CS201 (which is in Semester 3 IN_PROGRESS) and CS205 (COMPLETED).
        // Adding CS301 to Semester 3 must fail because CS201 is not completed and not in semester < 3.
        mockMvc.perform(post("/student/planner/courses")
                        .with(csrf())
                        .param("courseId", cs301.getId().toString())
                        .param("semesterNumber", "3")
                        .param("status", PlanCourseStatus.PLANNED.name()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("prereqErrorMessage"));

        // Adding CS301 to Semester 4 must succeed
        mockMvc.perform(post("/student/planner/courses")
                        .with(csrf())
                        .param("courseId", cs301.getId().toString())
                        .param("semesterNumber", "4")
                        .param("status", PlanCourseStatus.PLANNED.name()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("successMessage"));

        // Duplicate course CS101 rejected
        mockMvc.perform(post("/student/planner/courses")
                        .with(csrf())
                        .param("courseId", cs101.getId().toString())
                        .param("semesterNumber", "5")
                        .param("status", PlanCourseStatus.PLANNED.name()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("errorMessage"));

        // Submit plan sets PENDING_APPROVAL
        mockMvc.perform(post("/student/planner/submit")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("successMessage"));

        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(student.getPlanStatus()).isEqualTo(AcademicPlanStatus.PENDING_APPROVAL);

        // Simulate advisor approval, then remove CS301 -> planStatus must reset to DRAFT
        student.setPlanStatus(AcademicPlanStatus.APPROVED);
        userRepository.save(student);

        StudentCoursePlan cs301Plan = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student)
                .stream()
                .filter(p -> p.getCourse().getCode().equals("CS301"))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/student/planner/courses/" + cs301Plan.getId() + "/remove")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("successMessage"));

        User updatedStudent = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(updatedStudent.getPlanStatus()).isEqualTo(AcademicPlanStatus.DRAFT);
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void whatIfSimulatorIsReadOnlyAndComputesReadinessAndPrerequisiteWarnings() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        long planCountBefore = studentCoursePlanRepository.countByStudent(student);

        CareerPath backendCareer = careerPathRepository.findByTitleIgnoreCase("Backend Software Engineer").orElseThrow();
        Course cs301 = courseRepository.findByCodeIgnoreCase("CS301").orElseThrow();

        String payload = "{\"simulatedCareerId\":" + backendCareer.getId()
                + ",\"extraCourseIds\":[" + cs301.getId() + "]}";

        mockMvc.perform(post("/api/student/what-if")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulatedCareerTitle").value("Backend Software Engineer"))
                .andExpect(jsonPath("$.currentSkillReadinessPercent").value(63))
                .andExpect(jsonPath("$.simulatedSkillReadinessPercent").value(88))
                .andExpect(jsonPath("$.readinessDeltaPercent").value(25))
                .andExpect(jsonPath("$.addedCredits").value(4))
                .andExpect(jsonPath("$.missingSkills").isEmpty())
                .andExpect(jsonPath("$.prerequisiteWarnings").isEmpty());

        long planCountAfter = studentCoursePlanRepository.countByStudent(student);
        assertThat(planCountAfter).isEqualTo(planCountBefore);
    }

    @Test
    @Transactional
    @WithMockUser(username = "fresh.student@portal.edu", roles = "STUDENT")
    void whatIfSimulatorReportsPrerequisiteWarningsForMissingPrereqs() throws Exception {
        User fresh = new User(
                "Fresh Student",
                "fresh.student@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.STUDENT
        );
        fresh.setRegistrationNumber("CS-2026-999");
        fresh.setProgram("BSc Computer Science");
        fresh.setCurrentYear(1);
        userRepository.save(fresh);

        CareerPath backendCareer = careerPathRepository.findByTitleIgnoreCase("Backend Software Engineer").orElseThrow();
        Course cs301 = courseRepository.findByCodeIgnoreCase("CS301").orElseThrow();

        String payload = "{\"simulatedCareerId\":" + backendCareer.getId()
                + ",\"extraCourseIds\":[" + cs301.getId() + "]}";

        mockMvc.perform(post("/api/student/what-if")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prerequisiteWarnings[0]", containsString("CS301")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void contactPreferencesOtpFlowAndPasswordChangeWork() throws Exception {
        // Missing consent rejected
        mockMvc.perform(post("/student/profile/contacts")
                        .with(csrf())
                        .param("type", ContactType.WHATSAPP.name())
                        .param("value", "+255712345678")
                        .param("consentGiven", "false"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/profile"))
                .andExpect(content().string(containsString("Explicit opt-in consent is required")));

        // Valid opt-in WhatsApp contact generates 6-digit OTP
        MvcResult createResult = mockMvc.perform(post("/student/profile/contacts")
                        .with(csrf())
                        .param("type", ContactType.WHATSAPP.name())
                        .param("value", "+255712345678")
                        .param("consentGiven", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile#contacts"))
                .andExpect(flash().attributeExists("successMessage"))
                .andReturn();

        String flashMsg = (String) createResult.getFlashMap().get("successMessage");
        Matcher otpMatcher = Pattern.compile("OTP:\\s*(\\d{6})").matcher(flashMsg);
        assertThat(otpMatcher.find()).isTrue();
        String demoOtp = otpMatcher.group(1);

        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        StudentContactMethod whatsapp = studentContactMethodRepository
                .findByStudentAndTypeAndValueIgnoreCase(student, ContactType.WHATSAPP, "+255712345678")
                .orElseThrow();
        assertThat(whatsapp.isVerified()).isFalse();
        assertThat(whatsapp.getConsentGivenAt()).isNotNull();

        // Wrong OTP fails
        mockMvc.perform(post("/student/profile/contacts/" + whatsapp.getId() + "/verify")
                        .with(csrf())
                        .param("otpCode", "000000"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile#contacts"))
                .andExpect(flash().attributeExists("errorMessage"));

        // Correct OTP verifies and clears otpCode
        mockMvc.perform(post("/student/profile/contacts/" + whatsapp.getId() + "/verify")
                        .with(csrf())
                        .param("otpCode", demoOtp))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile#contacts"))
                .andExpect(flash().attributeExists("successMessage"));

        StudentContactMethod verified = studentContactMethodRepository.findById(whatsapp.getId()).orElseThrow();
        assertThat(verified.isVerified()).isTrue();
        assertThat(verified.getOtpCode()).isNull();

        // Toggle active
        mockMvc.perform(post("/student/profile/contacts/" + verified.getId() + "/toggle")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile#contacts"));
        assertThat(studentContactMethodRepository.findById(verified.getId()).orElseThrow().isActive()).isFalse();

        // Delete contact
        mockMvc.perform(post("/student/profile/contacts/" + verified.getId() + "/delete")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile#contacts"));
        assertThat(studentContactMethodRepository.findById(verified.getId())).isEmpty();

        // Password change
        mockMvc.perform(post("/student/profile/password")
                        .with(csrf())
                        .param("currentPassword", "student123")
                        .param("newPassword", "newStudent123")
                        .param("confirmPassword", "newStudent123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile#security"))
                .andExpect(flash().attributeExists("passwordSuccessMessage"));

        User updated = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(passwordEncoder.matches("newStudent123", updated.getPassword())).isTrue();
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentPlannerAndProfilePagesRenderCleanlyForSeededStudent() throws Exception {
        mockMvc.perform(get("/student/planner"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/planner"))
                .andExpect(content().string(containsString("CS101")))
                .andExpect(content().string(containsString("CS205")))
                .andExpect(content().string(containsString("CS201")))
                .andExpect(content().string(containsString("CS210")))
                .andExpect(content().string(containsString("class=\"semester-course-item\"")))
                .andExpect(content().string(containsString("Grade: A")))
                .andExpect(content().string(containsString("Grade: B+")))
                .andExpect(content().string(containsString("Remove")))
                .andExpect(content().string(not(containsString("No courses scheduled for Semester 1 yet."))))
                .andExpect(content().string(not(containsString("No courses scheduled for Semester 2 yet."))))
                .andExpect(content().string(not(containsString("No courses scheduled for Semester 3 yet."))))
                .andExpect(content().string(not(containsString("No courses scheduled for Semester 4 yet."))))
                .andExpect(content().string(containsString("Offered: Semester 1")))
                .andExpect(content().string(containsString("Offered: Semester 2")))
                .andExpect(content().string(containsString("Already in Plan")))
                .andExpect(content().string(containsString("action=\"/student/planner/add\"")))
                .andExpect(content().string(containsString("Load Program Roadmap")))
                .andExpect(content().string(containsString("Backend Software Engineer")))
                .andExpect(content().string(containsString("What-If Scenario Simulator")));

        mockMvc.perform(get("/student/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/profile"))
                .andExpect(content().string(containsString("Academic Transcript")))
                .andExpect(content().string(containsString("Multi-Channel Contact Preferences")))
                .andExpect(content().string(containsString("student@portal.edu")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void plannerAddEndpointSchedulesUnscheduledCourseIntoTargetSemester() throws Exception {
        Course cs301 = courseRepository.findByCodeIgnoreCase("CS301").orElseThrow();

        mockMvc.perform(post("/student/planner/add")
                        .with(csrf())
                        .param("courseId", cs301.getId().toString())
                        .param("semesterNumber", "4")
                        .param("status", PlanCourseStatus.PLANNED.name()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("successMessage"));

        mockMvc.perform(get("/student/planner"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CS301")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "autopop.student@portal.edu", roles = "STUDENT")
    void autoPopulateLoadsStarterProgramCoursesWhenRoadmapIsEmpty() throws Exception {
        AcademicProgram bcs = academicProgramRepository.findByCodeIgnoreCase("BCS").orElseThrow();
        User student = new User(
                "Auto Populate Student",
                "autopop.student@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.STUDENT
        );
        student.setRegistrationNumber("CS-2026-555");
        student.setAcademicProgram(bcs);
        student.setProgram(bcs.getName());
        student.setCurrentYear(1);
        userRepository.save(student);

        mockMvc.perform(post("/student/planner/auto-populate")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("successMessage"));

        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);
        assertThat(plans).extracting(p -> p.getCourse().getCode())
                .containsExactlyInAnyOrder("CS101", "CS201", "CS205", "CS210")
                .doesNotContain("CS301", "CS320");

        // Running auto-populate again when roadmap is non-empty should fail gracefully
        mockMvc.perform(post("/student/planner/auto-populate")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    @Transactional
    @WithMockUser(username = "brand.new@portal.edu", roles = "STUDENT")
    void allMilestone3StudentRoutesRenderCleanlyForNewStudentWithZeroCourses() throws Exception {
        User brandNew = new User(
                "Brand New Student",
                "brand.new@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.STUDENT
        );
        brandNew.setRegistrationNumber("CS-2026-777");
        brandNew.setProgram("BSc Computer Science");
        brandNew.setCurrentYear(1);
        brandNew.setPlanStatus(null);
        brandNew.setRequiredCredits(null);
        brandNew.setTargetCareer(null);
        brandNew.setAssignedAdvisor(null);
        brandNew.setAdvisorFeedback(null);
        userRepository.save(brandNew);

        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/dashboard"))
                .andExpect(content().string(containsString("Brand New Student")));

        mockMvc.perform(get("/api/student/progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.earnedCredits").value(0))
                .andExpect(jsonPath("$.skillMatchPercentage").value(0));

        mockMvc.perform(get("/student/planner"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/planner"))
                .andExpect(content().string(containsString("Not Selected")));

        mockMvc.perform(get("/student/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/profile"))
                .andExpect(content().string(containsString("No completed or in-progress courses recorded yet.")));
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void customErrorPageRendersWithoutWhitelabel() throws Exception {
        mockMvc.perform(get("/error")
                        .accept(MediaType.TEXT_HTML)
                        .requestAttr("jakarta.servlet.error.status_code", 404)
                        .requestAttr("jakarta.servlet.error.request_uri", "/student/missing"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("404")))
                .andExpect(content().string(containsString("Back to Dashboard")))
                .andExpect(content().string(not(containsString("Whitelabel Error Page"))));
    }
}
