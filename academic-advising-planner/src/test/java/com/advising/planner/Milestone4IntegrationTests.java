package com.advising.planner;

import com.advising.planner.dto.AdvisorStudentSummaryDTO;
import com.advising.planner.dto.AppointmentDTO;
import com.advising.planner.dto.CourseRecommendationDTO;
import com.advising.planner.dto.OpportunityCardDTO;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AdvisorSlot;
import com.advising.planner.model.Appointment;
import com.advising.planner.model.AppointmentStatus;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.Notification;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.OpportunityType;
import com.advising.planner.model.Role;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.User;
import com.advising.planner.repository.AdvisorSlotRepository;
import com.advising.planner.repository.AppointmentAuditLogRepository;
import com.advising.planner.repository.AppointmentRepository;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.NotificationRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.UserRepository;
import com.advising.planner.service.AdvisorService;
import com.advising.planner.service.AppointmentService;
import com.advising.planner.service.CareerWeightedRecommendationService;
import com.advising.planner.service.OpportunityBoardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class Milestone4IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdvisorSlotRepository advisorSlotRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private AppointmentAuditLogRepository auditLogRepository;

    @Autowired
    private StudentContactMethodRepository contactMethodRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationDeliveryLogRepository deliveryLogRepository;

    @Autowired
    private CareerWeightedRecommendationService recommendationService;

    @Autowired
    private OpportunityBoardService opportunityBoardService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AdvisorService advisorService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentBlockedFromAdvisorRoutesAndServices() throws Exception {
        assertThatThrownBy(() -> advisorService.getAdvisorDashboard())
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> advisorService.getAssignedStudents())
                .isInstanceOf(AccessDeniedException.class);

        mockMvc.perform(get("/advisor/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/advisor/students")).andExpect(status().isForbidden());
        mockMvc.perform(get("/advisor/appointments")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorBlockedFromStudentRoutesAndServices() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThatThrownBy(() -> recommendationService.recommendCourses(student))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> opportunityBoardService.searchOpportunities(null, null, null, false))
                .isInstanceOf(AccessDeniedException.class);

        mockMvc.perform(get("/student/careers")).andExpect(status().isForbidden());
        mockMvc.perform(get("/student/opportunities")).andExpect(status().isForbidden());
        mockMvc.perform(get("/student/advising")).andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    @WithMockUser(username = "other.student@portal.edu", roles = "STUDENT")
    void crossStudentAppointmentOwnershipIsEnforced() throws Exception {
        User otherStudent = new User(
                "Other Student",
                "other.student@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.STUDENT
        );
        otherStudent.setRegistrationNumber("CS-2026-881");
        otherStudent.setProgram("BSc Computer Science");
        otherStudent.setCurrentYear(1);
        userRepository.save(otherStudent);

        User alex = userRepository.findByEmail("student@portal.edu").orElseThrow();
        Appointment alexAppt = appointmentRepository.findByStudentOrderBySlot_StartTimeUtcDesc(alex).get(0);

        assertThatThrownBy(() -> appointmentService.cancelAppointmentByStudent(alexAppt.getId(), "Attempt"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> appointmentService.generateIcsContent(alexAppt.getId(), otherStudent))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @Transactional
    @WithMockUser(username = "other.advisor@portal.edu", roles = "ADVISOR")
    void crossAdvisorOwnershipIsEnforcedForAppointmentsAndPlanReview() throws Exception {
        User otherAdvisor = new User(
                "Dr. Other Advisor",
                "other.advisor@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.ADVISOR
        );
        otherAdvisor.setDepartment("Mathematics");
        userRepository.save(otherAdvisor);

        User alex = userRepository.findByEmail("student@portal.edu").orElseThrow();
        Appointment alexAppt = appointmentRepository.findByStudentOrderBySlot_StartTimeUtcDesc(alex).get(0);

        assertThatThrownBy(() -> appointmentService.confirmAppointment(alexAppt.getId(), "Hijack"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> appointmentService.generateIcsContent(alexAppt.getId(), otherAdvisor))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> advisorService.reviewStudentPlan(alex.getId(), AcademicPlanStatus.APPROVED, "Unauthorized"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void recommendationEngineExcludesExistingCoursesAndScoresMissingSkills() {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        List<CourseRecommendationDTO> recs = recommendationService.recommendCourses(student);

        assertThat(recs).isNotEmpty();
        // Existing plan courses CS101, CS205, CS201, CS210 must be excluded
        assertThat(recs).extracting(CourseRecommendationDTO::getCourseCode)
                .doesNotContain("CS101", "CS205", "CS201", "CS210");

        // CS301 builds Spring Boot (+30), prereqs CS201 (IN_PROGRESS) & CS205 (COMPLETED) met (+20), recommended (+10) = 60
        CourseRecommendationDTO top = recs.get(0);
        assertThat(top.getCourseCode()).isEqualTo("CS301");
        assertThat(top.getScore()).isEqualTo(60);
        assertThat(top.isPrerequisitesMet()).isTrue();
        assertThat(top.getReason()).contains("Spring Boot");
        assertThat(top.getReason()).contains("Prerequisites met");
    }

    @Test
    @Transactional
    @WithMockUser(username = "brand.new.rec@portal.edu", roles = "STUDENT")
    void recommendationEngineFlagsMissingPrerequisitesForNewStudent() {
        User brandNew = new User(
                "Fresh Rec Student",
                "brand.new.rec@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.STUDENT
        );
        brandNew.setRegistrationNumber("CS-2026-901");
        brandNew.setProgram("BSc Computer Science");
        brandNew.setCurrentYear(1);
        userRepository.save(brandNew);

        List<CourseRecommendationDTO> recs = recommendationService.recommendCourses(brandNew);
        assertThat(recs).isNotEmpty();
        CourseRecommendationDTO cs301 = recs.stream()
                .filter(r -> "CS301".equals(r.getCourseCode()))
                .findFirst()
                .orElseThrow();
        assertThat(cs301.isPrerequisitesMet()).isFalse();
        assertThat(cs301.getMissingPrerequisites()).isNotEmpty();
        assertThat(cs301.getReason()).contains("Missing prereq");
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void opportunityBoardSpecificationsFilterByKeywordTypeLocationAndMatchedSkills() {
        List<OpportunityCardDTO> all = opportunityBoardService.searchOpportunities(null, null, null, false);
        assertThat(all).hasSizeGreaterThanOrEqualTo(3);

        List<OpportunityCardDTO> keywordFiltered = opportunityBoardService.searchOpportunities("Vodacom", null, null, false);
        assertThat(keywordFiltered).hasSize(1);
        assertThat(keywordFiltered.get(0).getOrganization()).contains("Vodacom");
        assertThat(keywordFiltered.get(0).getSkillMatchPercent()).isEqualTo(100);

        List<OpportunityCardDTO> researchRemote = opportunityBoardService.searchOpportunities(
                null, OpportunityType.RESEARCH, "Arusha", false);
        assertThat(researchRemote).isNotEmpty();
        assertThat(researchRemote).allMatch(o -> o.getType() == OpportunityType.RESEARCH);

        List<OpportunityCardDTO> matchedOnly = opportunityBoardService.searchOpportunities(
                null, OpportunityType.INTERNSHIP, "Hybrid", true);
        assertThat(matchedOnly).isNotEmpty();
        assertThat(matchedOnly.get(0).getMatchedSkills()).isNotEmpty();
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentBooksSlotAndConcurrentOptimisticLockPreventsDoubleBooking() {
        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();
        AdvisorSlot freshSlot = advisorSlotRepository.saveAndFlush(new AdvisorSlot(
                advisor,
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(10),
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(10).plusMinutes(30),
                "Room C-101"
        ));

        // Capture stale snapshot before booking
        AdvisorSlot staleCopy = new AdvisorSlot(
                advisor,
                freshSlot.getStartTimeUtc(),
                freshSlot.getEndTimeUtc(),
                freshSlot.getLocationOrLink()
        );
        staleCopy.setId(freshSlot.getId());
        staleCopy.setVersion(freshSlot.getVersion());

        AppointmentDTO booked = appointmentService.bookAppointment(
                freshSlot.getId(), "Graduation Audit", "Review electives");
        assertThat(booked.getStatus()).isEqualTo(AppointmentStatus.PENDING);

        // Saving stale version must throw ObjectOptimisticLockingFailureException
        staleCopy.setBooked(true);
        assertThatThrownBy(() -> advisorSlotRepository.saveAndFlush(staleCopy))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);

        // Cleanup created rows (outside @Transactional so we keep DB clean)
        auditLogRepository.deleteAll(auditLogRepository.findByAppointment_IdOrderByChangedAtAsc(booked.getId()));
        appointmentRepository.deleteById(booked.getId());
        advisorSlotRepository.deleteById(freshSlot.getId());
    }

    @Test
    @Transactional
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorAppointmentLifecycleTransitionsAuditTrailAndIcsExportWork() throws Exception {
        User advisor = userRepository.findByEmail("advisor@portal.edu").orElseThrow();
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();

        AdvisorSlot slot = advisorSlotRepository.saveAndFlush(new AdvisorSlot(
                advisor,
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(4),
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(4).plusMinutes(30),
                "https://meet.google.com/test-ics"
        ));
        Appointment pending = appointmentRepository.save(new Appointment(
                student, advisor, slot, AppointmentStatus.PENDING,
                "Internship Prep Review", "Resume feedback", null, ZonedDateTime.now(ZoneOffset.UTC)
        ));
        slot.setBooked(true);
        advisorSlotRepository.save(slot);

        // Confirm -> Complete
        AppointmentDTO confirmed = appointmentService.confirmAppointment(pending.getId(), "See you online");
        assertThat(confirmed.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);

        AppointmentDTO completed = appointmentService.completeAppointment(pending.getId(), "Session completed");
        assertThat(completed.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        assertThat(completed.getAuditTrail()).hasSize(2);

        // Completed appointment cannot be cancelled
        assertThatThrownBy(() -> appointmentService.cancelAppointment(pending.getId(), "Too late"))
                .isInstanceOf(IllegalStateException.class);

        // Create a second pending appointment -> Cancel frees slot -> Verify .ics export on confirmed
        AdvisorSlot cancelSlot = advisorSlotRepository.saveAndFlush(new AdvisorSlot(
                advisor,
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(8),
                ZonedDateTime.now(ZoneOffset.UTC).plusDays(8).plusMinutes(30),
                "Room B-204"
        ));
        Appointment toCancel = appointmentRepository.save(new Appointment(
                student, advisor, cancelSlot, AppointmentStatus.PENDING,
                "Cancel Flow Test", null, null, ZonedDateTime.now(ZoneOffset.UTC)
        ));
        cancelSlot.setBooked(true);
        advisorSlotRepository.save(cancelSlot);

        AppointmentDTO cancelled = appointmentService.cancelAppointment(toCancel.getId(), "Reschedule needed");
        assertThat(cancelled.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(advisorSlotRepository.findById(cancelSlot.getId()).orElseThrow().isBooked()).isFalse();

        // Cancelled appointment cannot be completed
        assertThatThrownBy(() -> appointmentService.completeAppointment(toCancel.getId(), "Invalid"))
                .isInstanceOf(IllegalStateException.class);

        // Re-booking freed slot works
        Appointment rebooked = appointmentRepository.saveAndFlush(new Appointment(
                student, advisor, cancelSlot, AppointmentStatus.PENDING,
                "Rebooked Slot Session", null, null, ZonedDateTime.now(ZoneOffset.UTC)
        ));
        assertThat(rebooked.getId()).isNotNull();

        // Verify .ics download endpoint
        mockMvc.perform(get("/advisor/appointments/" + pending.getId() + "/ics"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/calendar")))
                .andExpect(content().string(containsString("BEGIN:VCALENDAR")))
                .andExpect(content().string(containsString("BEGIN:VEVENT")))
                .andExpect(content().string(containsString("DTSTART:")))
                .andExpect(content().string(containsString("DTEND:")))
                .andExpect(content().string(containsString("Internship Prep Review")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void advisorStudentsMasksPhoneContactsAndReviewsPlans() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        contactMethodRepository.save(new StudentContactMethod(
                student, ContactType.WHATSAPP, "+255712345678", true, true, LocalDateTime.now(), null
        ));

        List<AdvisorStudentSummaryDTO> assigned = advisorService.getAssignedStudents();
        assertThat(assigned).isNotEmpty();
        AdvisorStudentSummaryDTO alexSummary = assigned.stream()
                .filter(s -> "student@portal.edu".equals(s.getEmail()))
                .findFirst()
                .orElseThrow();

        assertThat(alexSummary.getMaskedContacts())
                .extracting(c -> c.getValue())
                .contains("+255 7XX *** 678")
                .doesNotContain("+255712345678");

        mockMvc.perform(get("/advisor/students"))
                .andExpect(status().isOk())
                .andExpect(view().name("advisor/students"))
                .andExpect(content().string(containsString("+255 7XX *** 678")))
                .andExpect(content().string(not(containsString("+255712345678"))));

        // Request revision requires feedback
        mockMvc.perform(post("/advisor/students/" + student.getId() + "/review")
                        .with(csrf())
                        .param("decision", AcademicPlanStatus.NEEDS_REVISION.name())
                        .param("advisorFeedback", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        // Valid revision feedback succeeds
        mockMvc.perform(post("/advisor/students/" + student.getId() + "/review")
                        .with(csrf())
                        .param("decision", AcademicPlanStatus.NEEDS_REVISION.name())
                        .param("advisorFeedback", "Add CS301 in Semester 4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/students"))
                .andExpect(flash().attributeExists("successMessage"));

        User afterRevision = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(afterRevision.getPlanStatus()).isEqualTo(AcademicPlanStatus.NEEDS_REVISION);
        assertThat(afterRevision.getAdvisorFeedback()).isEqualTo("Add CS301 in Semester 4");

        // Approve plan succeeds
        mockMvc.perform(post("/advisor/students/" + student.getId() + "/review")
                        .with(csrf())
                        .param("decision", AcademicPlanStatus.APPROVED.name())
                        .param("advisorFeedback", "Approved for Semester 4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/students"))
                .andExpect(flash().attributeExists("successMessage"));

        User afterApproval = userRepository.findByEmail("student@portal.edu").orElseThrow();
        assertThat(afterApproval.getPlanStatus()).isEqualTo(AcademicPlanStatus.APPROVED);
    }

    @Test
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void asyncMultiChannelNotificationsDispatchOnPlanReview() throws Exception {
        User student = userRepository.findByEmail("student@portal.edu").orElseThrow();
        AcademicPlanStatus originalStatus = student.getPlanStatus();
        String originalFeedback = student.getAdvisorFeedback();

        StudentContactMethod verifiedWhatsapp = contactMethodRepository.save(new StudentContactMethod(
                student, ContactType.WHATSAPP, "+255712345678", true, true, LocalDateTime.now(), null
        ));
        StudentContactMethod unverifiedSms = contactMethodRepository.save(new StudentContactMethod(
                student, ContactType.PHONE_SMS, "+255755999888", false, true, LocalDateTime.now(), "123456"
        ));

        long initialNotifCount = notificationRepository.countByRecipientAndReadFlagFalse(student);

        try {
            advisorService.reviewStudentPlan(
                    student.getId(), AcademicPlanStatus.APPROVED, "Async multi-channel verified");

            // Poll briefly for @Async @TransactionalEventListener completion after commit
            long deadline = System.currentTimeMillis() + 4000L;
            List<NotificationDeliveryLog> logs = List.of();
            while (System.currentTimeMillis() < deadline) {
                logs = deliveryLogRepository.findByRecipientEmailOrderBySentAtDesc(student.getEmail()).stream()
                        .filter(l -> "Academic Degree Plan Approved".equals(l.getSubject()))
                        .toList();
                boolean hasInApp = logs.stream().anyMatch(l -> "IN_APP".equals(l.getChannelType()));
                boolean hasWhatsapp = logs.stream().anyMatch(l -> "WHATSAPP".equals(l.getChannelType()));
                boolean hasSms = logs.stream().anyMatch(l -> "SMS".equals(l.getChannelType()));
                boolean hasEmail = logs.stream().anyMatch(l -> "EMAIL".equals(l.getChannelType()));
                if (hasInApp && hasWhatsapp && hasSms && hasEmail) {
                    break;
                }
                Thread.sleep(100);
            }

            assertThat(notificationRepository.countByRecipientAndReadFlagFalse(student))
                    .isGreaterThan(initialNotifCount);

            assertThat(logs).anyMatch(l -> "IN_APP".equals(l.getChannelType()) && "SENT".equals(l.getDeliveryStatus()));
            assertThat(logs).anyMatch(l -> "EMAIL".equals(l.getChannelType()) && "SIMULATED_SENT".equals(l.getDeliveryStatus()));
            assertThat(logs).anyMatch(l -> "WHATSAPP".equals(l.getChannelType())
                    && "SIMULATED_SENT".equals(l.getDeliveryStatus())
                    && "+255 7XX *** 678".equals(l.getDestination()));
            assertThat(logs).anyMatch(l -> "SMS".equals(l.getChannelType())
                    && "SKIPPED_UNVERIFIED".equals(l.getDeliveryStatus())
                    && "+255 7XX *** 888".equals(l.getDestination()));
        } finally {
            // Restore seeded student state and remove test artifacts
            User resetStudent = userRepository.findByEmail("student@portal.edu").orElseThrow();
            resetStudent.setPlanStatus(originalStatus);
            resetStudent.setAdvisorFeedback(originalFeedback);
            userRepository.save(resetStudent);

            contactMethodRepository.deleteById(verifiedWhatsapp.getId());
            contactMethodRepository.deleteById(unverifiedSms.getId());

            List<Notification> createdNotifs = notificationRepository.findByRecipientOrderByCreatedAtDesc(resetStudent)
                    .stream()
                    .filter(n -> "Academic Degree Plan Approved".equals(n.getTitle()))
                    .toList();
            notificationRepository.deleteAll(createdNotifs);

            List<NotificationDeliveryLog> createdLogs = deliveryLogRepository
                    .findByRecipientEmailOrderBySentAtDesc(resetStudent.getEmail())
                    .stream()
                    .filter(l -> "Academic Degree Plan Approved".equals(l.getSubject()))
                    .toList();
            deliveryLogRepository.deleteAll(createdLogs);
        }
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void allMilestone4StudentPagesAndNotificationBellRenderCleanly() throws Exception {
        mockMvc.perform(get("/student/careers"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/careers"))
                .andExpect(content().string(containsString("Career Path Explorer")))
                .andExpect(content().string(containsString("Smart Course Recommendations")))
                .andExpect(content().string(containsString("CS301")));

        mockMvc.perform(get("/student/opportunities"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/opportunities"))
                .andExpect(content().string(containsString("Dynamic Opportunity Board")))
                .andExpect(content().string(containsString("Backend Software Engineering Intern")));

        mockMvc.perform(get("/student/advising"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/advising"))
                .andExpect(content().string(containsString("Dr. Sarah Jenkins")))
                .andExpect(content().string(containsString("Available Advising Time Slots")))
                .andExpect(content().string(containsString("Semester 4 Course Selection")));
    }

    @Test
    @WithMockUser(username = "advisor@portal.edu", roles = "ADVISOR")
    void allMilestone4AdvisorPagesRenderCleanly() throws Exception {
        mockMvc.perform(get("/advisor/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("advisor/dashboard"))
                .andExpect(content().string(containsString("Assigned Students")))
                .andExpect(content().string(containsString("Dispatched Notifications")));

        mockMvc.perform(get("/advisor/students"))
                .andExpect(status().isOk())
                .andExpect(view().name("advisor/students"))
                .andExpect(content().string(containsString("Alex Rivera")))
                .andExpect(content().string(containsString("CS-2026-001")));

        mockMvc.perform(get("/advisor/appointments"))
                .andExpect(status().isOk())
                .andExpect(view().name("advisor/appointments"))
                .andExpect(content().string(containsString("Create Advising Slot")))
                .andExpect(content().string(containsString("Notification Delivery Outbox")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "unassigned.m4@portal.edu", roles = "STUDENT")
    void milestone4StudentRoutesRenderCleanlyWithoutAdvisorOrTargetCareer() throws Exception {
        User unassigned = new User(
                "Unassigned Student",
                "unassigned.m4@portal.edu",
                passwordEncoder.encode("secret123"),
                Role.STUDENT
        );
        unassigned.setRegistrationNumber("CS-2026-990");
        unassigned.setProgram("BSc Computer Science");
        unassigned.setCurrentYear(1);
        unassigned.setAssignedAdvisor(null);
        unassigned.setTargetCareer(null);
        userRepository.save(unassigned);

        mockMvc.perform(get("/student/careers")).andExpect(status().isOk());
        mockMvc.perform(get("/student/opportunities")).andExpect(status().isOk());
        mockMvc.perform(get("/student/advising"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pending Assignment")));
    }
}
