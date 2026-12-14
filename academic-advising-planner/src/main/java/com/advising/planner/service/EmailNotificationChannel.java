package com.advising.planner.service;

import com.advising.planner.model.ContactType;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.User;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * Dispatches email notifications via JavaMailSender when SMTP is configured,
 * or gracefully records SIMULATED_SENT in the delivery outbox without failing.
 */
@Component
public class EmailNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationChannel.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final String mailHost;
    private final String fromAddress;

    public EmailNotificationChannel(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            NotificationDeliveryLogRepository deliveryLogRepository,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${spring.mail.from:noreply@edupath.edu}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.deliveryLogRepository = deliveryLogRepository;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
    }

    @Override
    public String getChannelName() {
        return "EMAIL";
    }

    @Override
    public boolean supports(ContactType type) {
        return type == ContactType.EMAIL;
    }

    @Override
    public void dispatch(User recipient, String subject, String body, String destination) {
        String targetEmail = (destination != null && !destination.isBlank()) ? destination.trim() : recipient.getEmail();
        String status = "SIMULATED_SENT";

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender != null && mailHost != null && !mailHost.isBlank()) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromAddress);
                message.setTo(targetEmail);
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
                status = "SENT";
            } catch (MailException ex) {
                log.warn("SMTP send failed for [{}]; falling back to SIMULATED_SENT: {}", targetEmail, ex.getMessage());
                status = "SIMULATED_SENT";
            }
        } else {
            log.info("[EMAIL {}] To={} Subject='{}'", status, targetEmail, subject);
        }

        deliveryLogRepository.save(new NotificationDeliveryLog(
                recipient.getEmail(),
                getChannelName(),
                targetEmail,
                subject,
                body,
                status,
                ZonedDateTime.now(ZoneOffset.UTC)
        ));
    }
}
