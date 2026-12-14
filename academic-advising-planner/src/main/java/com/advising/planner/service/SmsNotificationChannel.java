package com.advising.planner.service;

import com.advising.planner.model.ContactType;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.User;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * Simulates zero-cost SMS delivery for opted-in & verified PHONE_SMS contacts,
 * storing a masked destination in the delivery outbox.
 */
@Component
public class SmsNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationChannel.class);

    private final NotificationDeliveryLogRepository deliveryLogRepository;

    public SmsNotificationChannel(NotificationDeliveryLogRepository deliveryLogRepository) {
        this.deliveryLogRepository = deliveryLogRepository;
    }

    @Override
    public String getChannelName() {
        return "SMS";
    }

    @Override
    public boolean supports(ContactType type) {
        return type == ContactType.PHONE_SMS;
    }

    @Override
    public void dispatch(User recipient, String subject, String body, String destination) {
        String masked = ContactMaskingUtil.maskPhone(destination);
        log.info("[SMS SIMULATED_SENT] To={} (masked={}) Subject='{}'", destination, masked, subject);

        deliveryLogRepository.save(new NotificationDeliveryLog(
                recipient.getEmail(),
                getChannelName(),
                masked,
                subject,
                body,
                "SIMULATED_SENT",
                ZonedDateTime.now(ZoneOffset.UTC)
        ));
    }
}
