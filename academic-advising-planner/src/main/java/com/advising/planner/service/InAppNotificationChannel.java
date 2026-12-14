package com.advising.planner.service;

import com.advising.planner.model.ContactType;
import com.advising.planner.model.Notification;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.User;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * Persists in-app notification rows for the top header bell and records an IN_APP outbox entry.
 */
@Component
public class InAppNotificationChannel implements NotificationChannel {

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;

    public InAppNotificationChannel(
            NotificationRepository notificationRepository,
            NotificationDeliveryLogRepository deliveryLogRepository) {
        this.notificationRepository = notificationRepository;
        this.deliveryLogRepository = deliveryLogRepository;
    }

    @Override
    public String getChannelName() {
        return "IN_APP";
    }

    @Override
    public boolean supports(ContactType type) {
        return false;
    }

    @Override
    public void dispatch(User recipient, String subject, String body, String destination) {
        dispatch(recipient, subject, body, destination, null);
    }

    @Override
    public void dispatch(User recipient, String subject, String body, String destination, String linkUrl) {
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);

        Notification notification = new Notification(recipient, subject, body, linkUrl, false, now);
        notificationRepository.save(notification);

        String target = (destination != null && !destination.isBlank()) ? destination : recipient.getEmail();
        NotificationDeliveryLog logEntry = new NotificationDeliveryLog(
                recipient.getEmail(),
                getChannelName(),
                target,
                subject,
                body,
                "SENT",
                now
        );
        deliveryLogRepository.save(logEntry);
    }
}
