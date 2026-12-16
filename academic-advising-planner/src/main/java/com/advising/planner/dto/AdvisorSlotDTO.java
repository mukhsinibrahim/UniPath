package com.advising.planner.dto;

import java.time.ZonedDateTime;

/**
 * View DTO for an advisor's published advising time slot.
 */
public class AdvisorSlotDTO {

    private Long id;
    private Long advisorId;
    private String advisorName;
    private String advisorEmail;
    private String advisorDepartment;
    private ZonedDateTime startTimeUtc;
    private ZonedDateTime endTimeUtc;
    private String locationOrLink;
    private String meetingPlatform;
    private String meetingLink;
    private String meetingId;
    private String meetingPasscode;
    private boolean booked;

    public AdvisorSlotDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAdvisorId() {
        return advisorId;
    }

    public void setAdvisorId(Long advisorId) {
        this.advisorId = advisorId;
    }

    public String getAdvisorName() {
        return advisorName;
    }

    public void setAdvisorName(String advisorName) {
        this.advisorName = advisorName;
    }

    public String getAdvisorEmail() {
        return advisorEmail;
    }

    public void setAdvisorEmail(String advisorEmail) {
        this.advisorEmail = advisorEmail;
    }

    public String getAdvisorDepartment() {
        return advisorDepartment;
    }

    public void setAdvisorDepartment(String advisorDepartment) {
        this.advisorDepartment = advisorDepartment;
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
        return meetingPlatform;
    }

    public void setMeetingPlatform(String meetingPlatform) {
        this.meetingPlatform = meetingPlatform;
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
}
