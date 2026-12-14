package com.advising.planner.model;

/**
 * Approval workflow status for a student's overall academic degree plan.
 */
public enum AcademicPlanStatus {
    DRAFT("Draft"),
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    NEEDS_REVISION("Needs Revision");

    private final String displayLabel;

    AcademicPlanStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
