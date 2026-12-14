package com.advising.planner.dto;

import com.advising.planner.model.ContactType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Request/response DTO for Student multi-channel contact preferences and demo OTP verification.
 */
public class ContactMethodDTO {

    private Long id;

    @NotNull(message = "Contact channel type is required")
    private ContactType type;

    @NotBlank(message = "Phone number or email address is required")
    @Size(max = 180, message = "Contact value must not exceed 180 characters")
    private String value;

    private String typeLabel;
    private boolean verified;
    private boolean active = true;
    private boolean consentGiven;
    private LocalDateTime consentGivenAt;

    // Populated transiently only when generating/resending an OTP for demo flash feedback
    private String demoOtpCode;

    public ContactMethodDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ContactType getType() {
        return type;
    }

    public void setType(ContactType type) {
        this.type = type;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public void setTypeLabel(String typeLabel) {
        this.typeLabel = typeLabel;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isConsentGiven() {
        return consentGiven;
    }

    public void setConsentGiven(boolean consentGiven) {
        this.consentGiven = consentGiven;
    }

    public LocalDateTime getConsentGivenAt() {
        return consentGivenAt;
    }

    public void setConsentGivenAt(LocalDateTime consentGivenAt) {
        this.consentGivenAt = consentGivenAt;
    }

    public String getDemoOtpCode() {
        return demoOtpCode;
    }

    public void setDemoOtpCode(String demoOtpCode) {
        this.demoOtpCode = demoOtpCode;
    }
}
