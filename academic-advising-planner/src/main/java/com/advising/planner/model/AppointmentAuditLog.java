package com.advising.planner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * Immutable audit trail entry recording every status transition on an advising appointment.
 */
@Entity
@Table(name = "appointment_audit_logs")
public class AppointmentAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @Column(name = "actor_email", nullable = false, length = 180)
    private String actorEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", nullable = true, length = 30)
    private AppointmentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 30)
    private AppointmentStatus newStatus;

    @Column(columnDefinition = "TEXT", nullable = true)
    private String note;

    @Column(name = "changed_at", nullable = false)
    private ZonedDateTime changedAt = ZonedDateTime.now(ZoneOffset.UTC);

    public AppointmentAuditLog() {
    }

    public AppointmentAuditLog(
            Appointment appointment,
            String actorEmail,
            AppointmentStatus previousStatus,
            AppointmentStatus newStatus,
            String note,
            ZonedDateTime changedAt) {
        this.appointment = appointment;
        this.actorEmail = actorEmail;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.note = note;
        this.changedAt = changedAt != null ? changedAt : ZonedDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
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

    public AppointmentStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(AppointmentStatus newStatus) {
        this.newStatus = newStatus;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AppointmentAuditLog that = (AppointmentAuditLog) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
