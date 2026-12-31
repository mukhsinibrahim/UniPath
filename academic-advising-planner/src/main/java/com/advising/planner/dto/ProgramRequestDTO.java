package com.advising.planner.dto;

import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.ProgramRequestStatus;

import java.time.ZonedDateTime;

/**
 * View DTO for student-submitted unlisted Academic Program requests.
 */
public class ProgramRequestDTO {

    private Long id;
    private String requestedName;
    private String requestedLevel;
    private AcademicLevel suggestedLevel;
    private String requestedDepartment;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private ProgramRequestStatus status;
    private String statusLabel;
    private Long resolvedProgramId;
    private String resolvedProgramCode;
    private String resolvedProgramName;
    private String adminNote;
    private ZonedDateTime createdAt;
    private ZonedDateTime resolvedAt;

    public ProgramRequestDTO() {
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

    public AcademicLevel getSuggestedLevel() {
        return suggestedLevel;
    }

    public void setSuggestedLevel(AcademicLevel suggestedLevel) {
        this.suggestedLevel = suggestedLevel;
    }

    public String getRequestedDepartment() {
        return requestedDepartment;
    }

    public void setRequestedDepartment(String requestedDepartment) {
        this.requestedDepartment = requestedDepartment;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public ProgramRequestStatus getStatus() {
        return status;
    }

    public void setStatus(ProgramRequestStatus status) {
        this.status = status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }

    public Long getResolvedProgramId() {
        return resolvedProgramId;
    }

    public void setResolvedProgramId(Long resolvedProgramId) {
        this.resolvedProgramId = resolvedProgramId;
    }

    public String getResolvedProgramCode() {
        return resolvedProgramCode;
    }

    public void setResolvedProgramCode(String resolvedProgramCode) {
        this.resolvedProgramCode = resolvedProgramCode;
    }

    public String getResolvedProgramName() {
        return resolvedProgramName;
    }

    public void setResolvedProgramName(String resolvedProgramName) {
        this.resolvedProgramName = resolvedProgramName;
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
