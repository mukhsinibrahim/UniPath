package com.advising.planner.dto;

import com.advising.planner.model.OpportunityType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * View DTO for an Opportunity card on the dynamic Student Opportunity Board.
 */
public class OpportunityCardDTO {

    private Long id;
    private String title;
    private String organization;
    private OpportunityType type;
    private String typeLabel;
    private String location;
    private LocalDate deadline;
    private String description;
    private String applicationUrl;
    private List<String> requiredSkills = new ArrayList<>();
    private List<String> matchedSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private int skillMatchPercent;
    private boolean programRecommended;

    public OpportunityCardDTO() {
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

    public String getTypeLabel() {
        return typeLabel;
    }

    public void setTypeLabel(String typeLabel) {
        this.typeLabel = typeLabel;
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

    public List<String> getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(List<String> requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public List<String> getMatchedSkills() {
        return matchedSkills;
    }

    public void setMatchedSkills(List<String> matchedSkills) {
        this.matchedSkills = matchedSkills;
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills;
    }

    public int getSkillMatchPercent() {
        return skillMatchPercent;
    }

    public void setSkillMatchPercent(int skillMatchPercent) {
        this.skillMatchPercent = skillMatchPercent;
    }

    public boolean isProgramRecommended() {
        return programRecommended;
    }

    public void setProgramRecommended(boolean programRecommended) {
        this.programRecommended = programRecommended;
    }
}
