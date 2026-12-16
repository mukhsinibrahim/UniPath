package com.advising.planner.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * View DTO for a ranked course recommendation produced by the Rule-Based Recommendation Engine.
 */
public class CourseRecommendationDTO {

    private Long courseId;
    private String courseCode;
    private String courseTitle;
    private Integer credits;
    private String category;
    private String semesterOffered;
    private int score;
    private String reason;
    private List<String> missingSkillsCovered = new ArrayList<>();
    private boolean prerequisitesMet;
    private List<String> missingPrerequisites = new ArrayList<>();
    private List<CourseBadgeDTO> missingPrerequisiteBadges = new ArrayList<>();
    private boolean recommendedByCareer;
    private int suggestedSemester;

    public CourseRecommendationDTO() {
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

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<String> getMissingSkillsCovered() {
        return missingSkillsCovered;
    }

    public void setMissingSkillsCovered(List<String> missingSkillsCovered) {
        this.missingSkillsCovered = missingSkillsCovered;
    }

    public boolean isPrerequisitesMet() {
        return prerequisitesMet;
    }

    public void setPrerequisitesMet(boolean prerequisitesMet) {
        this.prerequisitesMet = prerequisitesMet;
    }

    public List<String> getMissingPrerequisites() {
        return missingPrerequisites;
    }

    public void setMissingPrerequisites(List<String> missingPrerequisites) {
        this.missingPrerequisites = missingPrerequisites;
    }

    public List<CourseBadgeDTO> getMissingPrerequisiteBadges() {
        return missingPrerequisiteBadges;
    }

    public void setMissingPrerequisiteBadges(List<CourseBadgeDTO> missingPrerequisiteBadges) {
        this.missingPrerequisiteBadges = missingPrerequisiteBadges != null ? missingPrerequisiteBadges : new ArrayList<>();
    }

    public boolean isRecommendedByCareer() {
        return recommendedByCareer;
    }

    public void setRecommendedByCareer(boolean recommendedByCareer) {
        this.recommendedByCareer = recommendedByCareer;
    }

    public int getSuggestedSemester() {
        return suggestedSemester;
    }

    public void setSuggestedSemester(int suggestedSemester) {
        this.suggestedSemester = suggestedSemester;
    }
}
