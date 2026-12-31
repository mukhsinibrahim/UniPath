package com.advising.planner.dto;

/**
 * Response DTO containing live KPI counts for the Admin Dashboard.
 */
public class AdminDashboardStatsDTO {

    private long totalStudents;
    private long totalAdvisors;
    private long totalCourses;
    private long activeCareerPaths;
    private long totalOpportunities;
    private long totalSkills;
    private long totalUsers;
    private long activePrograms;
    private long pendingProgramRequests;

    public AdminDashboardStatsDTO() {
    }

    public AdminDashboardStatsDTO(
            long totalStudents,
            long totalAdvisors,
            long totalCourses,
            long activeCareerPaths,
            long totalOpportunities,
            long totalSkills,
            long totalUsers) {
        this.totalStudents = totalStudents;
        this.totalAdvisors = totalAdvisors;
        this.totalCourses = totalCourses;
        this.activeCareerPaths = activeCareerPaths;
        this.totalOpportunities = totalOpportunities;
        this.totalSkills = totalSkills;
        this.totalUsers = totalUsers;
    }

    public long getTotalStudents() {
        return totalStudents;
    }

    public void setTotalStudents(long totalStudents) {
        this.totalStudents = totalStudents;
    }

    public long getTotalAdvisors() {
        return totalAdvisors;
    }

    public void setTotalAdvisors(long totalAdvisors) {
        this.totalAdvisors = totalAdvisors;
    }

    public long getTotalCourses() {
        return totalCourses;
    }

    public void setTotalCourses(long totalCourses) {
        this.totalCourses = totalCourses;
    }

    public long getActiveCareerPaths() {
        return activeCareerPaths;
    }

    public void setActiveCareerPaths(long activeCareerPaths) {
        this.activeCareerPaths = activeCareerPaths;
    }

    public long getTotalOpportunities() {
        return totalOpportunities;
    }

    public void setTotalOpportunities(long totalOpportunities) {
        this.totalOpportunities = totalOpportunities;
    }

    public long getTotalSkills() {
        return totalSkills;
    }

    public void setTotalSkills(long totalSkills) {
        this.totalSkills = totalSkills;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getActivePrograms() {
        return activePrograms;
    }

    public void setActivePrograms(long activePrograms) {
        this.activePrograms = activePrograms;
    }

    public long getPendingProgramRequests() {
        return pendingProgramRequests;
    }

    public void setPendingProgramRequests(long pendingProgramRequests) {
        this.pendingProgramRequests = pendingProgramRequests;
    }
}
