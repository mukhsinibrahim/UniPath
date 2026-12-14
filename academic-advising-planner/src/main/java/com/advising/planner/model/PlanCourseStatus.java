package com.advising.planner.model;

/**
 * Enrollment/planning status of a course inside a student's degree plan.
 */
public enum PlanCourseStatus {
    COMPLETED("Completed"),
    IN_PROGRESS("In Progress"),
    PLANNED("Planned");

    private final String displayLabel;

    PlanCourseStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
