package com.advising.planner;

import com.advising.planner.dto.AdvisorStudentSummaryDTO;
import com.advising.planner.dto.CourseBadgeDTO;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AdvisorProfile;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.Notification;
import com.advising.planner.model.PlanReviewHistory;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.User;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.NotificationRepository;
import com.advising.planner.repository.PlanReviewHistoryRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.UserRepository;
import com.advising.planner.service.AdvisorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class UpgradePassBIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdvisorProfileRepository advisorProfileRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CareerPathRepository careerPathRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private PlanReviewHistoryRepository planReviewHistoryRepository;

    @Autowired
    private StudentContactMethodRepository contactMethodRepository;

    @Autowired
    private AdvisorService advisorService;

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void notificationMarkAllReadDeleteClearAndHistoryPageWorkWithOwnershipChecks() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();

        Notification n1 = notificationRepository.saveAndFlush(new Notification(
                student, "Pass B Alert 1", "Body 1", "/student/planner", false, ZonedDateTime.now(ZoneOffset.UTC)));
        Notification n2 = notificationRepository.saveAndFlush(new Notification(
                student, "Pass B Alert 2", "Body 2", "/student/careers", false, ZonedDateTime.now(ZoneOffset.UTC)));
        Notification advisorNotif = notificationRepository.saveAndFlush(new Notification(
                advisor, "Advisor Only Alert", "Private advisor alert", "/advisor/students", false, ZonedDateTime.now(ZoneOffset.UTC)));

        // Cross-user delete blocked
        mockMvc.perform(post("/api/notifications/" + advisorNotif.getId() + "/delete").with(csrf()))
                .andExpect(status().isForbidden());

        // History page renders for student
        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(view().name("notifications/history"))
                .andExpect(content().string(containsString("Pass B Alert 1")))
                .andExpect(content().string(containsString("Clear All History")));

        // Mark all read on bell open
        mockMvc.perform(post("/api/notifications/mark-all-read").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markedAllRead").value(true))
                .andExpect(jsonPath("$.unreadCount").value(0));

        assertThat(notificationRepository.countByRecipientAndReadFlagFalse(student)).isZero();

        // Delete single notification
        mockMvc.perform(post("/api/notifications/" + n1.getId() + "/delete").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedId").value(n1.getId()));
        assertThat(notificationRepository.findById(n1.getId())).isEmpty();

        // Clear all notifications for current user
        mockMvc.perform(post("/api/notifications/clear").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cleared").value(true))
                .andExpect(jsonPath("$.unreadCount").value(0));
        assertThat(notificationRepository.findById(n2.getId())).isEmpty();
        // Advisor notification remains untouched
        assertThat(notificationRepository.findById(advisorNotif.getId())).isPresent();
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void persistentAdvisorFeedbackSurvivesCareerChangeAndRendersDualBannersAndNotifiesAdvisor() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();
        CareerPath origCareer = student.getTargetCareer();
        AcademicPlanStatus origStatus = student.getPlanStatus();
        String origFeedback = student.getAdvisorFeedback();
        ZonedDateTime origFeedbackAt = student.getAdvisorFeedbackAt();

        CareerPath dataAnalyst = careerPathRepository.findByTitleIgnoreCase("Data Analyst").orElseThrow();
        String persistentFeedback = "Keep CS205 verified and review Data Analyst electives.";

        try {
            student.setPlanStatus(AcademicPlanStatus.APPROVED);
            student.setAdvisorFeedback(persistentFeedback);
            student.setAdvisorFeedbackAt(ZonedDateTime.now(ZoneOffset.UTC));
            userRepository.saveAndFlush(student);

            // Change target career while APPROVED -> sets PENDING_APPROVAL, preserves feedback, notifies advisor
            mockMvc.perform(post("/student/careers/target")
                            .with(csrf())
                            .param("careerPathId", dataAnalyst.getId().toString()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/student/careers"));

            User updated = userRepository.findByEmail("student@portal.edu").orElseThrow();
            assertThat(updated.getPlanStatus()).isEqualTo(AcademicPlanStatus.PENDING_APPROVAL);
            assertThat(updated.getAdvisorFeedback()).isEqualTo(persistentFeedback);
            assertThat(updated.getAdvisorFeedbackAt()).isNotNull();

            // Dual banners on planner & dashboard + disabled Submit Plan button + Plan Review History
            mockMvc.perform(get("/student/planner"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Awaiting Advisor Approval")))
                    .andExpect(content().string(containsString("Latest Advisor Feedback")))
                    .andExpect(content().string(containsString(persistentFeedback)))
                    .andExpect(content().string(containsString("Plan Review History")))
                    .andExpect(content().string(containsString("Submitted for Review")));

            mockMvc.perform(get("/student/dashboard"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Awaiting Advisor Approval")))
                    .andExpect(content().string(containsString("Latest Advisor Feedback")))
                    .andExpect(content().string(containsString(persistentFeedback)));

            // Advisor receives enriched PlanSubmittedEvent notification containing career details & missing skills
            long deadline = System.currentTimeMillis() + 4000L;
            Notification advisorNotif = null;
            while (System.currentTimeMillis() < deadline) {
                advisorNotif = notificationRepository.findByRecipientOrderByCreatedAtDesc(advisor).stream()
                        .filter(n -> "Student Plan Submitted for Review".equals(n.getTitle())
                                && n.getMessage().contains("Data Analyst"))
                        .findFirst()
                        .orElse(null);
                if (advisorNotif != null) {
                    break;
                }
                Thread.sleep(100);
            }
            assertThat(advisorNotif).isNotNull();
            assertThat(advisorNotif.getMessage()).contains("Target Career: Data Analyst");
            assertThat(advisorNotif.getMessage()).contains("Missing Skills:");
        } finally {
            User reset = userRepository.findByEmail("student@portal.edu").orElseThrow();
            reset.setTargetCareer(origCareer);
            reset.setPlanStatus(origStatus);
            reset.setAdvisorFeedback(origFeedback);
            reset.setAdvisorFeedbackAt(origFeedbackAt);
            userRepository.saveAndFlush(reset);

            List<PlanReviewHistory> createdHistory = planReviewHistoryRepository.findByStudentOrderByCreatedAtDesc(reset)
                    .stream()
                    .filter(h -> h.getComment() != null && h.getComment().contains("Data Analyst"))
                    .toList();
            planReviewHistoryRepository.deleteAll(createdHistory);

            List<Notification> createdNotifs = notificationRepository.findByRecipientOrderByCreatedAtDesc(advisor)
                    .stream()
                    .filter(n -> n.getMessage() != null && n.getMessage().contains("Data Analyst"))
                    .toList();
            notificationRepository.deleteAll(createdNotifs);
        }
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void courseCodeTooltipsQuickViewModalAndTenCoursesRenderForStudent() throws Exception {
        assertThat(courseRepository.count()).isGreaterThanOrEqualTo(10);

        mockMvc.perform(get("/student/planner"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("course-code-tip")))
                .andExpect(content().string(containsString("data-course-name=\"Introduction to Programming\"")))
                .andExpect(content().string(containsString("CS315")))
                .andExpect(content().string(containsString("CS405")))
                .andExpect(content().string(containsString("advisorQuickViewModal")))
                .andExpect(content().string(containsString("sidebarCollapseBtn")))
                .andExpect(content().string(containsString("sidebarLogoToggle")))
                .andExpect(content().string(containsString("data-tooltip=\"Open sidebar\"")))
                .andExpect(content().string(containsString("id=\"theme-toggle\"")))
                .andExpect(content().string(containsString("preload-transitions")))
                .andExpect(content().string(containsString("edupath-sidebar-collapsed")))
                .andExpect(content().string(containsString("data-sidebar")))
                .andExpect(content().string(containsString("ui-state.js")))
                .andExpect(content().string(containsString("View Notification History")));

        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("preload-transitions")))
                .andExpect(content().string(containsString("localStorage.getItem('edupath-theme')")))
                .andExpect(content().string(containsString("edupath-sidebar-collapsed")))
                .andExpect(content().string(containsString("ui-state.js")))
                .andExpect(content().string(containsString("course-code-tip")))
                .andExpect(content().string(containsString("advisorQuickViewModal")))
                .andExpect(content().string(containsString("Lecturer")))
                .andExpect(content().string(containsString("Arusha Technical College")));

        mockMvc.perform(get("/student/careers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("course-code-tip")))
                .andExpect(content().string(containsString("AI Career &amp; Course Co-Pilot")));

        mockMvc.perform(get("/student/advising"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("advisorQuickViewModal")))
                .andExpect(content().string(containsString("Book Advising Session")));
    }

    @Test
    void authPagesUseVectorSvgPasswordTogglesWithoutUnicodeEyeEmoji() throws Exception {
        for (String route : List.of("/login", "/register", "/register/advisor")) {
            mockMvc.perform(get(route))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("data-password-toggle")))
                    .andExpect(content().string(containsString("icon-eye-off")))
                    .andExpect(content().string(not(containsString("&#128065;"))))
                    .andExpect(content().string(not(containsString("\uD83D\uDC41"))));
        }
    }

    @Test
    @Transactional
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorStudentSummaryIncludesFullCareerDetailsAndAdvisorProfileWorks() throws Exception {
        List<AdvisorStudentSummaryDTO> students = advisorService.getAssignedStudents();
        AdvisorStudentSummaryDTO alex = students.stream()
                .filter(s -> "student@portal.edu".equals(s.getEmail()))
                .findFirst()
                .orElseThrow();

        assertThat(alex.getCareerTitle()).isEqualTo("Backend Software Engineer");
        assertThat(alex.getCareerDemandLevel()).isEqualTo("High");
        assertThat(alex.getCareerSalaryRange()).contains("$75,000");
        assertThat(alex.getWeightedReadinessPercent()).isEqualTo(63);
        assertThat(alex.getProjectedReadinessPercent()).isEqualTo(75);
        assertThat(alex.getAcquiredSkills()).contains("Java", "MySQL");
        assertThat(alex.getInProgressSkills()).contains("Data Structures");
        assertThat(alex.getMissingSkills()).contains("Spring Boot");
        assertThat(alex.getRecommendedCareerCourses())
                .extracting(CourseBadgeDTO::getCode)
                .contains("CS101", "CS201", "CS205", "CS301");

        mockMvc.perform(get("/advisor/students"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Target Career Alignment &amp; Requirements")))
                .andExpect(content().string(containsString("course-code-tip")))
                .andExpect(content().string(containsString("js-feedback-chip")));

        // Advisor profile page renders with SVG toggles & credentials
        mockMvc.perform(get("/advisor/profile"))
                .andExpect(status().isOk())
                .andExpect(view().name("advisor/profile"))
                .andExpect(content().string(containsString("Faculty Credentials &amp; Verified CV")))
                .andExpect(content().string(containsString("data-password-toggle=\"advNewPassword\"")));

        // Advisor credentials & CV upload update
        MockMultipartFile validPdf = new MockMultipartFile(
                "cvFile",
                "jenkins_cv.pdf",
                "application/pdf",
                "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/advisor/profile/credentials")
                        .file(validPdf)
                        .with(csrf())
                        .param("fullName", "Dr. Sarah Jenkins")
                        .param("department", "Computer Science")
                        .param("academicRank", "Senior Lecturer")
                        .param("institutionStatus", "Senior Lecturer at Arusha Technical College (ATC)")
                        .param("highestQualification", "PhD in Computer Science")
                        .param("yearsOfExperience", "8")
                        .param("specialization", "Distributed Systems, Spring Boot")
                        .param("bioSummary", "Updated faculty bio."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/profile"));

        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();
        AdvisorProfile updatedProfile = advisorProfileRepository.findByUser(advisor).orElseThrow();
        assertThat(updatedProfile.getAcademicRank()).isEqualTo("Senior Lecturer");
        assertThat(updatedProfile.getCvFileUrl()).startsWith("/uploads/cvs/").endsWith(".pdf");

        // Advisor avatar upload validation (reject invalid magic bytes, accept valid PNG)
        MockMultipartFile fakePng = new MockMultipartFile(
                "avatarFile", "bad.png", "image/png", "NOT-AN-IMAGE".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/advisor/profile/avatar").file(fakePng).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("avatarErrorMessage"));

        byte[] validPngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
        MockMultipartFile validPng = new MockMultipartFile(
                "avatarFile", "avatar.png", "image/png", validPngBytes);
        mockMvc.perform(multipart("/advisor/profile/avatar").file(validPng).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("avatarSuccessMessage"));
        assertThat(userRepository.findByEmail("advisor@portal.edu").orElseThrow().getAvatarUrl())
                .startsWith("/uploads/avatars/").endsWith(".png");

        // Advisor multi-channel contact OTP verification
        MvcResult contactRes = mockMvc.perform(post("/advisor/profile/contacts")
                        .with(csrf())
                        .param("type", ContactType.WHATSAPP.name())
                        .param("value", "+255712000111")
                        .param("consentGiven", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/profile#contacts"))
                .andReturn();

        String flashMsg = (String) contactRes.getFlashMap().get("contactSuccessMessage");
        Matcher otpMatcher = Pattern.compile("OTP:\\s*(\\d{6})").matcher(flashMsg);
        assertThat(otpMatcher.find()).isTrue();

        StudentContactMethod advContact = contactMethodRepository
                .findByStudentAndTypeAndValueIgnoreCase(advisor, ContactType.WHATSAPP, "+255712000111")
                .orElseThrow();

        mockMvc.perform(post("/advisor/profile/contacts/" + advContact.getId() + "/verify")
                        .with(csrf())
                        .param("otpCode", otpMatcher.group(1)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/profile#contacts"));
        assertThat(contactMethodRepository.findById(advContact.getId()).orElseThrow().isVerified()).isTrue();
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentAvatarUploadAndAiCoPilotFallbackEndpointWork() throws Exception {
        mockMvc.perform(get("/student/profile"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-password-toggle=\"currentPassword\"")));

        byte[] validJpgBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        MockMultipartFile validJpg = new MockMultipartFile(
                "avatarFile", "profile.jpg", "image/jpeg", validJpgBytes);

        mockMvc.perform(multipart("/student/profile/avatar").file(validJpg).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/profile"))
                .andExpect(flash().attributeExists("avatarSuccessMessage"));

        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(student.getAvatarUrl()).startsWith("/uploads/avatars/").endsWith(".jpg");

        mockMvc.perform(post("/api/student/ai-advice")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Which elective should I take next semester?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").exists())
                .andExpect(jsonPath("$.targetCareerTitle").value("Backend Software Engineer"))
                .andExpect(jsonPath("$.weightedReadinessPercent").value(63))
                .andExpect(jsonPath("$.projectedReadinessPercent").value(75))
                .andExpect(jsonPath("$.summary").isNotEmpty())
                .andExpect(jsonPath("$.actionItems").isArray());
    }
}
