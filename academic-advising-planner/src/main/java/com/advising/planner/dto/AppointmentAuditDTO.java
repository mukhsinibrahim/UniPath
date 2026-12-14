package com.advising.planner.dto;

import com.advising.planner.model.AppointmentStatus;

import java.time.ZonedDateTime;

/**
 * View DTO for an appointment status transition audit trail record.
 */
public class AppointmentAuditDTO {

    private Long id;
    private Long appointmentId;
    private String actorEmail;
    private AppointmentStatus previousStatus;
    private String previousStatusLabel;
    private AppointmentStatus newStatus;
    private String newStatusLabel;
    private String note;
    private ZonedDateTime changedAt;

    public AppointmentAuditDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getActorEmail() {
        return actorEmail;
    }

    public void setActorEmail(String actorEmail) {
        this.actorEmail = actorEmail;
    }

    public AppointmentStatus getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(AppointmentStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public String getPreviousStatusLabel() {
        return previousStatusLabel;
    }

    public void setPreviousStatusLabel(String previousStatusLabel) {
        this.previousStatusLabel = previousStatusLabel;
    }

    public AppointmentStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(AppointmentStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getNewStatusLabel() {
        return newStatusLabel;
    }

    public void setNewStatusLabel(String newStatusLabel) {
        this.newStatusLabel = newStatusLabel;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public ZonedDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(ZonedDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
