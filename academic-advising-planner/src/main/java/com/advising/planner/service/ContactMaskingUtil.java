package com.advising.planner.service;

import com.advising.planner.model.ContactType;

/**
 * Utility for masking sensitive phone/WhatsApp values in Advisor-facing DTOs and delivery logs
 * while keeping unmasked destinations restricted to backend notification dispatchers.
 */
public final class ContactMaskingUtil {

    private ContactMaskingUtil() {
    }

    public static String maskContact(ContactType type, String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return "";
        }
        if (type == ContactType.PHONE_SMS || type == ContactType.WHATSAPP) {
            return maskPhone(rawValue);
        }
        return rawValue.trim();
    }

    public static String maskPhone(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return "";
        }
        String compact = rawPhone.replaceAll("\\s+", "");
        if (compact.length() >= 11 && compact.startsWith("+")) {
            // e.g. +255712345678 -> +255 7XX *** 678
            return compact.substring(0, 4) + " " + compact.charAt(4) + "XX *** " + compact.substring(compact.length() - 3);
        }
        if (compact.length() >= 7) {
            return compact.substring(0, 3) + " *** " + compact.substring(compact.length() - 3);
        }
        if (compact.length() > 2) {
            return "***" + compact.substring(compact.length() - 2);
        }
        return "***";
    }
}
