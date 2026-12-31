package com.advising.planner.config;

import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.AdvisorProfile;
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
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.AdvisorProfileRepository;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Seeds default demo accounts, AdvisorProfile, Tanzanian AcademicProgram records,
 * Computer Science catalog data, and sample advising sessions on startup.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final Set<String> NON_ACTIVE_STATUSES = Set.of(
            "PENDING_APPROVAL", "DEACTIVATED", "RETIRED", "REJECTED"
    );

    private final UserRepository userRepository;
    private final AdvisorProfileRepository advisorProfileRepository;
    private final AcademicProgramRepository academicProgramRepository;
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
            AdvisorProfileRepository advisorProfileRepository,
            AcademicProgramRepository academicProgramRepository,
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
        this.advisorProfileRepository = advisorProfileRepository;
        this.academicProgramRepository = academicProgramRepository;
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
        seedAcademicAndCareerCatalog();
        seedAcademicPrograms();
        User defaultStudent = seedStudent(defaultAdvisor);
        reconcileExistingAccounts();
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
            admin.setEnabled(true);
            admin.setAccountStatus("ACTIVE");
            userRepository.save(admin);
        }
    }

    private User seedAdvisor() {
        String email = "advisor@portal.edu";
        User advisor = userRepository.findByEmail(email).orElseGet(() -> {
            User created = new User(
                    "Dr. Sarah Jenkins",
                    email,
                    passwordEncoder.encode("advisor123"),
                    Role.ADVISOR
            );
            created.setDepartment("Computer Science");
            created.setEnabled(true);
            created.setAccountStatus("ACTIVE");
            return userRepository.save(created);
        });

        if (advisorProfileRepository.findByUser(advisor).isEmpty()) {
            AdvisorProfile profile = new AdvisorProfile(
                    advisor,
                    "Lecturer",
                    "Lecturer at Arusha Technical College (ATC)",
                    "MSc in Computer Science",
                    7,
                    "Software Engineering & Intelligent Systems",
                    "Academic advisor specializing in enterprise software architecture, database engineering, and Tanzanian ICT career readiness.",
                    null,
                    "APPROVED"
            );
            advisorProfileRepository.save(profile);
        }

        return advisor;
    }

    private User seedStudent(User defaultAdvisor) {
        String email = "student@portal.edu";
        AcademicProgram bcsProgram = academicProgramRepository.findByCodeIgnoreCase("BCS").orElse(null);

        User student = userRepository.findByEmail(email).orElseGet(() -> {
            User created = new User(
                    "Alex Rivera",
                    email,
                    passwordEncoder.encode("student123"),
                    Role.STUDENT
            );
            created.setRegistrationNumber("CS-2026-001");
            created.setAcademicProgram(bcsProgram);
            created.setProgram(bcsProgram != null ? bcsProgram.getName() : "BSc in Computer Science");
            created.setAcademicLevel(AcademicLevel.BACHELOR_DEGREE);
            created.setCurrentYear(2);
            created.setAssignedAdvisor(defaultAdvisor);
            created.setPlanStatus(AcademicPlanStatus.DRAFT);
            created.setRequiredCredits(bcsProgram != null ? bcsProgram.getRequiredCredits() : 360);
            created.setEnabled(true);
            created.setAccountStatus("ACTIVE");
            return userRepository.save(created);
        });

        boolean changed = false;
        if (student.getAssignedAdvisor() == null && defaultAdvisor != null) {
            student.setAssignedAdvisor(defaultAdvisor);
            changed = true;
        }
        if (student.getAcademicProgram() == null && bcsProgram != null) {
            student.setAcademicProgram(bcsProgram);
            student.setProgram(bcsProgram.getName());
            student.setAcademicLevel(bcsProgram.getLevel());
            student.setRequiredCredits(bcsProgram.getRequiredCredits());
            changed = true;
        }
        if (changed) {
            student = userRepository.save(student);
        }
        return student;
    }

    private void reconcileExistingAccounts() {
        reconcileDemoAccount("admin@portal.edu", "admin123");
        reconcileDemoAccount("advisor@portal.edu", "advisor123");
        reconcileDemoAccount("student@portal.edu", "student123");

        for (User user : userRepository.findAll()) {
            String status = user.getAccountStatus();
            boolean isBlockedStatus = status != null && NON_ACTIVE_STATUSES.contains(status.trim().toUpperCase());
            if (!isBlockedStatus) {
                boolean dirty = false;
                if (!user.isEnabled()) {
                    user.setEnabled(true);
                    dirty = true;
                }
                if (!"ACTIVE".equals(status)) {
                    user.setAccountStatus("ACTIVE");
                    dirty = true;
                }
                if (dirty) {
                    userRepository.saveAndFlush(user);
                }
            }
        }
    }

    private void reconcileDemoAccount(String email, String expectedPassword) {
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            log.warn("[Auth Verification] Demo account '{}' was not found in database!", email);
            return;
        }
        boolean dirty = false;
        if (!user.isEnabled()) {
            user.setEnabled(true);
            dirty = true;
        }
        if (!"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
            user.setAccountStatus("ACTIVE");
            dirty = true;
        }
        if (user.getPassword() == null || !passwordEncoder.matches(expectedPassword, user.getPassword())) {
            user.setPassword(passwordEncoder.encode(expectedPassword));
            dirty = true;
        }
        if (dirty) {
            user = userRepository.saveAndFlush(user);
        }
        boolean passwordMatches = passwordEncoder.matches(expectedPassword, user.getPassword());
        log.info("[Auth Verification] {} -> enabled={}, accountStatus={}, role={}, passwordMatches={}",
                user.getEmail(), user.isEnabled(), user.getAccountStatus(), user.getRole(), passwordMatches);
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
        seedAdditionalElectiveCourses();
    }

    private void seedAdditionalElectiveCourses() {
        Skill java = findOrCreateSkill("Java", "Technical");
        Skill springBoot = findOrCreateSkill("Spring Boot", "Technical");
        Skill dataStructures = findOrCreateSkill("Data Structures", "Technical");
        Skill networking = findOrCreateSkill("Networking", "Technical");
        Skill python = findOrCreateSkill("Python", "Analytical");
        Skill uiUx = findOrCreateSkill("UI/UX Design", "Technical");
        Skill cloudDevOps = findOrCreateSkill("Cloud & DevOps", "Technical");
        Skill machineLearning = findOrCreateSkill("Machine Learning", "Analytical");

        Course cs201 = courseRepository.findByCodeIgnoreCase("CS201").orElse(null);
        Course cs205 = courseRepository.findByCodeIgnoreCase("CS205").orElse(null);
        Course cs210 = courseRepository.findByCodeIgnoreCase("CS210").orElse(null);
        Course cs301 = courseRepository.findByCodeIgnoreCase("CS301").orElse(null);

        if (courseRepository.findByCodeIgnoreCase("CS315").isEmpty()) {
            Course cs315 = new Course(
                    "CS315",
                    "Mobile Application Development",
                    "Cross-platform mobile UI architecture, REST client integration, offline storage, and Android deployment.",
                    3,
                    "Semester 1",
                    "Elective"
            );
            cs315.setPrerequisites(nonNullSet(cs201));
            cs315.setSkills(nonNullSet(java, uiUx));
            courseRepository.save(cs315);
        }

        if (courseRepository.findByCodeIgnoreCase("CS330").isEmpty()) {
            Course cs330 = new Course(
                    "CS330",
                    "Cloud Computing & DevOps",
                    "Containerized deployments, CI/CD pipelines, distributed cloud storage, and resilient Spring Boot operations.",
                    4,
                    "Semester 2",
                    "Elective"
            );
            cs330.setPrerequisites(nonNullSet(cs205));
            cs330.setSkills(nonNullSet(springBoot, networking, cloudDevOps));
            courseRepository.save(cs330);
        }

        if (courseRepository.findByCodeIgnoreCase("CS340").isEmpty()) {
            Course cs340 = new Course(
                    "CS340",
                    "Machine Learning Foundations",
                    "Supervised and unsupervised learning algorithms, feature engineering, and predictive modeling in Python.",
                    4,
                    "Semester 1",
                    "Elective"
            );
            cs340.setPrerequisites(nonNullSet(cs210));
            cs340.setSkills(nonNullSet(python, dataStructures, machineLearning));
            courseRepository.save(cs340);
        }

        if (courseRepository.findByCodeIgnoreCase("CS405").isEmpty()) {
            Course cs405 = new Course(
                    "CS405",
                    "Software Architecture & Capstone",
                    "System design patterns, microservices governance, UI prototyping, and industry capstone delivery.",
                    4,
                    "Semester 2",
                    "Elective"
            );
            cs405.setPrerequisites(nonNullSet(cs301));
            cs405.setSkills(nonNullSet(java, springBoot, uiUx));
            courseRepository.save(cs405);
        }
    }

    private void seedAcademicPrograms() {
        Course cs101 = courseRepository.findByCodeIgnoreCase("CS101").orElse(null);
        Course cs201 = courseRepository.findByCodeIgnoreCase("CS201").orElse(null);
        Course cs205 = courseRepository.findByCodeIgnoreCase("CS205").orElse(null);
        Course cs210 = courseRepository.findByCodeIgnoreCase("CS210").orElse(null);
        Course cs301 = courseRepository.findByCodeIgnoreCase("CS301").orElse(null);
        Course cs315 = courseRepository.findByCodeIgnoreCase("CS315").orElse(null);
        Course cs320 = courseRepository.findByCodeIgnoreCase("CS320").orElse(null);
        Course cs330 = courseRepository.findByCodeIgnoreCase("CS330").orElse(null);
        Course cs340 = courseRepository.findByCodeIgnoreCase("CS340").orElse(null);
        Course cs405 = courseRepository.findByCodeIgnoreCase("CS405").orElse(null);

        CareerPath backend = careerPathRepository.findByTitleIgnoreCase("Backend Software Engineer").orElse(null);
        CareerPath analyst = careerPathRepository.findByTitleIgnoreCase("Data Analyst").orElse(null);
        CareerPath security = careerPathRepository.findByTitleIgnoreCase("Cybersecurity Specialist").orElse(null);

        List<Opportunity> allOpps = opportunityRepository.findAllByOrderByDeadlineAscTitleAsc();
        Opportunity backendIntern = allOpps.stream()
                .filter(o -> o.getTitle() != null && o.getTitle().contains("Backend Software"))
                .findFirst().orElse(null);
        Opportunity dataIntern = allOpps.stream()
                .filter(o -> o.getTitle() != null && o.getTitle().contains("Data Analytics"))
                .findFirst().orElse(null);
        Opportunity securityResearch = allOpps.stream()
                .filter(o -> o.getTitle() != null && o.getTitle().contains("Intrusion Detection"))
                .findFirst().orElse(null);

        upsertProgram("BCS", "BSc in Computer Science", AcademicLevel.BACHELOR_DEGREE, "Computer Science", 6, 360,
                "Core undergraduate program covering software engineering, databases, algorithms, networking, and AI.",
                nonNullSet(cs101, cs201, cs205, cs210, cs301, cs315, cs320, cs330, cs340, cs405),
                nonNullSet(backend, analyst, security),
                nonNullSet(backendIntern, dataIntern, securityResearch));

        upsertProgram("ODCS", "Ordinary Diploma in Computer Science (NTA 6)", AcademicLevel.ORDINARY_DIPLOMA, "Computer Science", 4, 240,
                "Practical NTA Level 6 diploma emphasizing programming foundations, databases, and web/mobile delivery.",
                nonNullSet(cs101, cs201, cs205, cs301, cs315),
                nonNullSet(backend, analyst),
                nonNullSet(backendIntern));

        upsertProgram("BIT", "BSc in Information Technology", AcademicLevel.BACHELOR_DEGREE, "Information Technology", 6, 360,
                "Applied computing program combining enterprise IT systems, cloud infrastructure, and cybersecurity.",
                nonNullSet(cs101, cs205, cs210, cs301, cs315, cs320, cs330),
                nonNullSet(backend, analyst, security),
                nonNullSet(backendIntern, dataIntern));

        upsertProgram("BSE", "BSc in Software Engineering", AcademicLevel.BACHELOR_DEGREE, "Software Engineering", 6, 360,
                "Specialized degree focused on software architecture, testing, DevOps, and large-scale engineering.",
                nonNullSet(cs101, cs201, cs205, cs301, cs315, cs330, cs405),
                nonNullSet(backend),
                nonNullSet(backendIntern));

        upsertProgram("BTE", "BSc in Telecommunications Engineering", AcademicLevel.BACHELOR_DEGREE, "Telecommunications & Networks", 6, 360,
                "Engineering track spanning network protocols, cloud connectivity, and network security defense.",
                nonNullSet(cs101, cs201, cs320, cs330),
                nonNullSet(security),
                nonNullSet(securityResearch));

        upsertProgram("BAF", "Bachelor of Accounting & Finance", AcademicLevel.BACHELOR_DEGREE, "Accounting & Finance", 6, 360,
                "Business and quantitative program integrating accounting principles with data analytics.",
                nonNullSet(cs101, cs205, cs210),
                nonNullSet(analyst),
                nonNullSet(dataIntern));

        upsertProgram("BENG-EE", "BEng in Electrical Engineering", AcademicLevel.BACHELOR_DEGREE, "Electrical Engineering", 8, 480,
                "Four-year engineering degree covering power systems, electronics, control, and computing foundations.",
                nonNullSet(cs101, cs210),
                nonNullSet(analyst),
                nonNullSet());
    }

    private void upsertProgram(
            String code,
            String name,
            AcademicLevel level,
            String department,
            int durationSemesters,
            int requiredCredits,
            String description,
            Set<Course> courses,
            Set<CareerPath> careers,
            Set<Opportunity> opportunities) {
        AcademicProgram existing = academicProgramRepository.findByCodeIgnoreCase(code).orElse(null);
        if (existing != null) {
            boolean dirty = false;
            if (existing.getDurationSemesters() == null || existing.getDurationSemesters() <= 0) {
                existing.setDurationSemesters(durationSemesters);
                dirty = true;
            }
            if ((existing.getDescription() == null || existing.getDescription().isBlank()) && description != null) {
                existing.setDescription(description);
                dirty = true;
            }
            if (existing.getCourses().isEmpty() && !courses.isEmpty()) {
                existing.setCourses(courses);
                dirty = true;
            } else if (!"BAF".equalsIgnoreCase(code) && courses.size() > existing.getCourses().size()) {
                Set<Course> merged = new LinkedHashSet<>(existing.getCourses());
                if (merged.addAll(courses)) {
                    existing.setCourses(merged);
                    dirty = true;
                }
            }
            if (existing.getCareerPaths().isEmpty() && !careers.isEmpty()) {
                existing.setCareerPaths(careers);
                dirty = true;
            }
            if (existing.getOpportunities().isEmpty() && !opportunities.isEmpty()) {
                existing.setOpportunities(opportunities);
                dirty = true;
            }
            if (dirty) {
                academicProgramRepository.save(existing);
            }
            return;
        }
        AcademicProgram program = new AcademicProgram(code, name, level, department, requiredCredits);
        program.setDurationSemesters(durationSemesters);
        program.setDescription(description);
        program.setActive(true);
        program.setCourses(courses);
        program.setCareerPaths(careers);
        program.setOpportunities(opportunities);
        academicProgramRepository.save(program);
    }

    @SafeVarargs
    private <T> Set<T> nonNullSet(T... items) {
        Set<T> set = new LinkedHashSet<>();
        for (T item : items) {
            if (item != null) {
                set.add(item);
            }
        }
        return set;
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
                            student.setRequiredCredits(360);
                        }
                        userRepository.save(student);
                    });
        }

        reconcileDemoStudentCourses(student);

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

            AdvisorSlot slot1 = new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(1),
                    baseDate.plusDays(1).plusMinutes(30),
                    "In-Person",
                    "Room B-204 (ATC ICT Block)",
                    null,
                    null,
                    null
            );
            slot1.setBooked(true);
            slot1 = advisorSlotRepository.save(slot1);

            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(2).withHour(14),
                    baseDate.plusDays(2).withHour(14).plusMinutes(30),
                    "Google Meet",
                    "https://meet.google.com/edupath-cs-advising",
                    "https://meet.google.com/edupath-cs-advising",
                    "edupath-cs-advising",
                    "ATC2026"
            ));
            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(3).withHour(11),
                    baseDate.plusDays(3).withHour(11).plusMinutes(30),
                    "In-Person",
                    "Room B-204 (ATC ICT Block)",
                    null,
                    null,
                    null
            ));
            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(5).withHour(15),
                    baseDate.plusDays(5).withHour(15).plusMinutes(30),
                    "Zoom",
                    "https://zoom.us/j/94582104410",
                    "https://zoom.us/j/94582104410",
                    "945 8210 4410",
                    "EDU2026"
            ));
            advisorSlotRepository.save(new AdvisorSlot(
                    advisor,
                    baseDate.plusDays(6).withHour(9),
                    baseDate.plusDays(6).withHour(9).plusMinutes(30),
                    "In-Person",
                    "Room B-204 (ATC ICT Block)",
                    null,
                    null,
                    null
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
                            "Your session 'Semester 4 Course Selection & Career Alignment' with Dr. Sarah Jenkins is confirmed in Room B-204 (ATC ICT Block).",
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
                            "Confirmed session with Dr. Sarah Jenkins in Room B-204 (ATC ICT Block).",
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

    private void reconcileDemoStudentCourses(User student) {
        List<StudentCoursePlan> existingPlans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student);
        Map<String, StudentCoursePlan> existingByCode = new LinkedHashMap<>();

        for (StudentCoursePlan plan : existingPlans) {
            if (plan.getCourse() == null || plan.getCourse().getCode() == null) {
                continue;
            }
            String code = plan.getCourse().getCode().toUpperCase();
            if ("CS301".equals(code) || "CS320".equals(code)) {
                studentCoursePlanRepository.delete(plan);
            } else {
                existingByCode.putIfAbsent(code, plan);
            }
        }
        studentCoursePlanRepository.flush();

        upsertDemoPlanCourse(student, existingByCode, "CS101", 1, PlanCourseStatus.COMPLETED, "A");
        upsertDemoPlanCourse(student, existingByCode, "CS205", 2, PlanCourseStatus.COMPLETED, "B+");
        upsertDemoPlanCourse(student, existingByCode, "CS201", 3, PlanCourseStatus.IN_PROGRESS, null);
        upsertDemoPlanCourse(student, existingByCode, "CS210", 4, PlanCourseStatus.PLANNED, null);
        studentCoursePlanRepository.flush();
    }

    private void upsertDemoPlanCourse(
            User student,
            Map<String, StudentCoursePlan> existingByCode,
            String courseCode,
            int semesterNumber,
            PlanCourseStatus status,
            String grade) {
        Course course = courseRepository.findByCodeIgnoreCase(courseCode).orElse(null);
        if (course == null) {
            return;
        }
        StudentCoursePlan plan = existingByCode.get(courseCode.toUpperCase());
        if (plan == null) {
            studentCoursePlanRepository.save(
                    new StudentCoursePlan(student, course, semesterNumber, status, grade));
            return;
        }
        boolean dirty = false;
        if (!Integer.valueOf(semesterNumber).equals(plan.getSemesterNumber())) {
            plan.setSemesterNumber(semesterNumber);
            dirty = true;
        }
        if (plan.getStatus() != status) {
            plan.setStatus(status);
            dirty = true;
        }
        if (grade == null ? plan.getGrade() != null : !grade.equals(plan.getGrade())) {
            plan.setGrade(grade);
            dirty = true;
        }
        if (dirty) {
            studentCoursePlanRepository.save(plan);
        }
    }

    private Skill findOrCreateSkill(String name, String category) {
        return skillRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> skillRepository.save(new Skill(name, category)));
    }
}
