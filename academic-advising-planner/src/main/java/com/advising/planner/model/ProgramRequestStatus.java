package com.advising.planner.model;

/**
 * Lifecycle status for student-submitted unlisted Academic Program requests.
 */
public enum ProgramRequestStatus {
    PENDING("Pending Review"),
    CREATED("Program Created"),
    MAPPED("Mapped to Existing"),
    DISMISSED("Dismissed");

    private final String displayLabel;

    ProgramRequestStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
