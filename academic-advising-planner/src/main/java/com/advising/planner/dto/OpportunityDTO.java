package com.advising.planner.dto;

import com.advising.planner.model.OpportunityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Request/response DTO for Opportunity management with skill tags.
 */
public class OpportunityDTO {

    private Long id;

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @NotBlank(message = "Organization is required")
    @Size(max = 180, message = "Organization must not exceed 180 characters")
    private String organization;

    @NotNull(message = "Opportunity type is required")
    private OpportunityType type;

    @NotBlank(message = "Location is required")
    @Size(max = 150, message = "Location must not exceed 150 characters")
    private String location;

    @NotNull(message = "Deadline is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate deadline;

    @NotBlank(message = "Description is required")
    private String description;

    @Size(max = 500, message = "Application URL must not exceed 500 characters")
    private String applicationUrl;

    private List<Long> requiredSkillIds = new ArrayList<>();

    // Read-only display field populated by OpportunityService
    private List<String> requiredSkillNames = new ArrayList<>();

    public OpportunityDTO() {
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

    public String getOrganization() {
        return organization;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
    }

    public OpportunityType getType() {
        return type;
    }

    public void setType(OpportunityType type) {
        this.type = type;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getApplicationUrl() {
        return applicationUrl;
    }

    public void setApplicationUrl(String applicationUrl) {
        this.applicationUrl = applicationUrl;
    }

    public List<Long> getRequiredSkillIds() {
        return requiredSkillIds;
    }

    public void setRequiredSkillIds(List<Long> requiredSkillIds) {
        this.requiredSkillIds = requiredSkillIds != null ? requiredSkillIds : new ArrayList<>();
    }

    public List<String> getRequiredSkillNames() {
        return requiredSkillNames;
    }

    public void setRequiredSkillNames(List<String> requiredSkillNames) {
        this.requiredSkillNames = requiredSkillNames != null ? requiredSkillNames : new ArrayList<>();
    }
}
