package com.advising.planner.model;

/**
 * Supported communication channels for student academic advising notifications.
 */
public enum ContactType {
    PHONE_SMS("Phone (SMS)"),
    WHATSAPP("WhatsApp"),
    EMAIL("Email");

    private final String displayLabel;

    ContactType(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
