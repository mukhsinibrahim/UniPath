package com.advising.planner.service;

import com.advising.planner.event.AppointmentEvent;
import com.advising.planner.event.PlanReviewedEvent;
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

            String studentSubject = buildStudentAppointmentSubject(event.newStatus());
            String studentBody = String.format(
                    "Appointment #%d (%s) with %s at %s (%s) is now %s.%s",
                    event.appointmentId(),
                    event.meetingAgenda(),
                    advisor.getFullName(),
                    timeLabel,
                    event.locationOrLink(),
                    event.newStatus().getDisplayLabel(),
                    (event.note() != null && !event.note().isBlank()) ? " Note: " + event.note() : ""
            );

            dispatchToStudentChannels(student, studentSubject, studentBody, "/student/advising");

            // Notify advisor on student booking or cancellation
            boolean initiatedByStudent = event.actorEmail() != null
                    && event.actorEmail().equalsIgnoreCase(student.getEmail());
            if (initiatedByStudent || event.newStatus() == AppointmentStatus.PENDING) {
                String advisorSubject = event.newStatus() == AppointmentStatus.CANCELLED
                        ? "Appointment Cancelled by Student"
                        : "New Advising Appointment Request";
                String advisorBody = String.format(
                        "%s (%s) %s appointment #%d: '%s' on %s (%s).",
                        student.getFullName(),
                        student.getEmail(),
                        event.newStatus() == AppointmentStatus.CANCELLED ? "cancelled" : "requested",
                        event.appointmentId(),
                        event.meetingAgenda(),
                        timeLabel,
                        event.locationOrLink()
                );
                inAppChannel.dispatch(advisor, advisorSubject, advisorBody, advisor.getEmail(), "/advisor/appointments");
                emailChannel.dispatch(advisor, advisorSubject, advisorBody, advisor.getEmail());
            }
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

            String body = String.format(
                    "%s updated your degree plan status to %s.%s",
                    advisorName,
                    event.newStatus().getDisplayLabel(),
                    (event.advisorFeedback() != null && !event.advisorFeedback().isBlank())
                            ? " Feedback: " + event.advisorFeedback()
                            : ""
            );

            dispatchToStudentChannels(student, subject, body, "/student/planner");
        } catch (Exception ex) {
            log.error("Failed to dispatch plan review notification for studentId={}", event.studentId(), ex);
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

    private String buildStudentAppointmentSubject(AppointmentStatus status) {
        return switch (status) {
            case PENDING -> "Advising Session Requested";
            case CONFIRMED -> "Advising Session Confirmed";
            case COMPLETED -> "Advising Session Completed";
            case CANCELLED -> "Advising Session Cancelled";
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
