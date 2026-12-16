package com.advising.planner;

import com.advising.planner.dto.AppointmentDTO;
import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.AdvisorProfile;
import com.advising.planner.model.AdvisorSlot;
import com.advising.planner.model.Notification;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.AdvisorSlotRepository;
import com.advising.planner.repository.AppointmentAuditLogRepository;
import com.advising.planner.repository.AppointmentRepository;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.NotificationRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import com.advising.planner.service.AdvisorService;
import com.advising.planner.service.AppointmentService;
import com.advising.planner.service.DegreeAuditService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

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
class UpgradePassAIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AcademicProgramRepository academicProgramRepository;

    @Autowired
    private AdvisorProfileRepository advisorProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentCoursePlanRepository studentCoursePlanRepository;

    @Autowired
    private AdvisorSlotRepository advisorSlotRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentAuditLogRepository auditLogRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationDeliveryLogRepository deliveryLogRepository;

    @Autowired
    private AdvisorService advisorService;

    @Autowired
    private AppointmentService appointmentService;

    @Test
    @Transactional
    void seededTanzanianProgramsAndAdvisorProfileExist() {
        List<AcademicProgram> programs = academicProgramRepository.findAllByOrderByNameAsc();
        assertThat(programs).hasSizeGreaterThanOrEqualTo(6);
        assertThat(programs).extracting(AcademicProgram::getCode)
                .contains("BCS", "ODCS", "BIT", "BSE", "BTE", "BAF");

        AcademicProgram odcs = academicProgramRepository.findByCodeIgnoreCase("ODCS").orElseThrow();
        assertThat(odcs.getLevel()).isEqualTo(AcademicLevel.ORDINARY_DIPLOMA);
        assertThat(odcs.getRequiredCredits()).isEqualTo(240);

        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();
        AdvisorProfile profile = advisorProfileRepository.findByUser(advisor).orElseThrow();
        assertThat(profile.getAcademicRank()).isEqualTo("Lecturer");
        assertThat(profile.getInstitutionStatus()).contains("Arusha Technical College");
        assertThat(profile.getApprovalStatus()).isEqualTo("APPROVED");
    }

    @Test
    void tanzaniaFivePointGpaScaleAndClassificationsAreExact() {
        assertThat(DegreeAuditService.resolveGradePoints("A")).isEqualTo(5.0);
        assertThat(DegreeAuditService.resolveGradePoints("B+")).isEqualTo(4.0);
        assertThat(DegreeAuditService.resolveGradePoints("B")).isEqualTo(3.0);
        assertThat(DegreeAuditService.resolveGradePoints("C")).isEqualTo(2.0);
        assertThat(DegreeAuditService.resolveGradePoints("D")).isEqualTo(1.0);
        assertThat(DegreeAuditService.resolveGradePoints("F")).isEqualTo(0.0);
        assertThat(DegreeAuditService.resolveGradePoints("C+")).isNull();

        assertThat(DegreeAuditService.classifyGpa(0.0, 0)).isEqualTo("No Grades Yet");
        assertThat(DegreeAuditService.classifyGpa(4.40, 12)).isEqualTo("First Class");
        assertThat(DegreeAuditService.classifyGpa(3.50, 12)).isEqualTo("Upper Second");
        assertThat(DegreeAuditService.classifyGpa(2.70, 12)).isEqualTo("Lower Second");
        assertThat(DegreeAuditService.classifyGpa(2.00, 12)).isEqualTo("Pass");
        assertThat(DegreeAuditService.classifyGpa(1.99, 12)).isEqualTo("Below Pass");
    }

    @Test
    @Transactional
    @WithMockUser(username = "baf.student@atc.ac.tz", roles = "STUDENT")
    void programScopingAndAllUniversityToggleWorkOnPlannerAndCareers() throws Exception {
        AcademicProgram baf = academicProgramRepository.findByCodeIgnoreCase("BAF").orElseThrow();

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Amina Hassan")
                        .param("email", "baf.student@atc.ac.tz")
                        .param("registrationNumber", "ATC-BAF-2026-011")
                        .param("academicLevel", AcademicLevel.BACHELOR_DEGREE.name())
                        .param("academicProgramId", baf.getId().toString())
                        .param("currentYear", "1")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User created = userRepository.findByEmail("baf.student@atc.ac.tz").orElseThrow();
        assertThat(created.getAcademicProgram().getCode()).isEqualTo("BAF");
        assertThat(created.getAcademicLevel()).isEqualTo(AcademicLevel.BACHELOR_DEGREE);
        assertThat(created.getRequiredCredits()).isEqualTo(360);

        // BAF program includes CS101, CS205, CS210 (3 courses) and career Data Analyst (excludes Cybersecurity Specialist)
        mockMvc.perform(get("/student/planner"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Scoped to your program: Bachelor of Accounting &amp; Finance")))
                .andExpect(content().string(containsString("3 Courses")))
                .andExpect(content().string(containsString("CS101")));

        mockMvc.perform(get("/student/planner").param("scope", "all"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Showing all university courses across programs")))
                .andExpect(content().string(containsString("10 Courses")))
                .andExpect(content().string(containsString("CS320")));

        mockMvc.perform(get("/student/careers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Data Analyst")))
                .andExpect(content().string(not(containsString("Cybersecurity Specialist"))));

        mockMvc.perform(get("/student/careers").param("scope", "all"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cybersecurity Specialist")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorCanVerifySelfReportedStudentGrades() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        List<StudentCoursePlan> completedBefore = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student)
                .stream()
                .filter(p -> p.getStatus() == PlanCourseStatus.COMPLETED)
                .toList();
        assertThat(completedBefore).isNotEmpty();
        assertThat(completedBefore).allMatch(p -> !p.isGradeVerified());

        mockMvc.perform(post("/advisor/students/" + student.getId() + "/verify-grades")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/students"))
                .andExpect(flash().attributeExists("successMessage"));

        List<StudentCoursePlan> completedAfter = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student)
                .stream()
                .filter(p -> p.getStatus() == PlanCourseStatus.COMPLETED)
                .toList();
        assertThat(completedAfter).allMatch(StudentCoursePlan::isGradeVerified);
    }

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void advisorSelfRegistrationCvValidationAdminApprovalAndDeactivationFlow() throws Exception {
        // 1. Reject non-PDF / fake executable file
        MockMultipartFile fakePdf = new MockMultipartFile(
                "cvFile",
                "malware.exe",
                "application/octet-stream",
                "MZ-fake-executable".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/register/advisor")
                        .file(fakePdf)
                        .with(csrf())
                        .param("fullName", "Fake File Applicant")
                        .param("email", "fake.adv@atc.ac.tz")
                        .param("department", "Computer Science")
                        .param("academicRank", "Lecturer")
                        .param("institutionStatus", "Lecturer at ATC")
                        .param("highestQualification", "MSc Computer Science")
                        .param("yearsOfExperience", "4")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().isOk())
                .andExpect(view().name("register-advisor"))
                .andExpect(content().string(containsString("Only PDF (.pdf) CV files are accepted")));

        // 2. Reject .pdf extension with invalid magic bytes
        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "cvFile",
                "spoofed.pdf",
                "application/pdf",
                "NOT-A-PDF-HEADER".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/register/advisor")
                        .file(spoofedPdf)
                        .with(csrf())
                        .param("fullName", "Spoofed Applicant")
                        .param("email", "spoofed.adv@atc.ac.tz")
                        .param("department", "Computer Science")
                        .param("academicRank", "Lecturer")
                        .param("institutionStatus", "Lecturer at ATC")
                        .param("highestQualification", "MSc Computer Science")
                        .param("yearsOfExperience", "4")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().isOk())
                .andExpect(view().name("register-advisor"))
                .andExpect(content().string(containsString("not a valid PDF document")));

        // 3. Valid PDF CV succeeds and creates PENDING_APPROVAL disabled advisor
        MockMultipartFile validPdf = new MockMultipartFile(
                "cvFile",
                "juma_cv.pdf",
                "application/pdf",
                "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/register/advisor")
                        .file(validPdf)
                        .with(csrf())
                        .param("fullName", "Dr. Juma Mwinyi")
                        .param("email", "juma.mwinyi@atc.ac.tz")
                        .param("department", "Information Technology")
                        .param("academicRank", "Senior Lecturer")
                        .param("institutionStatus", "Current Senior Lecturer at ATC")
                        .param("highestQualification", "PhD in Computer Science")
                        .param("yearsOfExperience", "9")
                        .param("specialization", "Distributed Systems, Cloud")
                        .param("bioSummary", "Advising undergraduate and diploma ICT cohorts.")
                        .param("password", "advisorPass123")
                        .param("confirmPassword", "advisorPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?advisorPending"));

        User pendingAdvisor = userRepository.findByEmail("juma.mwinyi@atc.ac.tz").orElseThrow();
        assertThat(pendingAdvisor.getRole()).isEqualTo(Role.ADVISOR);
        assertThat(pendingAdvisor.isEnabled()).isFalse();
        assertThat(pendingAdvisor.getAccountStatus()).isEqualTo("PENDING_APPROVAL");

        AdvisorProfile profile = advisorProfileRepository.findByUser(pendingAdvisor).orElseThrow();
        assertThat(profile.getApprovalStatus()).isEqualTo("PENDING");
        assertThat(profile.getCvFileUrl()).startsWith("/uploads/cvs/").endsWith(".pdf");

        // 4. Login blocked while PENDING_APPROVAL
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "juma.mwinyi@atc.ac.tz")
                        .param("password", "advisorPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        // 5. Admin approves -> enabled = true, login succeeds
        mockMvc.perform(post("/admin/users/advisors/" + pendingAdvisor.getId() + "/approve")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?tab=pending"));

        User approvedAdvisor = userRepository.findById(pendingAdvisor.getId()).orElseThrow();
        assertThat(approvedAdvisor.isEnabled()).isTrue();
        assertThat(approvedAdvisor.getAccountStatus()).isEqualTo("ACTIVE");
        assertThat(advisorProfileRepository.findByUser(approvedAdvisor).orElseThrow().getApprovalStatus())
                .isEqualTo("APPROVED");

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "juma.mwinyi@atc.ac.tz")
                        .param("password", "advisorPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/dashboard"));

        // 6. Admin marks RETIRED -> login blocked, user preserved
        mockMvc.perform(post("/admin/users/advisors/" + approvedAdvisor.getId() + "/deactivate")
                        .with(csrf())
                        .param("status", "RETIRED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?tab=advisors"));

        User retiredAdvisor = userRepository.findById(approvedAdvisor.getId()).orElseThrow();
        assertThat(retiredAdvisor.isEnabled()).isFalse();
        assertThat(retiredAdvisor.getAccountStatus()).isEqualTo("RETIRED");

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "juma.mwinyi@atc.ac.tz")
                        .param("password", "advisorPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        // 7. Admin reactivates -> login works again
        mockMvc.perform(post("/admin/users/advisors/" + retiredAdvisor.getId() + "/reactivate")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?tab=advisors"));

        assertThat(userRepository.findById(retiredAdvisor.getId()).orElseThrow().isEnabled()).isTrue();
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void notificationOpenAndApiReadPersistReadFlagAndUpdateBadgeCount() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        Notification n1 = notificationRepository.saveAndFlush(new Notification(
                student,
                "Test Alert 1",
                "Full message body for alert 1.",
                "/student/planner",
                false,
                ZonedDateTime.now(ZoneOffset.UTC)
        ));
        Notification n2 = notificationRepository.saveAndFlush(new Notification(
                student,
                "Test Alert 2",
                "Full message body for alert 2.",
                "/student/advising",
                false,
                ZonedDateTime.now(ZoneOffset.UTC)
        ));

        long beforeCount = notificationRepository.countByRecipientAndReadFlagFalse(student);
        assertThat(beforeCount).isGreaterThanOrEqualTo(2);

        mockMvc.perform(get("/notifications/" + n1.getId() + "/open"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/planner"));

        assertThat(notificationRepository.findById(n1.getId()).orElseThrow().isReadFlag()).isTrue();
        assertThat(notificationRepository.countByRecipientAndReadFlagFalse(student)).isEqualTo(beforeCount - 1);

        mockMvc.perform(post("/api/notifications/" + n2.getId() + "/read").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readFlag").value(true))
                .andExpect(jsonPath("$.message").value("Full message body for alert 2."))
                .andExpect(jsonPath("$.unreadCount").value(beforeCount - 2));

        assertThat(notificationRepository.findById(n2.getId()).orElseThrow().isReadFlag()).isTrue();
    }

    @Test
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void planReviewedStoresFullFeedbackAndBannerDisplaysOnPlanner() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        AcademicPlanStatus origStatus = student.getPlanStatus();
        String origFeedback = student.getAdvisorFeedback();
        String longFeedback = "Please move CS301 to Semester 4 and verify your CS205 database project before final sign-off.";

        try {
            advisorService.reviewStudentPlan(student.getId(), AcademicPlanStatus.NEEDS_REVISION, longFeedback);

            long deadline = System.currentTimeMillis() + 4000L;
            Notification feedbackNotif = null;
            while (System.currentTimeMillis() < deadline) {
                feedbackNotif = notificationRepository.findByRecipientOrderByCreatedAtDesc(student).stream()
                        .filter(n -> "Academic Plan Revision Requested".equals(n.getTitle())
                                && n.getMessage().contains(longFeedback))
                        .findFirst()
                        .orElse(null);
                if (feedbackNotif != null) {
                    break;
                }
                Thread.sleep(100);
            }
            assertThat(feedbackNotif).isNotNull();
            assertThat(feedbackNotif.getMessage()).contains(longFeedback);
        } finally {
            User reset = userRepository.findByEmail("student@portal.edu").orElseThrow();
            reset.setPlanStatus(origStatus);
            reset.setAdvisorFeedback(origFeedback);
            userRepository.save(reset);

            List<Notification> created = notificationRepository.findByRecipientOrderByCreatedAtDesc(reset).stream()
                    .filter(n -> n.getMessage().contains(longFeedback))
                    .toList();
            notificationRepository.deleteAll(created);

            List<NotificationDeliveryLog> logs = deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(reset.getEmail())
                    .stream()
                    .filter(l -> l.getPayload().contains(longFeedback))
                    .toList();
            deliveryLogRepository.deleteAll(logs);
        }
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentPlannerDisplaysAdvisorFeedbackBannerWhenPresent() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        AcademicPlanStatus origStatus = student.getPlanStatus();
        String origFeedback = student.getAdvisorFeedback();
        try {
            student.setPlanStatus(AcademicPlanStatus.NEEDS_REVISION);
            student.setAdvisorFeedback("Banner test: Complete CS301 prerequisites first.");
            userRepository.save(student);

            mockMvc.perform(get("/student/planner"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Advisor Review Feedback")))
                    .andExpect(content().string(containsString("Banner test: Complete CS301 prerequisites first.")));
        } finally {
            User reset = userRepository.findByEmail("student@portal.edu").orElseThrow();
            reset.setPlanStatus(origStatus);
            reset.setAdvisorFeedback(origFeedback);
            userRepository.save(reset);
        }
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void planSubmissionNotifiesAssignedAdvisorInAppAndEmail() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();
        AcademicPlanStatus origStatus = student.getPlanStatus();

        try {
            mockMvc.perform(post("/student/planner/submit").with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/student/planner"));

            long deadline = System.currentTimeMillis() + 4000L;
            List<NotificationDeliveryLog> advisorLogs = List.of();
            while (System.currentTimeMillis() < deadline) {
                advisorLogs = deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(advisor.getEmail()).stream()
                        .filter(l -> "Student Plan Submitted for Review".equals(l.getSubject()))
                        .toList();
                if (advisorLogs.stream().anyMatch(l -> "IN_APP".equals(l.getChannelType()))
                        && advisorLogs.stream().anyMatch(l -> "EMAIL".equals(l.getChannelType()))) {
                    break;
                }
                Thread.sleep(100);
            }

            assertThat(advisorLogs).anyMatch(l -> "IN_APP".equals(l.getChannelType()));
            assertThat(advisorLogs).anyMatch(l -> "EMAIL".equals(l.getChannelType()));
            assertThat(notificationRepository.findByRecipientOrderByCreatedAtDesc(advisor))
                    .anyMatch(n -> "Student Plan Submitted for Review".equals(n.getTitle()));
        } finally {
            User reset = userRepository.findByEmail("student@portal.edu").orElseThrow();
            reset.setPlanStatus(origStatus);
            userRepository.save(reset);

            notificationRepository.deleteAll(
                    notificationRepository.findByRecipientOrderByCreatedAtDesc(advisor).stream()
                            .filter(n -> "Student Plan Submitted for Review".equals(n.getTitle()))
                            .toList()
            );
            deliveryLogRepository.deleteAll(
                    deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(advisor.getEmail()).stream()
                            .filter(l -> "Student Plan Submitted for Review".equals(l.getSubject()))
                            .toList()
            );
        }
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void appointmentEventsDispatchCredentialsAndEmailToBothStudentAndAdvisor() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();

        AdvisorSlot virtualSlot = advisorSlotRepository.saveAndFlush(new AdvisorSlot(
                advisor,
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(12),
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(12).plusMinutes(30),
                "Zoom",
                "https://zoom.us/j/888999000",
                "https://zoom.us/j/888999000",
                "888 999 000",
                "TZ2026"
        ));

        AppointmentDTO booked = null;
        try {
            booked = appointmentService.bookAppointment(virtualSlot.getId(), "Virtual Career Check-in", "Discuss BSc electives");
            assertThat(booked.getMeetingPlatform()).isEqualTo("Zoom");
            assertThat(booked.getMeetingLink()).isEqualTo("https://zoom.us/j/888999000");
            assertThat(booked.getMeetingId()).isEqualTo("888 999 000");
            assertThat(booked.getMeetingPasscode()).isEqualTo("TZ2026");

            String ics = appointmentService.generateIcsContent(booked.getId(), student);
            assertThat(ics).contains("Zoom");
            assertThat(ics).contains("888 999 000");
            assertThat(ics).contains("TZ2026");

            long deadline = System.currentTimeMillis() + 4000L;
            List<NotificationDeliveryLog> studentEmails = List.of();
            List<NotificationDeliveryLog> advisorEmails = List.of();
            while (System.currentTimeMillis() < deadline) {
                studentEmails = deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(student.getEmail()).stream()
                        .filter(l -> "EMAIL".equals(l.getChannelType()) && l.getPayload().contains("888 999 000"))
                        .toList();
                advisorEmails = deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(advisor.getEmail()).stream()
                        .filter(l -> "EMAIL".equals(l.getChannelType()) && l.getPayload().contains("888 999 000"))
                        .toList();
                if (!studentEmails.isEmpty() && !advisorEmails.isEmpty()) {
                    break;
                }
                Thread.sleep(100);
            }

            assertThat(studentEmails).isNotEmpty();
            assertThat(studentEmails.get(0).getPayload()).contains("TZ2026").contains("Zoom");
            assertThat(advisorEmails).isNotEmpty();
            assertThat(advisorEmails.get(0).getPayload()).contains("TZ2026").contains("Zoom");
        } finally {
            if (booked != null) {
                auditLogRepository.deleteAll(auditLogRepository.findByAppointment_IdOrderByChangedAtAsc(booked.getId()));
                appointmentRepository.deleteById(booked.getId());
            }
            advisorSlotRepository.deleteById(virtualSlot.getId());
            notificationRepository.deleteAll(
                    notificationRepository.findByRecipientOrderByCreatedAtDesc(student).stream()
                            .filter(n -> n.getMessage().contains("888 999 000"))
                            .toList()
            );
            notificationRepository.deleteAll(
                    notificationRepository.findByRecipientOrderByCreatedAtDesc(advisor).stream()
                            .filter(n -> n.getMessage().contains("888 999 000"))
                            .toList()
            );
            deliveryLogRepository.deleteAll(
                    deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(student.getEmail()).stream()
                            .filter(l -> l.getPayload().contains("888 999 000"))
                            .toList()
            );
            deliveryLogRepository.deleteAll(
                    deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(advisor.getEmail()).stream()
                            .filter(l -> l.getPayload().contains("888 999 000"))
                            .toList()
            );
        }
    }
}
