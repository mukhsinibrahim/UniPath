package com.advising.planner.dto;

import com.advising.planner.model.AcademicPlanStatus;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Advisor-facing summary DTO for an assigned student, including their academic plan
 * and masked phone/WhatsApp contact preferences.
 */
public class AdvisorStudentSummaryDTO {

    private Long studentId;
    private String fullName;
    private String email;
    private String avatarUrl;
    private String registrationNumber;
    private String program;
    private Integer currentYear;
    private double cumulativeGpa;
    private String degreeClassification;
    private String academicLevelLabel;
    private long unverifiedCompletedCount;
    private int earnedCredits;
    private int requiredCredits;
    private String targetCareerTitle;
    private String careerTitle;
    private String careerDemandLevel;
    private String careerSalaryRange;
    private String careerDescription;
    private int weightedReadinessPercent;
    private int projectedReadinessPercent;
    private List<String> acquiredSkills = new ArrayList<>();
    private List<String> inProgressSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private List<CourseBadgeDTO> recommendedCareerCourses = new ArrayList<>();
    private AcademicPlanStatus planStatus;
    private String planStatusLabel;
    private String advisorFeedback;
    private ZonedDateTime advisorFeedbackAt;
    private List<PlanCourseDTO> plannedCourses = new ArrayList<>();
    private Map<Integer, List<PlanCourseDTO>> semesterMap = new LinkedHashMap<>();
    private List<ContactMethodDTO> maskedContacts = new ArrayList<>();

    public AdvisorStudentSummaryDTO() {
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public String getProgram() {
        return program;
    }

    public void setProgram(String program) {
        this.program = program;
    }

    public Integer getCurrentYear() {
        return currentYear;
    }

    public void setCurrentYear(Integer currentYear) {
        this.currentYear = currentYear;
    }

    public double getCumulativeGpa() {
        return cumulativeGpa;
    }

    public void setCumulativeGpa(double cumulativeGpa) {
        this.cumulativeGpa = cumulativeGpa;
    }

    public String getDegreeClassification() {
        return degreeClassification;
    }

    public void setDegreeClassification(String degreeClassification) {
        this.degreeClassification = degreeClassification;
    }

    public String getAcademicLevelLabel() {
        return academicLevelLabel;
    }

    public void setAcademicLevelLabel(String academicLevelLabel) {
        this.academicLevelLabel = academicLevelLabel;
    }

    public long getUnverifiedCompletedCount() {
        return unverifiedCompletedCount;
    }

    public void setUnverifiedCompletedCount(long unverifiedCompletedCount) {
        this.unverifiedCompletedCount = unverifiedCompletedCount;
    }

    public int getEarnedCredits() {
        return earnedCredits;
    }

    public void setEarnedCredits(int earnedCredits) {
        this.earnedCredits = earnedCredits;
    }

    public int getRequiredCredits() {
        return requiredCredits;
    }

    public void setRequiredCredits(int requiredCredits) {
        this.requiredCredits = requiredCredits;
    }

    public String getTargetCareerTitle() {
        return targetCareerTitle;
    }

    public void setTargetCareerTitle(String targetCareerTitle) {
        this.targetCareerTitle = targetCareerTitle;
    }

    public String getCareerTitle() {
        return careerTitle;
    }

    public void setCareerTitle(String careerTitle) {
        this.careerTitle = careerTitle;
    }

    public String getCareerDemandLevel() {
        return careerDemandLevel;
    }

    public void setCareerDemandLevel(String careerDemandLevel) {
        this.careerDemandLevel = careerDemandLevel;
    }

    public String getCareerSalaryRange() {
        return careerSalaryRange;
    }

    public void setCareerSalaryRange(String careerSalaryRange) {
        this.careerSalaryRange = careerSalaryRange;
    }

    public String getCareerDescription() {
        return careerDescription;
    }

    public void setCareerDescription(String careerDescription) {
        this.careerDescription = careerDescription;
    }

    public int getWeightedReadinessPercent() {
        return weightedReadinessPercent;
    }

    public void setWeightedReadinessPercent(int weightedReadinessPercent) {
        this.weightedReadinessPercent = weightedReadinessPercent;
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

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills != null ? missingSkills : new ArrayList<>();
    }

    public List<CourseBadgeDTO> getRecommendedCareerCourses() {
        return recommendedCareerCourses;
    }

    public void setRecommendedCareerCourses(List<CourseBadgeDTO> recommendedCareerCourses) {
        this.recommendedCareerCourses = recommendedCareerCourses != null ? recommendedCareerCourses : new ArrayList<>();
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

    public List<PlanCourseDTO> getPlannedCourses() {
        return plannedCourses;
    }

    public void setPlannedCourses(List<PlanCourseDTO> plannedCourses) {
        this.plannedCourses = plannedCourses;
    }

    public Map<Integer, List<PlanCourseDTO>> getSemesterMap() {
        return semesterMap;
    }

    public void setSemesterMap(Map<Integer, List<PlanCourseDTO>> semesterMap) {
        this.semesterMap = semesterMap;
    }

    public List<ContactMethodDTO> getMaskedContacts() {
        return maskedContacts;
    }

    public void setMaskedContacts(List<ContactMethodDTO> maskedContacts) {
        this.maskedContacts = maskedContacts;
    }
}
