package com.advising.planner.dto;

import com.advising.planner.model.AcademicLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Form & view DTO for Admin Academic Program management and curriculum linking.
 */
public class AcademicProgramDTO {

    private Long id;

    @NotBlank(message = "Program code is required")
    @Size(max = 30, message = "Program code must be at most 30 characters")
    private String code;

    @NotBlank(message = "Program name is required")
    @Size(min = 3, max = 200, message = "Program name must be between 3 and 200 characters")
    private String name;

    @Size(max = 150, message = "Department must be at most 150 characters")
    private String department;

    @NotNull(message = "Qualification level is required")
    private AcademicLevel level;

    private String qualificationLevel;

    @NotNull(message = "Duration in semesters is required")
    @Min(value = 1, message = "Duration must be at least 1 semester")
    @Max(value = 12, message = "Duration must be at most 12 semesters")
    private Integer durationSemesters = 6;

    @NotNull(message = "Total credits required is required")
    @Min(value = 30, message = "Total credits must be at least 30")
    @Max(value = 1000, message = "Total credits must be at most 1000")
    private Integer requiredCredits = 360;

    private String description;

    private boolean active = true;

    private long enrolledStudentCount;
    private int courseCount;
    private int careerCount;
    private int opportunityCount;

    private List<Long> linkedCourseIds = new ArrayList<>();
    private List<Long> linkedCareerIds = new ArrayList<>();
    private List<Long> linkedOpportunityIds = new ArrayList<>();

    private Long resolveRequestId;

    public AcademicProgramDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public AcademicLevel getLevel() {
        return level;
    }

    public void setLevel(AcademicLevel level) {
        this.level = level;
    }

    public String getQualificationLevel() {
        return qualificationLevel != null ? qualificationLevel : (level != null ? level.getDisplayLabel() : null);
    }

    public void setQualificationLevel(String qualificationLevel) {
        this.qualificationLevel = qualificationLevel;
    }

    public Integer getDurationSemesters() {
        return durationSemesters;
    }

    public void setDurationSemesters(Integer durationSemesters) {
        this.durationSemesters = durationSemesters;
    }

    public Integer getRequiredCredits() {
        return requiredCredits;
    }

    public void setRequiredCredits(Integer requiredCredits) {
        this.requiredCredits = requiredCredits;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getEnrolledStudentCount() {
        return enrolledStudentCount;
    }

    public void setEnrolledStudentCount(long enrolledStudentCount) {
        this.enrolledStudentCount = enrolledStudentCount;
    }

    public int getCourseCount() {
        return courseCount;
    }

    public void setCourseCount(int courseCount) {
        this.courseCount = courseCount;
    }

    public int getCareerCount() {
        return careerCount;
    }

    public void setCareerCount(int careerCount) {
        this.careerCount = careerCount;
    }

    public int getOpportunityCount() {
        return opportunityCount;
    }

    public void setOpportunityCount(int opportunityCount) {
        this.opportunityCount = opportunityCount;
    }

    public List<Long> getLinkedCourseIds() {
        return linkedCourseIds;
    }

    public void setLinkedCourseIds(List<Long> linkedCourseIds) {
        this.linkedCourseIds = linkedCourseIds != null ? linkedCourseIds : new ArrayList<>();
    }

    public List<Long> getLinkedCareerIds() {
        return linkedCareerIds;
    }

    public void setLinkedCareerIds(List<Long> linkedCareerIds) {
        this.linkedCareerIds = linkedCareerIds != null ? linkedCareerIds : new ArrayList<>();
    }

    public List<Long> getLinkedOpportunityIds() {
        return linkedOpportunityIds;
    }

    public void setLinkedOpportunityIds(List<Long> linkedOpportunityIds) {
        this.linkedOpportunityIds = linkedOpportunityIds != null ? linkedOpportunityIds : new ArrayList<>();
    }

    public Long getResolveRequestId() {
        return resolveRequestId;
    }

    public void setResolveRequestId(Long resolveRequestId) {
        this.resolveRequestId = resolveRequestId;
    }
}
