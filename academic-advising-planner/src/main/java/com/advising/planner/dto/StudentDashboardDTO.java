package com.advising.planner.dto;

import com.advising.planner.model.AcademicPlanStatus;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Aggregated student progress, GPA audit, career readiness, and action-alert DTO for the Student Hub dashboard.
 */
public class StudentDashboardDTO {

    private UserResponseDTO currentUser;
    private double cumulativeGpa;
    private int gradedCredits;
    private String academicStanding;
    private String degreeClassification;
    private String academicProgramCode;
    private String academicProgramName;
    private String academicLevelLabel;
    private boolean hasPendingProgramRequest;
    private String pendingProgramRequestName;
    private String pendingProgramRequestLevel;
    private int earnedCredits;
    private int inProgressCredits;
    private int plannedCredits;
    private int remainingCredits;
    private int requiredCredits;
    private int degreeProgressPercent;
    private int coreCredits;
    private int electiveCredits;
    private Long targetCareerId;
    private String targetCareerTitle;
    private int skillMatchPercentage;
    private int projectedReadinessPercent;
    private List<String> acquiredSkills = new ArrayList<>();
    private List<String> inProgressSkills = new ArrayList<>();
    private List<String> matchedSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private List<CourseBadgeDTO> targetCareerRecommendedCourses = new ArrayList<>();
    private AcademicPlanStatus planStatus;
    private String planStatusLabel;
    private String advisorFeedback;
    private ZonedDateTime advisorFeedbackAt;
    private String assignedAdvisorName;
    private UserResponseDTO assignedAdvisorCard;
    private int completedCourseCount;
    private int inProgressCourseCount;
    private int plannedCourseCount;
    private boolean hasUnverifiedPhoneOrWhatsApp;
    private boolean hasPhoneOrWhatsApp;
    private long unverifiedContactCount;
    private int pendingActionCount;

    public StudentDashboardDTO() {
    }

    public UserResponseDTO getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserResponseDTO currentUser) {
        this.currentUser = currentUser;
    }

    public double getCumulativeGpa() {
        return cumulativeGpa;
    }

    public void setCumulativeGpa(double cumulativeGpa) {
        this.cumulativeGpa = cumulativeGpa;
    }

    public int getGradedCredits() {
        return gradedCredits;
    }

    public void setGradedCredits(int gradedCredits) {
        this.gradedCredits = gradedCredits;
    }

    public String getAcademicStanding() {
        return academicStanding;
    }

    public void setAcademicStanding(String academicStanding) {
        this.academicStanding = academicStanding;
    }

    public String getDegreeClassification() {
        return degreeClassification;
    }

    public void setDegreeClassification(String degreeClassification) {
        this.degreeClassification = degreeClassification;
    }

    public String getAcademicProgramCode() {
        return academicProgramCode;
    }

    public void setAcademicProgramCode(String academicProgramCode) {
        this.academicProgramCode = academicProgramCode;
    }

    public String getAcademicProgramName() {
        return academicProgramName;
    }

    public void setAcademicProgramName(String academicProgramName) {
        this.academicProgramName = academicProgramName;
    }

    public String getAcademicLevelLabel() {
        return academicLevelLabel;
    }

    public void setAcademicLevelLabel(String academicLevelLabel) {
        this.academicLevelLabel = academicLevelLabel;
    }

    public boolean isHasPendingProgramRequest() {
        return hasPendingProgramRequest;
    }

    public void setHasPendingProgramRequest(boolean hasPendingProgramRequest) {
        this.hasPendingProgramRequest = hasPendingProgramRequest;
    }

    public String getPendingProgramRequestName() {
        return pendingProgramRequestName;
    }

    public void setPendingProgramRequestName(String pendingProgramRequestName) {
        this.pendingProgramRequestName = pendingProgramRequestName;
    }

    public String getPendingProgramRequestLevel() {
        return pendingProgramRequestLevel;
    }

    public void setPendingProgramRequestLevel(String pendingProgramRequestLevel) {
        this.pendingProgramRequestLevel = pendingProgramRequestLevel;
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

    public int getDegreeProgressPercent() {
        return degreeProgressPercent;
    }

    public void setDegreeProgressPercent(int degreeProgressPercent) {
        this.degreeProgressPercent = degreeProgressPercent;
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

    public Long getTargetCareerId() {
        return targetCareerId;
    }

    public void setTargetCareerId(Long targetCareerId) {
        this.targetCareerId = targetCareerId;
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

    public List<String> getAcquiredSkills() {
        return acquiredSkills;
    }

    public void setAcquiredSkills(List<String> acquiredSkills) {
        this.acquiredSkills = acquiredSkills != null ? acquiredSkills : new ArrayList<>();
    }

    public List<String> getInProgressSkills() {
        return inProgressSkills;
    }

    public void setInProgressSkills(List<String> inProgressSkills) {
        this.inProgressSkills = inProgressSkills != null ? inProgressSkills : new ArrayList<>();
    }

    public List<CourseBadgeDTO> getTargetCareerRecommendedCourses() {
        return targetCareerRecommendedCourses;
    }

    public void setTargetCareerRecommendedCourses(List<CourseBadgeDTO> targetCareerRecommendedCourses) {
        this.targetCareerRecommendedCourses = targetCareerRecommendedCourses != null
                ? targetCareerRecommendedCourses
                : new ArrayList<>();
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

    public AcademicPlanStatus getPlanStatus() {
        return planStatus;
    }

    public void setPlanStatus(AcademicPlanStatus planStatus) {
        this.planStatus = planStatus;
    }

    public String getPlanStatusLabel() {
        return planStatusLabel;
    }

    public void setPlanStatusLabel(String planStatusLabel) {
        this.planStatusLabel = planStatusLabel;
    }

    public String getAdvisorFeedback() {
        return advisorFeedback;
    }

    public void setAdvisorFeedback(String advisorFeedback) {
        this.advisorFeedback = advisorFeedback;
    }

    public ZonedDateTime getAdvisorFeedbackAt() {
        return advisorFeedbackAt;
    }

    public void setAdvisorFeedbackAt(ZonedDateTime advisorFeedbackAt) {
        this.advisorFeedbackAt = advisorFeedbackAt;
    }

    public String getAssignedAdvisorName() {
        return assignedAdvisorName;
    }

    public void setAssignedAdvisorName(String assignedAdvisorName) {
        this.assignedAdvisorName = assignedAdvisorName;
    }

    public UserResponseDTO getAssignedAdvisorCard() {
        return assignedAdvisorCard;
    }

    public void setAssignedAdvisorCard(UserResponseDTO assignedAdvisorCard) {
        this.assignedAdvisorCard = assignedAdvisorCard;
    }

    public int getCompletedCourseCount() {
        return completedCourseCount;
    }

    public void setCompletedCourseCount(int completedCourseCount) {
        this.completedCourseCount = completedCourseCount;
    }

    public int getInProgressCourseCount() {
        return inProgressCourseCount;
    }

    public void setInProgressCourseCount(int inProgressCourseCount) {
        this.inProgressCourseCount = inProgressCourseCount;
    }

    public int getPlannedCourseCount() {
        return plannedCourseCount;
    }

    public void setPlannedCourseCount(int plannedCourseCount) {
        this.plannedCourseCount = plannedCourseCount;
    }

    public boolean isHasUnverifiedPhoneOrWhatsApp() {
        return hasUnverifiedPhoneOrWhatsApp;
    }

    public void setHasUnverifiedPhoneOrWhatsApp(boolean hasUnverifiedPhoneOrWhatsApp) {
        this.hasUnverifiedPhoneOrWhatsApp = hasUnverifiedPhoneOrWhatsApp;
    }

    public boolean isHasPhoneOrWhatsApp() {
        return hasPhoneOrWhatsApp;
    }

    public void setHasPhoneOrWhatsApp(boolean hasPhoneOrWhatsApp) {
        this.hasPhoneOrWhatsApp = hasPhoneOrWhatsApp;
    }

    public long getUnverifiedContactCount() {
        return unverifiedContactCount;
    }

    public void setUnverifiedContactCount(long unverifiedContactCount) {
        this.unverifiedContactCount = unverifiedContactCount;
    }

    public int getPendingActionCount() {
        return pendingActionCount;
    }

    public void setPendingActionCount(int pendingActionCount) {
        this.pendingActionCount = pendingActionCount;
    }
}
