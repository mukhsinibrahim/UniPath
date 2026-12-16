package com.advising.planner.dto;

import com.advising.planner.model.PlanCourseStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO representing a single course scheduled inside a student's degree plan or transcript.
 */
public class PlanCourseDTO {

    private Long id;
    private Long courseId;
    private String courseCode;
    private String courseTitle;
    private Integer credits;
    private String category;
    private String semesterOffered;
    private Integer semesterNumber;
    private PlanCourseStatus status;
    private String statusLabel;
    private String grade;
    private boolean gradeVerified;
    private Double gpaPoints;
    private List<String> prerequisiteCodes = new ArrayList<>();
    private List<CourseBadgeDTO> prerequisites = new ArrayList<>();
    private List<String> skillNames = new ArrayList<>();

    public PlanCourseDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public String getCourseTitle() {
        return courseTitle;
    }

    public void setCourseTitle(String courseTitle) {
        this.courseTitle = courseTitle;
    }

    public Integer getCredits() {
        return credits;
    }

    public void setCredits(Integer credits) {
        this.credits = credits;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSemesterOffered() {
        return semesterOffered;
    }

    public void setSemesterOffered(String semesterOffered) {
        this.semesterOffered = semesterOffered;
    }

    public Integer getSemesterNumber() {
        return semesterNumber;
    }

    public void setSemesterNumber(Integer semesterNumber) {
        this.semesterNumber = semesterNumber;
    }

    public PlanCourseStatus getStatus() {
        return status;
    }

    public void setStatus(PlanCourseStatus status) {
        this.status = status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public boolean isGradeVerified() {
        return gradeVerified;
    }

    public void setGradeVerified(boolean gradeVerified) {
        this.gradeVerified = gradeVerified;
    }

    public Double getGpaPoints() {
        return gpaPoints;
    }

    public void setGpaPoints(Double gpaPoints) {
        this.gpaPoints = gpaPoints;
    }

    public List<String> getPrerequisiteCodes() {
        return prerequisiteCodes;
    }

    public void setPrerequisiteCodes(List<String> prerequisiteCodes) {
        this.prerequisiteCodes = prerequisiteCodes != null ? prerequisiteCodes : new ArrayList<>();
    }

    public List<CourseBadgeDTO> getPrerequisites() {
        return prerequisites;
    }

    public void setPrerequisites(List<CourseBadgeDTO> prerequisites) {
        this.prerequisites = prerequisites != null ? prerequisites : new ArrayList<>();
    }

    public List<String> getSkillNames() {
        return skillNames;
    }

    public void setSkillNames(List<String> skillNames) {
        this.skillNames = skillNames != null ? skillNames : new ArrayList<>();
    }
}
