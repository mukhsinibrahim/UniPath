package com.advising.planner.dto;

import com.advising.planner.model.AcademicPlanStatus;

import java.time.ZonedDateTime;

/**
 * View DTO for an entry in a student's chronological Plan Review History timeline.
 */
public class PlanReviewHistoryDTO {

    private Long id;
    private String actorName;
    private String actorRole;
    private AcademicPlanStatus status;
    private String statusLabel;
    private String comment;
    private ZonedDateTime createdAt;

    public PlanReviewHistoryDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getActorName() {
        return actorName;
    }

    public void setActorName(String actorName) {
        this.actorName = actorName;
    }

    public String getActorRole() {
        return actorRole;
    }

    public void setActorRole(String actorRole) {
        this.actorRole = actorRole;
    }

    public AcademicPlanStatus getStatus() {
        return status;
    }

    public void setStatus(AcademicPlanStatus status) {
        this.status = status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(ZonedDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
