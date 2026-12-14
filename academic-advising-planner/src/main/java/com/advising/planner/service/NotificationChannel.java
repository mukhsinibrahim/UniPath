package com.advising.planner.service;

import com.advising.planner.model.ContactType;
import com.advising.planner.model.User;

/**
 * Strategy interface for dispatching notifications across a specific delivery channel
 * (IN_APP, EMAIL, SMS, WHATSAPP).
 */
public interface NotificationChannel {

    String getChannelName();

    boolean supports(ContactType type);

    void dispatch(User recipient, String subject, String body, String destination);

    default void dispatch(User recipient, String subject, String body, String destination, String linkUrl) {
        dispatch(recipient, subject, body, destination);
    }
}
