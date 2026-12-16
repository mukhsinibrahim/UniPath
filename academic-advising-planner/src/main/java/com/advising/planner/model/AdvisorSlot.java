package com.advising.planner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.ZonedDateTime;

/**
 * Represents a publishable advising time slot owned by an advisor with optimistic locking
 * to prevent concurrent double-booking.
 */
@Entity
@Table(name = "advisor_slots")
public class AdvisorSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "advisor_id", nullable = false)
    private User advisor;

    @Column(name = "start_time_utc", nullable = false)
    private ZonedDateTime startTimeUtc;

    @Column(name = "end_time_utc", nullable = false)
    private ZonedDateTime endTimeUtc;

    @Column(name = "location_or_link", nullable = false, length = 300)
    private String locationOrLink;

    @Column(name = "meeting_platform", nullable = false, length = 50)
    private String meetingPlatform = "In-Person";

    @Column(name = "meeting_link", nullable = true, length = 350)
    private String meetingLink;

    @Column(name = "meeting_id", nullable = true, length = 120)
    private String meetingId;

    @Column(name = "meeting_passcode", nullable = true, length = 120)
    private String meetingPasscode;

    @Column(nullable = false)
    private boolean booked = false;

    public AdvisorSlot() {
    }

    public AdvisorSlot(User advisor, ZonedDateTime startTimeUtc, ZonedDateTime endTimeUtc, String locationOrLink) {
        this.advisor = advisor;
        this.startTimeUtc = startTimeUtc;
        this.endTimeUtc = endTimeUtc;
        this.locationOrLink = locationOrLink;
        this.meetingPlatform = inferPlatform(locationOrLink);
        if (!"In-Person".equalsIgnoreCase(this.meetingPlatform)) {
            this.meetingLink = locationOrLink;
        }
        this.booked = false;
    }

    public AdvisorSlot(
            User advisor,
            ZonedDateTime startTimeUtc,
            ZonedDateTime endTimeUtc,
            String meetingPlatform,
            String locationOrLink,
            String meetingLink,
            String meetingId,
            String meetingPasscode) {
        this.advisor = advisor;
        this.startTimeUtc = startTimeUtc;
        this.endTimeUtc = endTimeUtc;
        String resolvedPlatform = (meetingPlatform != null && !meetingPlatform.isBlank())
                ? meetingPlatform.trim()
                : inferPlatform(locationOrLink != null ? locationOrLink : meetingLink);
        this.meetingPlatform = resolvedPlatform;
        this.meetingLink = (meetingLink != null && !meetingLink.isBlank()) ? meetingLink.trim() : null;
        this.meetingId = (meetingId != null && !meetingId.isBlank()) ? meetingId.trim() : null;
        this.meetingPasscode = (meetingPasscode != null && !meetingPasscode.isBlank()) ? meetingPasscode.trim() : null;
        if (locationOrLink != null && !locationOrLink.isBlank()) {
            this.locationOrLink = locationOrLink.trim();
        } else if (this.meetingLink != null) {
            this.locationOrLink = this.meetingLink;
        } else {
            this.locationOrLink = resolvedPlatform;
        }
        this.booked = false;
    }

    private static String inferPlatform(String locationOrLink) {
        if (locationOrLink == null) {
            return "In-Person";
        }
        String lower = locationOrLink.toLowerCase();
        if (lower.contains("meet.google.com")) {
            return "Google Meet";
        }
        if (lower.contains("zoom.us")) {
            return "Zoom";
        }
        if (lower.contains("teams.microsoft.com")) {
            return "Microsoft Teams";
        }
        return "In-Person";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public User getAdvisor() {
        return advisor;
    }

    public void setAdvisor(User advisor) {
        this.advisor = advisor;
    }

    public ZonedDateTime getStartTimeUtc() {
        return startTimeUtc;
    }

    public void setStartTimeUtc(ZonedDateTime startTimeUtc) {
        this.startTimeUtc = startTimeUtc;
    }

    public ZonedDateTime getEndTimeUtc() {
        return endTimeUtc;
    }

    public void setEndTimeUtc(ZonedDateTime endTimeUtc) {
        this.endTimeUtc = endTimeUtc;
    }

    public String getLocationOrLink() {
        return locationOrLink;
    }

    public void setLocationOrLink(String locationOrLink) {
        this.locationOrLink = locationOrLink;
    }

    public String getMeetingPlatform() {
        return meetingPlatform != null ? meetingPlatform : "In-Person";
    }

    public void setMeetingPlatform(String meetingPlatform) {
        this.meetingPlatform = (meetingPlatform != null && !meetingPlatform.isBlank()) ? meetingPlatform.trim() : "In-Person";
    }

    public String getMeetingLink() {
        return meetingLink;
    }

    public void setMeetingLink(String meetingLink) {
        this.meetingLink = meetingLink;
    }

    public String getMeetingId() {
        return meetingId;
    }

    public void setMeetingId(String meetingId) {
        this.meetingId = meetingId;
    }

    public String getMeetingPasscode() {
        return meetingPasscode;
    }

    public void setMeetingPasscode(String meetingPasscode) {
        this.meetingPasscode = meetingPasscode;
    }

    public boolean isBooked() {
        return booked;
    }

    public void setBooked(boolean booked) {
        this.booked = booked;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AdvisorSlot that = (AdvisorSlot) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
