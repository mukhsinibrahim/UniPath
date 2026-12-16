package com.advising.planner.dto;

import com.advising.planner.model.Role;

/**
 * Safe response DTO for displaying user, advisor, and student information without exposing JPA entities or password hashes.
 */
public class UserResponseDTO {

    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private String registrationNumber;
    private String program;
    private Integer currentYear;
    private String department;
    private Long assignedAdvisorId;
    private String assignedAdvisorName;
    private long assignedStudentCount;
    private boolean enabled = true;
    private String accountStatus = "ACTIVE";
    private String avatarUrl;
    private Long academicProgramId;
    private String academicProgramCode;
    private String academicProgramName;
    private String academicLevelLabel;
    private String academicRank;
    private String institutionStatus;
    private String highestQualification;
    private Integer yearsOfExperience;
    private String specialization;
    private String bioSummary;
    private String cvFileUrl;
    private String approvalStatus;

    public UserResponseDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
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

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Long getAssignedAdvisorId() {
        return assignedAdvisorId;
    }

    public void setAssignedAdvisorId(Long assignedAdvisorId) {
        this.assignedAdvisorId = assignedAdvisorId;
    }

    public String getAssignedAdvisorName() {
        return assignedAdvisorName;
    }

    public void setAssignedAdvisorName(String assignedAdvisorName) {
        this.assignedAdvisorName = assignedAdvisorName;
    }

    public long getAssignedStudentCount() {
        return assignedStudentCount;
    }

    public void setAssignedStudentCount(long assignedStudentCount) {
        this.assignedStudentCount = assignedStudentCount;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public Long getAcademicProgramId() {
        return academicProgramId;
    }

    public void setAcademicProgramId(Long academicProgramId) {
        this.academicProgramId = academicProgramId;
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

    public String getAcademicRank() {
        return academicRank;
    }

    public void setAcademicRank(String academicRank) {
        this.academicRank = academicRank;
    }

    public String getInstitutionStatus() {
        return institutionStatus;
    }

    public void setInstitutionStatus(String institutionStatus) {
        this.institutionStatus = institutionStatus;
    }

    public String getHighestQualification() {
        return highestQualification;
    }

    public void setHighestQualification(String highestQualification) {
        this.highestQualification = highestQualification;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getBioSummary() {
        return bioSummary;
    }

    public void setBioSummary(String bioSummary) {
        this.bioSummary = bioSummary;
    }

    public String getCvFileUrl() {
        return cvFileUrl;
    }

    public void setCvFileUrl(String cvFileUrl) {
        this.cvFileUrl = cvFileUrl;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }
}
