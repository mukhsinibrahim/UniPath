package com.advising.planner.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only simulation result returning projected career skill readiness, credit totals, and prerequisite warnings.
 */
public class WhatIfResultDTO {

    private Long simulatedCareerId;
    private String simulatedCareerTitle;
    private int currentSkillReadinessPercent;
    private int simulatedSkillReadinessPercent;
    private int readinessDeltaPercent;
    private List<String> matchedSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private int currentTotalCredits;
    private int simulatedTotalCredits;
    private int addedCredits;
    private List<String> extraCourseCodes = new ArrayList<>();
    private List<String> prerequisiteWarnings = new ArrayList<>();

    public WhatIfResultDTO() {
    }

    public Long getSimulatedCareerId() {
        return simulatedCareerId;
    }

    public void setSimulatedCareerId(Long simulatedCareerId) {
        this.simulatedCareerId = simulatedCareerId;
    }

    public String getSimulatedCareerTitle() {
        return simulatedCareerTitle;
    }

    public void setSimulatedCareerTitle(String simulatedCareerTitle) {
        this.simulatedCareerTitle = simulatedCareerTitle;
    }

    public int getCurrentSkillReadinessPercent() {
        return currentSkillReadinessPercent;
    }

    public void setCurrentSkillReadinessPercent(int currentSkillReadinessPercent) {
        this.currentSkillReadinessPercent = currentSkillReadinessPercent;
    }

    public int getSimulatedSkillReadinessPercent() {
        return simulatedSkillReadinessPercent;
    }

    public void setSimulatedSkillReadinessPercent(int simulatedSkillReadinessPercent) {
        this.simulatedSkillReadinessPercent = simulatedSkillReadinessPercent;
    }

    public int getReadinessDeltaPercent() {
        return readinessDeltaPercent;
    }

    public void setReadinessDeltaPercent(int readinessDeltaPercent) {
        this.readinessDeltaPercent = readinessDeltaPercent;
    }

    public List<String> getMatchedSkills() {
        return matchedSkills;
    }

    public void setMatchedSkills(List<String> matchedSkills) {
        this.matchedSkills = matchedSkills != null ? matchedSkills : new ArrayList<>();
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills != null ? missingSkills : new ArrayList<>();
    }

    public int getCurrentTotalCredits() {
        return currentTotalCredits;
    }

    public void setCurrentTotalCredits(int currentTotalCredits) {
        this.currentTotalCredits = currentTotalCredits;
    }

    public int getSimulatedTotalCredits() {
        return simulatedTotalCredits;
    }

    public void setSimulatedTotalCredits(int simulatedTotalCredits) {
        this.simulatedTotalCredits = simulatedTotalCredits;
    }

    public int getAddedCredits() {
        return addedCredits;
    }

    public void setAddedCredits(int addedCredits) {
        this.addedCredits = addedCredits;
    }

    public List<String> getExtraCourseCodes() {
        return extraCourseCodes;
    }

    public void setExtraCourseCodes(List<String> extraCourseCodes) {
        this.extraCourseCodes = extraCourseCodes != null ? extraCourseCodes : new ArrayList<>();
    }

    public List<String> getPrerequisiteWarnings() {
        return prerequisiteWarnings;
    }

    public void setPrerequisiteWarnings(List<String> prerequisiteWarnings) {
        this.prerequisiteWarnings = prerequisiteWarnings != null ? prerequisiteWarnings : new ArrayList<>();
    }
}
