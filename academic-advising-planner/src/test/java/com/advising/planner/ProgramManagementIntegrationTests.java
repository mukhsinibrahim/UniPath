package com.advising.planner;

import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.Opportunity;
import com.advising.planner.model.ProgramRequest;
import com.advising.planner.model.ProgramRequestStatus;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.NotificationRepository;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.ProgramRequestRepository;
import com.advising.planner.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class ProgramManagementIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AcademicProgramRepository academicProgramRepository;

    @Autowired
    private ProgramRequestRepository programRequestRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CareerPathRepository careerPathRepository;

    @Autowired
    private OpportunityRepository opportunityRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void adminProgramCrudArchiveSafeDeleteAndCurriculumLinkingWork() throws Exception {
        // Seeded starter programs include BENG-EE and BCS has linked opportunities
        AcademicProgram bcs = academicProgramRepository.findByCodeIgnoreCase("BCS").orElseThrow();
        assertThat(bcs.getOpportunities()).isNotEmpty();
        assertThat(academicProgramRepository.findByCodeIgnoreCase("BENG-EE")).isPresent();

        // Admin dashboard and programs page render cleanly
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Academic Programs")))
                .andExpect(content().string(containsString("/admin/programs")));

        mockMvc.perform(get("/admin/programs"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/programs"))
                .andExpect(content().string(containsString("BSc in Computer Science")))
                .andExpect(content().string(containsString("BEng in Electrical Engineering")));

        // Create a brand new empty program
        mockMvc.perform(post("/admin/programs")
                        .with(csrf())
                        .param("code", "BSC-DS")
                        .param("name", "BSc in Data Science")
                        .param("department", "Data Science")
                        .param("level", AcademicLevel.BACHELOR_DEGREE.name())
                        .param("durationSemesters", "6")
                        .param("requiredCredits", "360")
                        .param("description", "Analytics and machine learning track."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/programs"))
                .andExpect(flash().attributeExists("successMessage"));

        AcademicProgram created = academicProgramRepository.findByCodeIgnoreCase("BSC-DS").orElseThrow();
        assertThat(created.isActive()).isTrue();
        assertThat(created.getDurationSemesters()).isEqualTo(6);

        // Link course, career, and opportunity
        Course cs101 = courseRepository.findByCodeIgnoreCase("CS101").orElseThrow();
        CareerPath analyst = careerPathRepository.findByTitleIgnoreCase("Data Analyst").orElseThrow();
        Opportunity opp = opportunityRepository.findAllByOrderByDeadlineAscTitleAsc().get(0);

        mockMvc.perform(post("/admin/programs/" + created.getId() + "/courses")
                        .with(csrf())
                        .param("courseIds", cs101.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/programs/" + created.getId() + "?tab=courses"));

        mockMvc.perform(post("/admin/programs/" + created.getId() + "/careers")
                        .with(csrf())
                        .param("careerIds", analyst.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/programs/" + created.getId() + "?tab=careers"));

        mockMvc.perform(post("/admin/programs/" + created.getId() + "/opportunities")
                        .with(csrf())
                        .param("opportunityIds", opp.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/programs/" + created.getId() + "?tab=opportunities"));

        mockMvc.perform(get("/admin/programs/" + created.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/program-detail"))
                .andExpect(content().string(containsString("CS101")))
                .andExpect(content().string(containsString("course-code-tip")));

        // Safe delete blocks while linked records exist
        mockMvc.perform(post("/admin/programs/" + created.getId() + "/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
        assertThat(academicProgramRepository.findById(created.getId())).isPresent();

        // Archive and reactivate work
        mockMvc.perform(post("/admin/programs/" + created.getId() + "/toggle-active").with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(academicProgramRepository.findById(created.getId()).orElseThrow().isActive()).isFalse();

        mockMvc.perform(post("/admin/programs/" + created.getId() + "/toggle-active").with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(academicProgramRepository.findById(created.getId()).orElseThrow().isActive()).isTrue();

        // Unlink all records -> delete succeeds
        mockMvc.perform(post("/admin/programs/" + created.getId() + "/courses").with(csrf()));
        mockMvc.perform(post("/admin/programs/" + created.getId() + "/careers").with(csrf()));
        mockMvc.perform(post("/admin/programs/" + created.getId() + "/opportunities").with(csrf()));
        mockMvc.perform(post("/admin/programs/" + created.getId() + "/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(academicProgramRepository.findById(created.getId())).isEmpty();
    }

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void registrationSmartDuplicateGuardAndUnlistedProgramRequestFlow() throws Exception {
        // 1. Register page renders hybrid searchable combobox with fallback trigger & safari footer
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("programSearchInput")))
                .andExpect(content().string(containsString("requestUnlistedTrigger")))
                .andExpect(content().string(containsString("safari-footer")));

        // 2. Smart Duplicate Guard: submitting exact active program name in fallback links directly
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Smart Match Student")
                        .param("email", "smart.match@atc.ac.tz")
                        .param("registrationNumber", "ATC-SM-001")
                        .param("currentYear", "1")
                        .param("requestedProgramName", "bsc in computer science")
                        .param("requestedQualificationLevel", "Bachelor Degree — UQF Level 8")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User smartUser = userRepository.findByEmail("smart.match@atc.ac.tz").orElseThrow();
        assertThat(smartUser.getAcademicProgram()).isNotNull();
        assertThat(smartUser.getAcademicProgram().getCode()).isEqualTo("BCS");
        assertThat(programRequestRepository.findFirstByRequestedByOrderByCreatedAtDesc(smartUser)).isEmpty();

        // 3. Truly unlisted program creates PENDING request, program=null, and notifies Admin
        User admin = userRepository.findByEmail("admin@portal.edu").orElseThrow();
        long adminNotifBefore = notificationRepository.countByRecipientAndReadFlagFalse(admin);

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Unlisted Student")
                        .param("email", "unlisted.student@atc.ac.tz")
                        .param("registrationNumber", "ATC-UNL-001")
                        .param("currentYear", "1")
                        .param("requestedProgramName", "BSc in Robotics Engineering")
                        .param("requestedQualificationLevel", "Bachelor Degree — UQF Level 8")
                        .param("requestedDepartment", "Mechatronics")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User unlisted = userRepository.findByEmail("unlisted.student@atc.ac.tz").orElseThrow();
        assertThat(unlisted.getAcademicProgram()).isNull();
        assertThat(unlisted.getProgram()).isNull();

        ProgramRequest req = programRequestRepository.findFirstByRequestedByOrderByCreatedAtDesc(unlisted).orElseThrow();
        assertThat(req.getStatus()).isEqualTo(ProgramRequestStatus.PENDING);
        assertThat(req.getRequestedName()).isEqualTo("BSc in Robotics Engineering");
        assertThat(notificationRepository.countByRecipientAndReadFlagFalse(admin)).isEqualTo(adminNotifBefore + 1);

        // 4. Admin creates program resolving request -> student assigned & notified
        mockMvc.perform(post("/admin/programs")
                        .with(csrf())
                        .param("code", "BSC-ROB")
                        .param("name", "BSc in Robotics Engineering")
                        .param("department", "Mechatronics")
                        .param("level", AcademicLevel.BACHELOR_DEGREE.name())
                        .param("durationSemesters", "8")
                        .param("requiredCredits", "480")
                        .param("resolveRequestId", req.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/programs"));

        assertThat(programRequestRepository.findById(req.getId()).orElseThrow().getStatus())
                .isEqualTo(ProgramRequestStatus.CREATED);
        assertThat(userRepository.findById(unlisted.getId()).orElseThrow().getAcademicProgram().getCode())
                .isEqualTo("BSC-ROB");
        assertThat(notificationRepository.findByRecipientOrderByCreatedAtDesc(unlisted))
                .anyMatch(n -> n.getTitle().contains("Created & Assigned"));
    }

    @Test
    @Transactional
    @WithMockUser(username = "admin@portal.edu", roles = "ADMIN")
    void adminCanMapAndDismissProgramRequests() throws Exception {
        AcademicProgram bcs = academicProgramRepository.findByCodeIgnoreCase("BCS").orElseThrow();

        // Create two unlisted students
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Map Me")
                        .param("email", "map.me@atc.ac.tz")
                        .param("registrationNumber", "ATC-MAP-1")
                        .param("currentYear", "1")
                        .param("requestedProgramName", "Comp Sci Honours")
                        .param("requestedQualificationLevel", "Bachelor Degree — UQF Level 8")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Dismiss Me")
                        .param("email", "dismiss.me@atc.ac.tz")
                        .param("registrationNumber", "ATC-DIS-1")
                        .param("currentYear", "1")
                        .param("requestedProgramName", "Unknown Mystery Degree")
                        .param("requestedQualificationLevel", "Ordinary Diploma — NTA Level 6")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection());

        User mapUser = userRepository.findByEmail("map.me@atc.ac.tz").orElseThrow();
        ProgramRequest mapReq = programRequestRepository.findFirstByRequestedByOrderByCreatedAtDesc(mapUser).orElseThrow();

        User dismissUser = userRepository.findByEmail("dismiss.me@atc.ac.tz").orElseThrow();
        ProgramRequest dismissReq = programRequestRepository.findFirstByRequestedByOrderByCreatedAtDesc(dismissUser).orElseThrow();

        mockMvc.perform(post("/admin/programs/requests/" + mapReq.getId() + "/map")
                        .with(csrf())
                        .param("programId", bcs.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/programs"));

        assertThat(programRequestRepository.findById(mapReq.getId()).orElseThrow().getStatus())
                .isEqualTo(ProgramRequestStatus.MAPPED);
        assertThat(userRepository.findById(mapUser.getId()).orElseThrow().getAcademicProgram().getCode())
                .isEqualTo("BCS");

        mockMvc.perform(post("/admin/programs/requests/" + dismissReq.getId() + "/dismiss")
                        .with(csrf())
                        .param("adminNote", "Please pick an existing diploma track."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/programs"));

        ProgramRequest dismissed = programRequestRepository.findById(dismissReq.getId()).orElseThrow();
        assertThat(dismissed.getStatus()).isEqualTo(ProgramRequestStatus.DISMISSED);
        assertThat(dismissed.getAdminNote()).isEqualTo("Please pick an existing diploma track.");
        assertThat(notificationRepository.findByRecipientOrderByCreatedAtDesc(dismissUser))
                .anyMatch(n -> n.getMessage().contains("Please pick an existing diploma track."));
    }

    @Test
    @Transactional
    @WithMockUser(username = "pending.prog@atc.ac.tz", roles = "STUDENT")
    void studentWithNullProgramAndPendingRequestRendersAllScreensWithoutNpe() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Pending Program Student")
                        .param("email", "pending.prog@atc.ac.tz")
                        .param("registrationNumber", "ATC-PEND-001")
                        .param("currentYear", "1")
                        .param("requestedProgramName", "BSc in Aerospace Computing")
                        .param("requestedQualificationLevel", "Bachelor Degree — UQF Level 8")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Program Request Pending Review")))
                .andExpect(content().string(containsString("BSc in Aerospace Computing")));

        mockMvc.perform(get("/student/planner"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Program Request Pending Review")))
                .andExpect(content().string(containsString("BSc in Aerospace Computing")));

        mockMvc.perform(get("/student/careers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Backend Software Engineer")));

        mockMvc.perform(get("/student/opportunities"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dynamic Opportunity Board")));

        mockMvc.perform(get("/student/profile"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BSc in Aerospace Computing")))
                .andExpect(content().string(containsString("Pending Review")));
    }

    @Test
    @WithMockUser(username = "student@portal.edu", roles = "STUDENT")
    void studentPagesShowProgramAlignedAndProgramPickBadges() throws Exception {
        mockMvc.perform(get("/student/careers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your Program")));

        mockMvc.perform(get("/student/opportunities"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Program Pick")));
    }
}
