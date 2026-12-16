package com.advising.planner.service;

import com.advising.planner.event.AppointmentEvent;
import com.advising.planner.event.PlanReviewedEvent;
import com.advising.planner.event.PlanSubmittedEvent;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.AppointmentStatus;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.User;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Asynchronous event listener dispatching multi-channel notifications after the main transaction commits
 * so notification failures or latency never block or roll back core advising operations.
 */
@Service
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);
    private static final DateTimeFormatter UTC_DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm 'UTC'");

    private final UserRepository userRepository;
    private final StudentContactMethodRepository contactMethodRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final InAppNotificationChannel inAppChannel;
    private final EmailNotificationChannel emailChannel;
    private final List<NotificationChannel> allChannels;

    public NotificationEventListener(
            UserRepository userRepository,
            StudentContactMethodRepository contactMethodRepository,
            NotificationDeliveryLogRepository deliveryLogRepository,
            InAppNotificationChannel inAppChannel,
            EmailNotificationChannel emailChannel,
            List<NotificationChannel> allChannels) {
        this.userRepository = userRepository;
        this.contactMethodRepository = contactMethodRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.inAppChannel = inAppChannel;
        this.emailChannel = emailChannel;
        this.allChannels = allChannels;
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentEvent(AppointmentEvent event) {
        try {
            User student = userRepository.findById(event.studentId()).orElse(null);
            User advisor = userRepository.findById(event.advisorId()).orElse(null);
            if (student == null || advisor == null) {
                return;
            }

            String timeLabel = event.startTimeUtc() != null
                    ? UTC_DISPLAY_FORMAT.format(event.startTimeUtc().withZoneSameInstant(ZoneOffset.UTC))
                    : "Scheduled slot";

            String credentialsBlock = buildMeetingCredentialsText(event);
            String noteSuffix = (event.note() != null && !event.note().isBlank())
                    ? " Note: " + event.note().trim()
                    : "";

            // 1. Dispatch to Student (In-App + Email + verified/opted-in SMS/WhatsApp)
            String studentSubject = buildStudentAppointmentSubject(event.newStatus());
            String studentBody = String.format(
                    "Appointment #%d (%s) with %s at %s is now %s. %s%s",
                    event.appointmentId(),
                    event.meetingAgenda(),
                    advisor.getFullName(),
                    timeLabel,
                    event.newStatus().getDisplayLabel(),
                    credentialsBlock,
                    noteSuffix
            );
            dispatchToStudentChannels(student, studentSubject, studentBody, "/student/advising");

            // 2. Always dispatch Email + In-App to Advisor for every appointment event
            String advisorSubject = buildAdvisorAppointmentSubject(event, student);
            String advisorBody = String.format(
                    "Appointment #%d with %s (%s) — '%s' on %s is now %s. %s%s",
                    event.appointmentId(),
                    student.getFullName(),
                    student.getEmail(),
                    event.meetingAgenda(),
                    timeLabel,
                    event.newStatus().getDisplayLabel(),
                    credentialsBlock,
                    noteSuffix
            );
            inAppChannel.dispatch(advisor, advisorSubject, advisorBody, advisor.getEmail(), "/advisor/appointments");
            emailChannel.dispatch(advisor, advisorSubject, advisorBody, advisor.getEmail());
        } catch (Exception ex) {
            log.error("Failed to dispatch appointment notification for appointmentId={}", event.appointmentId(), ex);
        }
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPlanReviewedEvent(PlanReviewedEvent event) {
        try {
            User student = userRepository.findById(event.studentId()).orElse(null);
            User advisor = userRepository.findById(event.advisorId()).orElse(null);
            if (student == null) {
                return;
            }

            String advisorName = advisor != null ? advisor.getFullName() : "Your Academic Advisor";
            String subject = event.newStatus() == AcademicPlanStatus.APPROVED
                    ? "Academic Degree Plan Approved"
                    : "Academic Plan Revision Requested";

            String feedbackText = (event.advisorFeedback() != null && !event.advisorFeedback().isBlank())
                    ? "\n\nAdvisor Feedback: " + event.advisorFeedback().trim()
                    : "";

            String body = String.format(
                    "%s updated your degree plan status to %s.%s",
                    advisorName,
                    event.newStatus().getDisplayLabel(),
                    feedbackText
            );

            dispatchToStudentChannels(student, subject, body, "/student/planner");
        } catch (Exception ex) {
            log.error("Failed to dispatch plan review notification for studentId={}", event.studentId(), ex);
        }
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPlanSubmittedEvent(PlanSubmittedEvent event) {
        try {
            if (event.advisorId() == null) {
                return;
            }
            User advisor = userRepository.findById(event.advisorId()).orElse(null);
            if (advisor == null) {
                return;
            }

            String regNo = event.registrationNumber() != null ? event.registrationNumber() : "N/A";
            String program = event.programName() != null ? event.programName() : "Degree Program";
            String careerTitle = (event.targetCareerTitle() != null && !event.targetCareerTitle().isBlank())
                    ? event.targetCareerTitle()
                    : "Not Selected";
            String demand = (event.careerDemandLevel() != null && !event.careerDemandLevel().isBlank())
                    ? event.careerDemandLevel() + " Demand"
                    : "Standard";
            String salary = (event.careerSalaryRange() != null && !event.careerSalaryRange().isBlank())
                    ? event.careerSalaryRange()
                    : "Market Range";
            String careerDesc = (event.careerDescription() != null && !event.careerDescription().isBlank())
                    ? event.careerDescription()
                    : "No career description provided.";
            String missingSkillsText = (event.missingSkills() != null && !event.missingSkills().isEmpty())
                    ? String.join(", ", event.missingSkills())
                    : "None — all required skills covered!";
            String reasonLine = (event.submissionReason() != null && !event.submissionReason().isBlank())
                    ? event.submissionReason()
                    : ("Submitted academic degree plan with " + event.totalCoursesCount() + " course(s).");

            String subject = "Student Plan Submitted for Review";
            String body = String.format(
                    "%s (%s, %s — %s) — %s%n%n"
                            + "Target Career: %s (%s | %s)%n"
                            + "Career Summary: %s%n"
                            + "Career Readiness: %d%% weighted current (%d%% projected with planned courses)%n"
                            + "Missing Skills: %s",
                    event.studentName(),
                    regNo,
                    event.studentEmail(),
                    program,
                    reasonLine,
                    careerTitle,
                    demand,
                    salary,
                    careerDesc,
                    event.weightedReadinessPercent(),
                    event.projectedReadinessPercent(),
                    missingSkillsText
            );

            inAppChannel.dispatch(advisor, subject, body, advisor.getEmail(), "/advisor/students");
            emailChannel.dispatch(advisor, subject, body, advisor.getEmail());
        } catch (Exception ex) {
            log.error("Failed to dispatch plan submission notification for studentId={}", event.studentId(), ex);
        }
    }

    private void dispatchToStudentChannels(User student, String subject, String body, String linkUrl) {
        // Always send in-app notification
        inAppChannel.dispatch(student, subject, body, student.getEmail(), linkUrl);

        List<StudentContactMethod> contacts = contactMethodRepository.findByStudentOrderByTypeAsc(student);
        boolean dispatchedEmail = false;

        for (StudentContactMethod contact : contacts) {
            if (!contact.isActive()) {
                continue;
            }

            if (contact.isVerified() && contact.getConsentGivenAt() != null) {
                for (NotificationChannel channel : allChannels) {
                    if (channel.supports(contact.getType())) {
                        channel.dispatch(student, subject, body, contact.getValue());
                        if (contact.getType() == ContactType.EMAIL) {
                            dispatchedEmail = true;
                        }
                    }
                }
            } else {
                String channelLabel = mapChannelName(contact.getType());
                String maskedDest = ContactMaskingUtil.maskContact(contact.getType(), contact.getValue());
                deliveryLogRepository.save(new NotificationDeliveryLog(
                        student.getEmail(),
                        channelLabel,
                        maskedDest,
                        subject,
                        body,
                        "SKIPPED_UNVERIFIED",
                        ZonedDateTime.now(ZoneOffset.UTC)
                ));
            }
        }

        // Fallback account email dispatch if student had no verified active EMAIL contact method
        if (!dispatchedEmail) {
            emailChannel.dispatch(student, subject, body, student.getEmail());
        }
    }

    private String buildMeetingCredentialsText(AppointmentEvent event) {
        String platform = (event.meetingPlatform() != null && !event.meetingPlatform().isBlank())
                ? event.meetingPlatform().trim()
                : "In-Person";
        StringBuilder sb = new StringBuilder();
        sb.append("Platform: ").append(platform);

        if (event.meetingLink() != null && !event.meetingLink().isBlank()) {
            sb.append(" | Join Link: ").append(event.meetingLink().trim());
        } else if (event.locationOrLink() != null && !event.locationOrLink().isBlank()) {
            sb.append(" | Location: ").append(event.locationOrLink().trim());
        }
        if (event.meetingId() != null && !event.meetingId().isBlank()) {
            sb.append(" | Meeting ID: ").append(event.meetingId().trim());
        }
        if (event.meetingPasscode() != null && !event.meetingPasscode().isBlank()) {
            sb.append(" | Passcode: ").append(event.meetingPasscode().trim());
        }
        return sb.toString();
    }

    private String buildStudentAppointmentSubject(AppointmentStatus status) {
        return switch (status) {
            case PENDING -> "Advising Session Requested";
            case CONFIRMED -> "Advising Session Confirmed";
            case COMPLETED -> "Advising Session Completed";
            case CANCELLED -> "Advising Session Cancelled";
        };
    }

    private String buildAdvisorAppointmentSubject(AppointmentEvent event, User student) {
        boolean initiatedByStudent = event.actorEmail() != null
                && event.actorEmail().equalsIgnoreCase(student.getEmail());
        return switch (event.newStatus()) {
            case PENDING -> "New Advising Appointment Request";
            case CONFIRMED -> "Advising Appointment Confirmed";
            case COMPLETED -> "Advising Appointment Completed";
            case CANCELLED -> initiatedByStudent
                    ? "Appointment Cancelled by Student"
                    : "Advising Appointment Cancelled";
        };
    }

    private String mapChannelName(ContactType type) {
        return switch (type) {
            case PHONE_SMS -> "SMS";
            case WHATSAPP -> "WHATSAPP";
            case EMAIL -> "EMAIL";
        };
    }
}
