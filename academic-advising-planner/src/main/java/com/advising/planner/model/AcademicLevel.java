package com.advising.planner.model;

/**
 * Tanzanian University Qualifications Framework (UQF) & National Technical Awards (NTA) academic levels.
 */
public enum AcademicLevel {
    CERTIFICATE("Certificate — UQF Level 6 / NTA 4–5", 120),
    ORDINARY_DIPLOMA("Ordinary Diploma — UQF Level 6 / NTA 6", 240),
    HIGHER_DIPLOMA("Higher Diploma — UQF Level 7 / NTA 7", 360),
    BACHELOR_DEGREE("Bachelor Degree — UQF Level 8", 360),
    POSTGRADUATE_DIPLOMA("Postgraduate Certificate / Diploma — UQF Level 9", 120),
    MASTERS_DEGREE("Master's / Technical Master's — UQF Level 9", 180),
    DOCTORATE("Doctorate / Technical Doctorate — UQF Level 10", 540);

    private final String displayLabel;
    private final int defaultRequiredCredits;

    AcademicLevel(String displayLabel, int defaultRequiredCredits) {
        this.displayLabel = displayLabel;
        this.defaultRequiredCredits = defaultRequiredCredits;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public int getDefaultRequiredCredits() {
        return defaultRequiredCredits;
    }
}
