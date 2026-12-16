package com.advising.planner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Normalized faculty/mentor credentials and approval status associated with an Advisor user account.
 */
@Entity
@Table(name = "advisor_profiles")
public class AdvisorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "academic_rank", nullable = false, length = 100)
    private String academicRank;

    @Column(name = "institution_status", nullable = false, length = 250)
    private String institutionStatus;

    @Column(name = "highest_qualification", nullable = false, length = 200)
    private String highestQualification;

    @Column(name = "years_of_experience", nullable = false)
    private Integer yearsOfExperience = 1;

    @Column(nullable = true, length = 300)
    private String specialization;

    @Column(name = "bio_summary", columnDefinition = "TEXT", nullable = true)
    private String bioSummary;

    @Column(name = "cv_file_url", nullable = true, length = 350)
    private String cvFileUrl;

    @Column(name = "approval_status", nullable = false, length = 30)
    private String approvalStatus = "APPROVED";

    public AdvisorProfile() {
    }

    public AdvisorProfile(
            User user,
            String academicRank,
            String institutionStatus,
            String highestQualification,
            Integer yearsOfExperience,
            String specialization,
            String bioSummary,
            String cvFileUrl,
            String approvalStatus) {
        this.user = user;
        this.academicRank = academicRank;
        this.institutionStatus = institutionStatus;
        this.highestQualification = highestQualification;
        this.yearsOfExperience = yearsOfExperience != null ? yearsOfExperience : 1;
        this.specialization = specialization;
        this.bioSummary = bioSummary;
        this.cvFileUrl = cvFileUrl;
        this.approvalStatus = approvalStatus != null ? approvalStatus : "APPROVED";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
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
        return yearsOfExperience != null ? yearsOfExperience : 1;
    }

    public void setYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience != null ? yearsOfExperience : 1;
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
        return approvalStatus != null ? approvalStatus : "APPROVED";
    }

    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AdvisorProfile that = (AdvisorProfile) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
