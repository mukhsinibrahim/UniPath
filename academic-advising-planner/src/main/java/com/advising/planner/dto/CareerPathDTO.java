package com.advising.planner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Request/response DTO for Career Path management with skill and course mappings.
 */
public class CareerPathDTO {

    private Long id;

    @NotBlank(message = "Career title is required")
    @Size(max = 180, message = "Career title must not exceed 180 characters")
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @Size(max = 120, message = "Average salary range must not exceed 120 characters")
    private String averageSalaryRange;

    @NotBlank(message = "Demand level is required")
    @Size(max = 60, message = "Demand level must not exceed 60 characters")
    private String demandLevel;

    private List<Long> requiredSkillIds = new ArrayList<>();

    private List<Long> recommendedCourseIds = new ArrayList<>();

    // Read-only display fields populated by CareerPathService
    private List<String> requiredSkillNames = new ArrayList<>();

    private List<String> recommendedCourseCodes = new ArrayList<>();

    public CareerPathDTO() {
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

    public List<Long> getRequiredSkillIds() {
        return requiredSkillIds;
    }

    public void setRequiredSkillIds(List<Long> requiredSkillIds) {
        this.requiredSkillIds = requiredSkillIds != null ? requiredSkillIds : new ArrayList<>();
    }

    public List<Long> getRecommendedCourseIds() {
        return recommendedCourseIds;
    }

    public void setRecommendedCourseIds(List<Long> recommendedCourseIds) {
        this.recommendedCourseIds = recommendedCourseIds != null ? recommendedCourseIds : new ArrayList<>();
    }

    public List<String> getRequiredSkillNames() {
        return requiredSkillNames;
    }

    public void setRequiredSkillNames(List<String> requiredSkillNames) {
        this.requiredSkillNames = requiredSkillNames != null ? requiredSkillNames : new ArrayList<>();
    }

    public List<String> getRecommendedCourseCodes() {
        return recommendedCourseCodes;
    }

    public void setRecommendedCourseCodes(List<String> recommendedCourseCodes) {
        this.recommendedCourseCodes = recommendedCourseCodes != null ? recommendedCourseCodes : new ArrayList<>();
    }

    public int getRequiredSkillsCount() {
        return requiredSkillNames != null ? requiredSkillNames.size() : 0;
    }

    public int getRecommendedCoursesCount() {
        return recommendedCourseCodes != null ? recommendedCourseCodes.size() : 0;
    }
}
