package com.advising.planner.dto;

import com.advising.planner.model.AcademicPlanStatus;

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
    private String registrationNumber;
    private String program;
    private Integer currentYear;
    private double cumulativeGpa;
    private int earnedCredits;
    private int requiredCredits;
    private String targetCareerTitle;
    private AcademicPlanStatus planStatus;
    private String planStatusLabel;
    private String advisorFeedback;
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
