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
 * Represents a student request to add or map an unlisted Academic Program submitted during registration.
 */
@Entity
@Table(name = "program_requests")
public class ProgramRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requested_name", nullable = false, length = 120)
    private String requestedName;

    @Column(name = "requested_level", nullable = false, length = 100)
    private String requestedLevel;

    @Column(name = "requested_department", nullable = true, length = 150)
    private String requestedDepartment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_user_id", nullable = false)
    private User requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProgramRequestStatus status = ProgramRequestStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_program_id", nullable = true)
    private AcademicProgram resolvedProgram;

    @Column(name = "admin_note", columnDefinition = "TEXT", nullable = true)
    private String adminNote;

    @Column(name = "created_at", nullable = false)
    private ZonedDateTime createdAt;

    @Column(name = "resolved_at", nullable = true)
    private ZonedDateTime resolvedAt;

    public ProgramRequest() {
    }

    public ProgramRequest(
            String requestedName,
            String requestedLevel,
            String requestedDepartment,
            User requestedBy) {
        this.requestedName = requestedName;
        this.requestedLevel = requestedLevel;
        this.requestedDepartment = requestedDepartment;
        this.requestedBy = requestedBy;
        this.status = ProgramRequestStatus.PENDING;
        this.createdAt = ZonedDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRequestedName() {
        return requestedName;
    }

    public void setRequestedName(String requestedName) {
        this.requestedName = requestedName;
    }

    public String getRequestedLevel() {
        return requestedLevel;
    }

    public void setRequestedLevel(String requestedLevel) {
        this.requestedLevel = requestedLevel;
    }

    public String getRequestedDepartment() {
        return requestedDepartment;
    }

    public void setRequestedDepartment(String requestedDepartment) {
        this.requestedDepartment = requestedDepartment;
    }

    public User getRequestedBy() {
        return requestedBy;
    }

    public void setRequestedBy(User requestedBy) {
        this.requestedBy = requestedBy;
    }

    public ProgramRequestStatus getStatus() {
        return status != null ? status : ProgramRequestStatus.PENDING;
    }

    public void setStatus(ProgramRequestStatus status) {
        this.status = status != null ? status : ProgramRequestStatus.PENDING;
    }

    public AcademicProgram getResolvedProgram() {
        return resolvedProgram;
    }

    public void setResolvedProgram(AcademicProgram resolvedProgram) {
        this.resolvedProgram = resolvedProgram;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public void setAdminNote(String adminNote) {
        this.adminNote = adminNote;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(ZonedDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public ZonedDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(ZonedDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}
