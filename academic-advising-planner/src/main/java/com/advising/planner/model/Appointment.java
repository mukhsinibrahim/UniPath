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
 * Represents a booked advising appointment between a student and their academic advisor.
 */
@Entity
@Table(name = "appointments")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "advisor_id", nullable = false)
    private User advisor;

    // ManyToOne allows retaining historical CANCELLED appointments and their audit logs
    // while permitting a freed AdvisorSlot to be re-booked; AdvisorSlot.@Version + booked enforces 1 active booking.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private AdvisorSlot slot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AppointmentStatus status = AppointmentStatus.PENDING;

    @Column(name = "meeting_agenda", nullable = false, length = 250)
    private String meetingAgenda;

    @Column(name = "prep_notes", columnDefinition = "TEXT", nullable = true)
    private String prepNotes;

    @Column(name = "advisor_notes", columnDefinition = "TEXT", nullable = true)
    private String advisorNotes;

    @Column(name = "created_at", nullable = false)
    private ZonedDateTime createdAt = ZonedDateTime.now(ZoneOffset.UTC);

    public Appointment() {
    }

    public Appointment(
            User student,
            User advisor,
            AdvisorSlot slot,
            AppointmentStatus status,
            String meetingAgenda,
            String prepNotes,
            String advisorNotes,
            ZonedDateTime createdAt) {
        this.student = student;
        this.advisor = advisor;
        this.slot = slot;
        this.status = status != null ? status : AppointmentStatus.PENDING;
        this.meetingAgenda = meetingAgenda;
        this.prepNotes = prepNotes;
        this.advisorNotes = advisorNotes;
        this.createdAt = createdAt != null ? createdAt : ZonedDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getStudent() {
        return student;
    }

    public void setStudent(User student) {
        this.student = student;
    }

    public User getAdvisor() {
        return advisor;
    }

    public void setAdvisor(User advisor) {
        this.advisor = advisor;
    }

    public AdvisorSlot getSlot() {
        return slot;
    }

    public void setSlot(AdvisorSlot slot) {
        this.slot = slot;
    }

    public AppointmentStatus getStatus() {
        return status != null ? status : AppointmentStatus.PENDING;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public String getMeetingAgenda() {
        return meetingAgenda;
    }

    public void setMeetingAgenda(String meetingAgenda) {
        this.meetingAgenda = meetingAgenda;
    }

    public String getPrepNotes() {
        return prepNotes;
    }

    public void setPrepNotes(String prepNotes) {
        this.prepNotes = prepNotes;
    }

    public String getAdvisorNotes() {
        return advisorNotes;
    }

    public void setAdvisorNotes(String advisorNotes) {
        this.advisorNotes = advisorNotes;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(ZonedDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Appointment that = (Appointment) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
