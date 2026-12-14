package com.advising.planner.config;

import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AdvisorSlot;
import com.advising.planner.model.Appointment;
import com.advising.planner.model.AppointmentAuditLog;
import com.advising.planner.model.AppointmentStatus;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.Course;
import com.advising.planner.model.Notification;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.Opportunity;
import com.advising.planner.model.OpportunityType;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.AdvisorSlotRepository;
import com.advising.planner.repository.AppointmentAuditLogRepository;
import com.advising.planner.repository.AppointmentRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.NotificationRepository;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.SkillRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Set;

/**
 * Seeds default demo accounts and sample Computer Science catalog data on application startup.
 * Uses repositories directly because CommandLineRunner executes outside an authenticated security context.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SkillRepository skillRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final OpportunityRepository opportunityRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final StudentContactMethodRepository studentContactMethodRepository;
    private final AdvisorSlotRepository advisorSlotRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentAuditLogRepository appointmentAuditLogRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryLogRepository notificationDeliveryLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            SkillRepository skillRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            OpportunityRepository opportunityRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            StudentContactMethodRepository studentContactMethodRepository,
            AdvisorSlotRepository advisorSlotRepository,
            AppointmentRepository appointmentRepository,
            AppointmentAuditLogRepository appointmentAuditLogRepository,
            NotificationRepository notificationRepository,
            NotificationDeliveryLogRepository notificationDeliveryLogRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.opportunityRepository = opportunityRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.studentContactMethodRepository = studentContactMethodRepository;
        this.advisorSlotRepository = advisorSlotRepository;
        this.appointmentRepository = appointmentRepository;
        this.appointmentAuditLogRepository = appointmentAuditLogRepository;
        this.notificationRepository = notificationRepository;
        this.notificationDeliveryLogRepository = notificationDeliveryLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedAdmin();
        User defaultAdvisor = seedAdvisor();
        User defaultStudent = seedStudent(defaultAdvisor);
        seedAcademicAndCareerCatalog();
        seedStudentPlannerData(defaultStudent);
        seedAdvisingSlotsAndSampleAppointment(defaultAdvisor, defaultStudent);
    }

    private void seedAdmin() {
        String email = "admin@portal.edu";
        if (!userRepository.existsByEmail(email)) {
            User admin = new User(
                    "Portal Administrator",
                    email,
                    passwordEncoder.encode("admin123"),
                    Role.ADMIN
            );
            userRepository.save(admin);
        }
    }

    private User seedAdvisor() {
        String email = "advisor@portal.edu";
        return userRepository.findByEmail(email).orElseGet(() -> {
            User advisor = new User(
                    "Dr. Sarah Jenkins",
                    email,
                    passwordEncoder.encode("advisor123"),
                    Role.ADVISOR
            );
            advisor.setDepartment("Computer Science");
            return userRepository.save(advisor);
        });
    }

    private User seedStudent(User defaultAdvisor) {
        String email = "student@portal.edu";
        User student = userRepository.findByEmail(email).orElseGet(() -> {
            User created = new User(
                    "Alex Rivera",
                    email,
                    passwordEncoder.encode("student123"),
                    Role.STUDENT
            );
            created.setRegistrationNumber("CS-2026-001");
            created.setProgram("BSc Computer Science");
            created.setCurrentYear(2);
            created.setAssignedAdvisor(defaultAdvisor);
            created.setPlanStatus(AcademicPlanStatus.DRAFT);
            created.setRequiredCredits(120);
            return userRepository.save(created);
        });

        if (student.getAssignedAdvisor() == null && defaultAdvisor != null) {
            student.setAssignedAdvisor(defaultAdvisor);
            student = userRepository.save(student);
        }
        return student;
    }

    private void seedAcademicAndCareerCatalog() {
        if (courseRepository.count() == 0 && careerPathRepository.count() == 0) {
            Skill java = findOrCreateSkill("Java", "Technical");
            Skill springBoot = findOrCreateSkill("Spring Boot", "Technical");
            Skill mysql = findOrCreateSkill("MySQL", "Technical");
            Skill dataStructures = findOrCreateSkill("Data Structures", "Technical");
            Skill networking = findOrCreateSkill("Networking", "Technical");
            Skill cybersecurity = findOrCreateSkill("Cybersecurity", "Technical");
            Skill python = findOrCreateSkill("Python", "Analytical");
            Skill uiUx = findOrCreateSkill("UI/UX Design", "Technical");

            Course cs101 = new Course(
                    "CS101",
                    "Introduction to Programming",
                    "Foundational programming concepts, control flow, modular functions, and object-oriented basics.",
                    3,
                    "Semester 1",
                    "Core"
            );
            cs101.setSkills(Set.of(java, python));
            cs101 = courseRepository.save(cs101);

            Course cs201 = new Course(
                    "CS201",
                    "Data Structures and Algorithms",
                    "Linear and non-linear data structures, recursion, sorting, searching, and asymptotic complexity.",
                    4,
                    "Semester 2",
                    "Core"
            );
            cs201.setPrerequisites(Set.of(cs101));
            cs201.setSkills(Set.of(java, dataStructures));
            cs201 = courseRepository.save(cs201);

            Course cs205 = new Course(
                    "CS205",
                    "Database Systems",
                    "Relational database modeling, normalization, SQL querying, indexing, and transaction integrity.",
                    3,
                    "Semester 1",
                    "Core"
            );
            cs205.setPrerequisites(Set.of(cs101));
            cs205.setSkills(Set.of(mysql));
            cs205 = courseRepository.save(cs205);

            Course cs210 = new Course(
                    "CS210",
                    "Applied Statistics & Data Analytics",
                    "Probability distributions, hypothesis testing, regression analysis, and exploratory data pipelines.",
                    3,
                    "Semester 2",
                    "Core"
            );
            cs210.setPrerequisites(Set.of(cs101));
            cs210.setSkills(Set.of(python, mysql));
            cs210 = courseRepository.save(cs210);

            Course cs301 = new Course(
                    "CS301",
                    "Backend Web Development",
                    "Enterprise RESTful and MVC web architecture with Spring Boot, JPA persistence, and UI integration.",
                    4,
                    "Semester 1",
                    "Elective"
            );
            cs301.setPrerequisites(Set.of(cs201, cs205));
            cs301.setSkills(Set.of(java, springBoot, mysql, uiUx));
            cs301 = courseRepository.save(cs301);

            Course cs320 = new Course(
                    "CS320",
                    "Computer Networks & Security",
                    "TCP/IP protocol suite, network defense, cryptography essentials, and vulnerability assessment.",
                    3,
                    "Semester 2",
                    "Elective"
            );
            cs320.setPrerequisites(Set.of(cs201));
            cs320.setSkills(Set.of(networking, cybersecurity));
            cs320 = courseRepository.save(cs320);

            CareerPath backendEngineer = new CareerPath(
                    "Backend Software Engineer",
                    "Designs scalable APIs, microservices, and transactional data layers for enterprise web platforms.",
                    "$75,000 - $115,000 / yr",
                    "High"
            );
            backendEngineer.setRequiredSkills(Set.of(java, springBoot, mysql, dataStructures));
            backendEngineer.setRecommendedCourses(Set.of(cs101, cs201, cs205, cs301));
            careerPathRepository.save(backendEngineer);

            CareerPath dataAnalyst = new CareerPath(
                    "Data Analyst",
                    "Transforms institutional and product datasets into actionable dashboards, forecasts, and KPI reports.",
                    "$65,000 - $98,000 / yr",
                    "Growing"
            );
            dataAnalyst.setRequiredSkills(Set.of(python, mysql, dataStructures));
            dataAnalyst.setRecommendedCourses(Set.of(cs101, cs205, cs210));
            careerPathRepository.save(dataAnalyst);

            CareerPath securitySpecialist = new CareerPath(
                    "Cybersecurity Specialist",
                    "Protects enterprise infrastructure, monitors network threats, and enforces secure engineering practices.",
                    "$80,000 - $125,000 / yr",
                    "High"
            );
            securitySpecialist.setRequiredSkills(Set.of(networking, cybersecurity, python));
            securitySpecialist.setRecommendedCourses(Set.of(cs101, cs201, cs320));
            careerPathRepository.save(securitySpecialist);

            if (opportunityRepository.count() == 0) {
                Opportunity backendIntern = new Opportunity(
                        "Backend Software Engineering Intern",
                        "NMB Bank Digital Innovation Lab",
                        OpportunityType.INTERNSHIP,
                        "Arusha / Hybrid",
                        LocalDate.now().plusMonths(2),
                        "Collaborate with platform engineers to build Spring Boot microservices and MySQL integrations.",
                        "https://careers.portal.edu/opportunities/backend-intern"
                );
                backendIntern.setRequiredSkills(Set.of(java, springBoot, mysql));
                opportunityRepository.save(backendIntern);

                Opportunity dataIntern = new Opportunity(
                        "Data Analytics & BI Intern",
                        "Vodacom Tech Hub",
                        OpportunityType.INTERNSHIP,
                        "Remote",
                        LocalDate.now().plusMonths(3),
                        "Analyze operational metrics in Python and SQL to support executive decision dashboards.",
                        "https://careers.portal.edu/opportunities/data-analytics-intern"
                );
                dataIntern.setRequiredSkills(Set.of(python, mysql));
                opportunityRepository.save(dataIntern);

                Opportunity securityResearch = new Opportunity(
                        "AI Network Intrusion Detection Capstone",
                        "University Cybersecurity Research Lab",
                        OpportunityType.RESEARCH,
                        "Arusha Campus",
                        LocalDate.now().plusMonths(4),
                        "Research packet-level anomaly detection pipelines using Python and network telemetry.",
                        "https://research.portal.edu/security-capstone"
                );
                securityResearch.setRequiredSkills(Set.of(networking, cybersecurity, python));
                opportunityRepository.save(securityResearch);
            }
        }
    }

    private void seedStudentPlannerData(User student) {
        if (student == null) {
            return;
        }

        if (student.getTargetCareer() == null) {
            careerPathRepository.findByTitleIgnoreCase("Backend Software Engineer")
                    .ifPresent(career -> {
                        student.setTargetCareer(career);
                        if (student.getPlanStatus() == null) {
                            student.setPlanStatus(AcademicPlanStatus.DRAFT);
                        }
                        if (student.getRequiredCredits() == null) {
                            student.setRequiredCredits(120);
                        }
                        userRepository.save(student);
                    });
        }

        if (studentCoursePlanRepository.countByStudent(student) == 0) {
            courseRepository.findByCodeIgnoreCase("CS101").ifPresent(cs101 ->
                    studentCoursePlanRepository.save(
                            new StudentCoursePlan(student, cs101, 1, PlanCourseStatus.COMPLETED, "A")));
            courseRepository.findByCodeIgnoreCase("CS205").ifPresent(cs205 ->
                    studentCoursePlanRepository.save(
                            new StudentCoursePlan(student, cs205, 2, PlanCourseStatus.COMPLETED, "B+")));
            courseRepository.findByCodeIgnoreCase("CS201").ifPresent(cs201 ->
                    studentCoursePlanRepository.save(
                            new StudentCoursePlan(student, cs201, 3, PlanCourseStatus.IN_PROGRESS, null)));
            courseRepository.findByCodeIgnoreCase("CS210").ifPresent(cs210 ->
                    studentCoursePlanRepository.save(
                            new StudentCoursePlan(student, cs210, 4, PlanCourseStatus.PLANNED, null)));
        }

        if (studentContactMethodRepository.countByStudent(student) == 0) {
            StudentContactMethod primaryEmail = new StudentContactMethod(
                    student,
                    ContactType.EMAIL,
                    student.getEmail(),
                    true,
                    true,
                    LocalDateTime.now(),
                    null
            );
            studentContactMethodRepository.save(primaryEmail);
        }
    }

    private void seedAdvisingSlotsAndSampleAppointment(User advisor, User student) {
        if (advisor == null || student == null) {
            return;
        }
        if (advisorSlotRepository.countByAdvisor(advisor) == 0) {
            ZonedDateTime baseDate = ZonedDateTime.now(ZoneOffset.UTC)
                    .withHour(10)
                    .withMinute(0)
                    .withSecond(0)
                    .withNano(0);

            AdvisorSlot slot1 = new AdvisorSlot(advisor, baseDate.plusDays(1), baseDate.plusDays(1).plusMinutes(30), "Room B-204");
            slot1.setBooked(true);
            slot1 = advisorSlotRepository.save(slot1);

            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(2).withHour(14),
                    baseDate.plusDays(2).withHour(14).plusMinutes(30),
                    "https://meet.google.com/edupath-cs-advising"
            ));
            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(3).withHour(11),
                    baseDate.plusDays(3).withHour(11).plusMinutes(30),
                    "Room B-204"
            ));
            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(5).withHour(15),
                    baseDate.plusDays(5).withHour(15).plusMinutes(30),
                    "https://meet.google.com/edupath-cs-advising"
            ));
            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(6).withHour(9),
                    baseDate.plusDays(6).withHour(9).plusMinutes(30),
                    "Room B-204"
            ));

            if (appointmentRepository.countByAdvisor(advisor) == 0) {
                ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
                Appointment confirmedSample = new Appointment(
                        student,
                        advisor,
                        slot1,
                        AppointmentStatus.CONFIRMED,
                        "Semester 4 Course Selection & Career Alignment",
                        "Discuss CS301 Backend Web Development and summer internship readiness.",
                        "Looking forward to reviewing your Spring Boot track.",
                        now.minusHours(2)
                );
                confirmedSample = appointmentRepository.save(confirmedSample);

                appointmentAuditLogRepository.save(new AppointmentAuditLog(
                        confirmedSample,
                        student.getEmail(),
                        null,
                        AppointmentStatus.PENDING,
                        "Student requested advising appointment.",
                        now.minusHours(2)
                ));
                appointmentAuditLogRepository.save(new AppointmentAuditLog(
                        confirmedSample,
                        advisor.getEmail(),
                        AppointmentStatus.PENDING,
                        AppointmentStatus.CONFIRMED,
                        "Looking forward to reviewing your Spring Boot track.",
                        now.minusHours(1)
                ));

                if (notificationRepository.count() == 0) {
                    notificationRepository.save(new Notification(
                            student,
                            "Advising Session Confirmed",
                            "Your session 'Semester 4 Course Selection & Career Alignment' with Dr. Sarah Jenkins is confirmed in Room B-204.",
                            "/student/advising",
                            false,
                            now.minusHours(1)
                    ));
                }
                if (notificationDeliveryLogRepository.count() == 0) {
                    notificationDeliveryLogRepository.save(new NotificationDeliveryLog(
                            student.getEmail(),
                            "IN_APP",
                            student.getEmail(),
                            "Advising Session Confirmed",
                            "Confirmed session with Dr. Sarah Jenkins in Room B-204.",
                            "SENT",
                            now.minusHours(1)
                    ));
                    notificationDeliveryLogRepository.save(new NotificationDeliveryLog(
                            student.getEmail(),
                            "EMAIL",
                            student.getEmail(),
                            "Advising Session Confirmed",
                            "Your advising appointment with Dr. Sarah Jenkins has been confirmed.",
                            "SIMULATED_SENT",
                            now.minusHours(1)
                    ));
                }
            }
        }
    }

    private Skill findOrCreateSkill(String name, String category) {
        return skillRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> skillRepository.save(new Skill(name, category)));
    }
}
