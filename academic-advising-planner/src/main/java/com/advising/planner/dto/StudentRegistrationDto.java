package com.advising.planner.dto;

import com.advising.planner.model.AcademicLevel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form-backing DTO for self-service student registration.
 * Deliberately excludes any role field so callers cannot select or tamper with account privileges.
 */
public class StudentRegistrationDto {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email address is required")
    @Email(message = "Enter a valid email address (Gmail, Yahoo, or .ac.tz)")
    private String email;

    @NotBlank(message = "Registration number is required")
    private String registrationNumber;

    private AcademicLevel academicLevel;

    private Long academicProgramId;

    private Long programId;

    private String requestedProgramName;

    private String requestedQualificationLevel;

    private String requestedDepartment;

    private String program;

    @NotNull(message = "Current year is required")
    @Min(value = 1, message = "Year must be between 1 and 6")
    @Max(value = 6, message = "Year must be between 1 and 6")
    private Integer currentYear;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "Please confirm your password")
    private String confirmPassword;

    public StudentRegistrationDto() {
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

    public AcademicLevel getAcademicLevel() {
        return academicLevel;
    }

    public void setAcademicLevel(AcademicLevel academicLevel) {
        this.academicLevel = academicLevel;
    }

    public Long getAcademicProgramId() {
        return academicProgramId;
    }

    public void setAcademicProgramId(Long academicProgramId) {
        this.academicProgramId = academicProgramId;
    }

    public Long getProgramId() {
        return programId;
    }

    public void setProgramId(Long programId) {
        this.programId = programId;
    }

    public Long resolveSelectedProgramId() {
        return programId != null ? programId : academicProgramId;
    }

    public String getRequestedProgramName() {
        return requestedProgramName;
    }

    public void setRequestedProgramName(String requestedProgramName) {
        this.requestedProgramName = requestedProgramName;
    }

    public String getRequestedQualificationLevel() {
        return requestedQualificationLevel;
    }

    public void setRequestedQualificationLevel(String requestedQualificationLevel) {
        this.requestedQualificationLevel = requestedQualificationLevel;
    }

    public String getRequestedDepartment() {
        return requestedDepartment;
    }

    public void setRequestedDepartment(String requestedDepartment) {
        this.requestedDepartment = requestedDepartment;
    }

    public Integer getCurrentYear() {
        return currentYear;
    }

    public void setCurrentYear(Integer currentYear) {
        this.currentYear = currentYear;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
