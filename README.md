# EduPath — Web-Based Interactive Student Academic Advising and Career Path Planner

## Project Overview

EduPath is a modern university advising and career-readiness platform built with Spring Boot and Thymeleaf, featuring a clean Workday Student-inspired interface. It connects interactive multi-semester degree planning, automated prerequisite validation, and career path mapping with structured academic advising workflows. The system serves **Students**, **Academic Advisors**, and **Admins** through dedicated role-based portals.

---

## Tech Stack

- **Language:** Java 27
- **Framework:** Spring Boot 4.2.0
- **Security:** Spring Security (BCrypt password hashing & role-based access control)
- **Persistence:** Spring Data JPA / Hibernate (`JpaSpecificationExecutor` & `@Version` optimistic locking)
- **Messaging & Async:** Spring `@EnableAsync` + `@TransactionalEventListener` (`spring-boot-starter-mail` with simulated SMTP fallback)
- **Templating & UI:** Thymeleaf + Centralized CSS (`Inter` typography) + Chart.js 4
- **Database:** MySQL
- **Build Tool:** Maven (Maven Wrapper `mvnw`)

---

## Prerequisites

Ensure the following tools are installed and running before starting the application locally:

- **JDK 27**
- **MySQL Server** (running on `localhost:3306`)
- **Git**

---

## Local Setup & Running the App (Windows PowerShell)

1. **Clone the repository:**
   ```powershell
   git clone https://github.com/mukhsinibrahim/edupath.git
   cd edupath
   ```

2. **Create the MySQL database:**
   Run the following SQL command in your MySQL client:
   ```sql
   CREATE DATABASE IF NOT EXISTS academic_advising_db;
   ```

3. **Configure your MySQL password:**
   `academic-advising-planner/src/main/resources/application.properties` uses `DB_PASSWORD` (defaulting to `1234`). Override it in PowerShell if your local MySQL `root` password differs:
   ```powershell
   $env:DB_PASSWORD="your_mysql_password"
   ```

4. **Navigate into the inner project folder and run the application:**
   ```powershell
   cd academic-advising-planner
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.jvmArguments=-Xmx512m"
   ```

5. **Open the application in your browser:**
   Navigate to [http://localhost:8080](http://localhost:8080).

---

## Demo Credentials & Seeded Data

On startup, `DataSeeder` automatically creates three demo accounts if they do not already exist (assigning `Dr. Sarah Jenkins` as the default advisor for `Alex Rivera`), and seeds sample Computer Science catalog data when the `courses` and `career_paths` tables are empty:

| Role | Email | Password | Dashboard Route | Details |
| :--- | :--- | :--- | :--- | :--- |
| **Admin** | `admin@portal.edu` | `admin123` | `/admin/dashboard` | System Administration |
| **Advisor** | `advisor@portal.edu` | `advisor123` | `/advisor/dashboard` | Department: Computer Science |
| **Student** | `student@portal.edu` | `student123` | `/student/dashboard` | Reg No: `CS-2026-001` • BSc Computer Science (Year 2) |

**Seeded Academic & Career Catalog:**
- **8 Skills:** Java, Spring Boot, MySQL, Data Structures, Networking, Cybersecurity, Python, UI/UX Design.
- **6 Courses:** `CS101` → `CS201` / `CS205` / `CS210` → `CS301` & `CS320` with prerequisite chains and mapped skills.
- **3 Career Paths:** Backend Software Engineer, Data Analyst, and Cybersecurity Specialist.
- **3 Opportunities:** 2 Internships and 1 Research/Capstone Project.

**Seeded Student Academic History (`student@portal.edu`):**
- **Course Plan (Semesters 1–4):** `CS101` (Completed, Grade `A`), `CS205` (Completed, Grade `B+`), `CS201` (In Progress), and `CS210` (Planned) — yielding a **3.75 GPA**, **6 / 120 earned credits**, and **DRAFT** plan status.
- **Target Career:** `Backend Software Engineer` (**75% skill match**; missing `Spring Boot`).
- **Contact Channel:** Verified primary `EMAIL` contact (`student@portal.edu`).

**Seeded Advising Schedule & Notifications (`advisor@portal.edu` & `student@portal.edu`):**
- **5 Upcoming UTC Advising Slots:** 4 open slots (mix of `Room B-204` and Google Meet) and 1 booked slot over the next 6 days.
- **Sample Confirmed Appointment:** `Semester 4 Course Selection & Career Alignment` (`CONFIRMED`) for `Alex Rivera` with `Dr. Sarah Jenkins`, pre-populated with immutable `AppointmentAuditLog` entries, an initial unread in-app notification, and sample `IN_APP` / `EMAIL` entries in the Notification Delivery Outbox.

---

## Implemented Features (Milestones 1–4)

- **Role-Based Authentication, Ownership, Privacy Masking & Error Handling:** Form login, BCrypt password hashing, student self-registration, route-level access control (`/student/**`, `/api/student/**`, `/advisor/**`, `/api/advisor/**`, `/admin/**`), `@EnableMethodSecurity` with `@PreAuthorize("hasRole('ADMIN')")`, `@PreAuthorize("hasRole('STUDENT')")`, and `@PreAuthorize("hasRole('ADVISOR')")`, service-layer ownership checks (`SecurityContextHolder`), advisor-side masking of student phone/WhatsApp values (e.g., `+255 7XX *** 678`), and a custom Workday-styled `error.html` page.
- **DTO-Driven Admin Management Screens (Milestone 2):**
  - `/admin/dashboard` — Live KPI cards (Students, Advisors, Courses, Career Paths), quick actions, and account directory.
  - `/admin/courses` — Course catalog CRUD with search, duplicate-code/self-prerequisite/cycle validation, and a collapsible **Manage Skills** drawer with safe in-use deletion checks.
  - `/admin/careers` — Career Path CRUD with demand levels, salary benchmarks, required skills, and recommended courses.
  - `/admin/opportunities` — Internship, Project, and Research opportunity CRUD with deadlines and required skill tags.
  - `/admin/users` — Tabbed **Advisors** (create advisor accounts with `ROLE_ADVISOR` enforced server-side) and **Students** (inline advisor assignment) management.
- **DTO-Driven Student Portal & Analytics (Milestone 3):**
  - `/student/dashboard` & `GET /api/student/progress` — Workday-style "Awaiting Your Action" banner (plan status, advisor feedback, and unverified contact alerts), 4 live KPI cards (Cumulative GPA, Credits Earned, Target Career & Skill Match %, Advising Status), and **Chart.js** visualizations (**Degree Credits Doughnut** and **Career Skill Readiness Horizontal Bar**).
  - `/student/planner` & `POST /api/student/what-if` — Multi-semester degree roadmap (Semesters 1–8), prerequisite and duplicate validation, plan submission (`PENDING_APPROVAL`) with automatic reset to `DRAFT` when edited after approval, filterable course catalog, and a read-only **Java Streams "What-If" Scenario Simulator** modal.
  - `/student/profile` — Academic transcript & GPA points table, opted-in multi-channel contact preferences (`PHONE_SMS`, `WHATSAPP`, `EMAIL`) with 6-digit demo OTP verification, active toggle/delete controls, and a BCrypt change-password form.
- **Career Path Explorer, Opportunity Board, Advising & Multi-Channel Notifications (Milestone 4):**
  - `/student/careers` — Career Path Explorer cards showing demand level, salary range, color-coded acquired vs. missing skills, readiness progress bars, and **Set as Target Career**, paired with the **Rule-Based Course Recommendation Engine** (`RecommendationStrategy` / `CareerWeightedRecommendationService`: `+30` pts per missing target skill, `+20` pts for satisfied prerequisites, `+10` pts for career-track alignment, plain-English reason badges, and one-click **Add to Planner**).
  - `/student/opportunities` — Dynamic Opportunity Board powered by Spring Data JPA Specifications (`OpportunitySpecification`) filtering by keyword, `OpportunityType`, location substring, and student-matched skills, computing `skillMatchPercent` per card with scrollable **Apply / View Details** modals.
  - `/student/advising` — Assigned advisor summary, available UTC time slots grid with JPA `@Version` optimistic locking against concurrent double-booking, scrollable **Book Session** modal, appointment management, and RFC 5545 `.ics` calendar export (`GET /student/advising/appointments/{id}/ics`).
  - `/advisor/dashboard`, `/advisor/students`, `/advisor/appointments` — Live Advisor KPI dashboard (Assigned Students, Plans Awaiting Review, Upcoming Sessions, Dispatched Notifications), assigned student roster with scrollable **Review Plan & Contacts** modals displaying semester plans, masked phone/WhatsApp contacts (`+255 7XX *** 678`), and **Approve / Request Revision** workflow (`PlanReviewedEvent`), advising slot creation, appointment lifecycle management (`PENDING` → `CONFIRMED` → `COMPLETED` / `CANCELLED` releasing freed slots) with immutable `AppointmentAuditLog` timelines and `.ics` export, and the live **Notification Delivery Outbox**.
  - **Event-Driven Multi-Channel Notifications & Header Bell:** `@EnableAsync` + `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` listeners for `AppointmentEvent` and `PlanReviewedEvent` dispatching across `InAppNotificationChannel`, `EmailNotificationChannel` (SMTP via `JavaMailSender` when `spring.mail.host` is configured or `SIMULATED_SENT` fallback), `SmsNotificationChannel`, and `WhatsAppNotificationChannel` (enforcing active, verified, consented contacts and logging `SKIPPED_UNVERIFIED` otherwise), plus the shared top-header unread notification bell dropdown (`POST /notifications/{id}/read`, `POST /notifications/read-all`).

---

## Running Automated Tests

Run the full integration test suite (`AcademicAdvisingPlannerApplicationTests`, `Milestone1IntegrationTests`, `Milestone2IntegrationTests`, `Milestone3IntegrationTests`, and `Milestone4IntegrationTests` — 43 tests total, using H2 in MySQL compatibility mode):

```powershell
cd academic-advising-planner
.\mvnw.cmd test
```

---

## Development Roadmap (Milestones)

- [x] Milestone 1: Role-Based Authentication, MySQL Setup & Workday-Style Base UI
- [x] Milestone 2: Admin Management (Courses, Prerequisites, Career Paths, Opportunities, Advisors)
- [x] Milestone 3: Student Interactive Degree Planner, Progress Analytics (Chart.js), What-If Simulator & Contact Preferences
- [x] Milestone 4: Career Path Explorer, Opportunity Board, Advising Appointments & Multi-Channel Notifications
- [ ] Milestone 5: Final Polish & Cloud Deployment
