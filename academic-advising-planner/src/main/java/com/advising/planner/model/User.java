package com.advising.planner.model;

import java.time.ZonedDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Represents a portal user account (Student, Advisor, or Admin).
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    // Student-specific fields
    @Column(nullable = true)
    private String registrationNumber;

    @Column(nullable = true)
    private String program;

    @Column(nullable = true)
    private Integer currentYear;

    // Advisor-specific field
    @Column(nullable = true)
    private String department;

    // Optional advisor assignment for students
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_advisor_id", nullable = true)
    private User assignedAdvisor;

    // Student academic planning fields
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_career_id", nullable = true)
    private CareerPath targetCareer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = true, length = 30)
    private AcademicPlanStatus planStatus = AcademicPlanStatus.DRAFT;

    @Column(columnDefinition = "TEXT", nullable = true)
    private String advisorFeedback;

    @Column(name = "advisor_feedback_at", nullable = true)
    private ZonedDateTime advisorFeedbackAt;

    @Column(nullable = true)
    private Integer requiredCredits = 120;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_program_id", nullable = true)
    private AcademicProgram academicProgram;

    @Enumerated(EnumType.STRING)
    @Column(name = "academic_level", nullable = true, length = 40)
    private AcademicLevel academicLevel;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private Boolean enabled = Boolean.TRUE;

    @Column(name = "account_status", nullable = false, length = 30, columnDefinition = "VARCHAR(30) DEFAULT 'ACTIVE'")
    private String accountStatus = "ACTIVE";

    @Column(name = "avatar_url", nullable = true, length = 350)
    private String avatarUrl;

    public User() {
    }

    public User(String fullName, String email, String password, Role role) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.role = role;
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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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
        return program != null ? program : (academicProgram != null ? academicProgram.getName() : null);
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

    public User getAssignedAdvisor() {
        return assignedAdvisor;
    }

    public void setAssignedAdvisor(User assignedAdvisor) {
        this.assignedAdvisor = assignedAdvisor;
    }

    public CareerPath getTargetCareer() {
        return targetCareer;
    }

    public void setTargetCareer(CareerPath targetCareer) {
        this.targetCareer = targetCareer;
    }

    public AcademicPlanStatus getPlanStatus() {
        return planStatus != null ? planStatus : AcademicPlanStatus.DRAFT;
    }

    public void setPlanStatus(AcademicPlanStatus planStatus) {
        this.planStatus = planStatus;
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

    public Integer getRequiredCredits() {
        return requiredCredits != null ? requiredCredits : 120;
    }

    public void setRequiredCredits(Integer requiredCredits) {
        this.requiredCredits = requiredCredits;
    }

    public AcademicProgram getAcademicProgram() {
        return academicProgram;
    }

    public void setAcademicProgram(AcademicProgram academicProgram) {
        this.academicProgram = academicProgram;
    }

    public AcademicLevel getAcademicLevel() {
        return academicLevel;
    }

    public void setAcademicLevel(AcademicLevel academicLevel) {
        this.academicLevel = academicLevel;
    }

    public boolean isEnabled() {
        return !Boolean.FALSE.equals(enabled);
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getAccountStatus() {
        return accountStatus != null ? accountStatus : "ACTIVE";
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus != null ? accountStatus : "ACTIVE";
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}
