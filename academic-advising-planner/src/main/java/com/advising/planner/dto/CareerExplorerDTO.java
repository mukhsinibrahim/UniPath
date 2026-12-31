package com.advising.planner.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * View DTO for a Career Path card on the Student Career Path Explorer page.
 */
public class CareerExplorerDTO {

    private Long id;
    private String title;
    private String description;
    private String averageSalaryRange;
    private String demandLevel;
    private boolean targetCareer;
    private boolean programAligned;
    private int readinessPercent;
    private int projectedReadinessPercent;
    private List<String> acquiredSkills = new ArrayList<>();
    private List<String> inProgressSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private List<String> recommendedCourseCodes = new ArrayList<>();
    private List<CourseBadgeDTO> recommendedCourses = new ArrayList<>();

    public CareerExplorerDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAverageSalaryRange() {
        return averageSalaryRange;
    }

    public void setAverageSalaryRange(String averageSalaryRange) {
        this.averageSalaryRange = averageSalaryRange;
    }

    public String getDemandLevel() {
        return demandLevel;
    }

    public void setDemandLevel(String demandLevel) {
        this.demandLevel = demandLevel;
    }

    public boolean isTargetCareer() {
        return targetCareer;
    }

    public void setTargetCareer(boolean targetCareer) {
        this.targetCareer = targetCareer;
    }

    public boolean isProgramAligned() {
        return programAligned;
    }

    public void setProgramAligned(boolean programAligned) {
        this.programAligned = programAligned;
    }

    public int getReadinessPercent() {
        return readinessPercent;
    }

    public void setReadinessPercent(int readinessPercent) {
        this.readinessPercent = readinessPercent;
    }

    public int getProjectedReadinessPercent() {
        return projectedReadinessPercent;
    }

    public void setProjectedReadinessPercent(int projectedReadinessPercent) {
        this.projectedReadinessPercent = projectedReadinessPercent;
    }

    public List<String> getAcquiredSkills() {
        return acquiredSkills;
    }

    public void setAcquiredSkills(List<String> acquiredSkills) {
        this.acquiredSkills = acquiredSkills;
    }

    public List<String> getInProgressSkills() {
        return inProgressSkills;
    }

    public void setInProgressSkills(List<String> inProgressSkills) {
        this.inProgressSkills = inProgressSkills != null ? inProgressSkills : new ArrayList<>();
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills;
    }

    public List<String> getRecommendedCourseCodes() {
        return recommendedCourseCodes;
    }

    public void setRecommendedCourseCodes(List<String> recommendedCourseCodes) {
        this.recommendedCourseCodes = recommendedCourseCodes;
    }

    public List<CourseBadgeDTO> getRecommendedCourses() {
        return recommendedCourses;
    }

    public void setRecommendedCourses(List<CourseBadgeDTO> recommendedCourses) {
        this.recommendedCourses = recommendedCourses != null ? recommendedCourses : new ArrayList<>();
    }
}
