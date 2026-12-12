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
}
