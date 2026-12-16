package com.advising.planner.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON-friendly DTO feeding the Student Hub Chart.js progress doughnut and skill readiness charts.
 */
public class ProgressChartDTO {

    private int earnedCredits;
    private int inProgressCredits;
    private int plannedCredits;
    private int remainingCredits;
    private int requiredCredits;
    private int coreCredits;
    private int electiveCredits;
    private List<String> creditLabels = new ArrayList<>();
    private List<Integer> creditValues = new ArrayList<>();

    private String targetCareerTitle;
    private int skillMatchPercentage;
    private int projectedReadinessPercent;
    private List<String> matchedSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private List<String> skillChartLabels = new ArrayList<>();
    private List<Integer> skillChartCounts = new ArrayList<>();

    public ProgressChartDTO() {
    }

    public int getEarnedCredits() {
        return earnedCredits;
    }

    public void setEarnedCredits(int earnedCredits) {
        this.earnedCredits = earnedCredits;
    }

    public int getInProgressCredits() {
        return inProgressCredits;
    }

    public void setInProgressCredits(int inProgressCredits) {
        this.inProgressCredits = inProgressCredits;
    }

    public int getPlannedCredits() {
        return plannedCredits;
    }

    public void setPlannedCredits(int plannedCredits) {
        this.plannedCredits = plannedCredits;
    }

    public int getRemainingCredits() {
        return remainingCredits;
    }

    public void setRemainingCredits(int remainingCredits) {
        this.remainingCredits = remainingCredits;
    }

    public int getRequiredCredits() {
        return requiredCredits;
    }

    public void setRequiredCredits(int requiredCredits) {
        this.requiredCredits = requiredCredits;
    }

    public int getCoreCredits() {
        return coreCredits;
    }

    public void setCoreCredits(int coreCredits) {
        this.coreCredits = coreCredits;
    }

    public int getElectiveCredits() {
        return electiveCredits;
    }

    public void setElectiveCredits(int electiveCredits) {
        this.electiveCredits = electiveCredits;
    }

    public List<String> getCreditLabels() {
        return creditLabels;
    }

    public void setCreditLabels(List<String> creditLabels) {
        this.creditLabels = creditLabels != null ? creditLabels : new ArrayList<>();
    }

    public List<Integer> getCreditValues() {
        return creditValues;
    }

    public void setCreditValues(List<Integer> creditValues) {
        this.creditValues = creditValues != null ? creditValues : new ArrayList<>();
    }

    public String getTargetCareerTitle() {
        return targetCareerTitle;
    }

    public void setTargetCareerTitle(String targetCareerTitle) {
        this.targetCareerTitle = targetCareerTitle;
    }

    public int getSkillMatchPercentage() {
        return skillMatchPercentage;
    }

    public void setSkillMatchPercentage(int skillMatchPercentage) {
        this.skillMatchPercentage = skillMatchPercentage;
    }

    public int getProjectedReadinessPercent() {
        return projectedReadinessPercent;
    }

    public void setProjectedReadinessPercent(int projectedReadinessPercent) {
        this.projectedReadinessPercent = projectedReadinessPercent;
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

    public List<String> getSkillChartLabels() {
        return skillChartLabels;
    }

    public void setSkillChartLabels(List<String> skillChartLabels) {
        this.skillChartLabels = skillChartLabels != null ? skillChartLabels : new ArrayList<>();
    }

    public List<Integer> getSkillChartCounts() {
        return skillChartCounts;
    }

    public void setSkillChartCounts(List<Integer> skillChartCounts) {
        this.skillChartCounts = skillChartCounts != null ? skillChartCounts : new ArrayList<>();
    }
}
