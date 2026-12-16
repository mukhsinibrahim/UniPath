package com.advising.planner.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Aggregated view DTO for the Advisor Dashboard KPI cards and quick action panels.
 */
public class AdvisorDashboardDTO {

    private UserResponseDTO currentUser;
    private long assignedStudentsCount;
    private long plansAwaitingReviewCount;
    private long upcomingSessionsCount;
    private long dispatchedNotificationsCount;
    private List<AdvisorStudentSummaryDTO> pendingPlanStudents = new ArrayList<>();
    private List<AppointmentDTO> upcomingAppointments = new ArrayList<>();
    private List<NotificationDTO> recentNotifications = new ArrayList<>();

    public AdvisorDashboardDTO() {
    }

    public UserResponseDTO getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserResponseDTO currentUser) {
        this.currentUser = currentUser;
    }

    public long getAssignedStudentsCount() {
        return assignedStudentsCount;
    }

    public void setAssignedStudentsCount(long assignedStudentsCount) {
        this.assignedStudentsCount = assignedStudentsCount;
    }

    public long getPlansAwaitingReviewCount() {
        return plansAwaitingReviewCount;
    }

    public void setPlansAwaitingReviewCount(long plansAwaitingReviewCount) {
        this.plansAwaitingReviewCount = plansAwaitingReviewCount;
    }

    public long getUpcomingSessionsCount() {
        return upcomingSessionsCount;
    }

    public void setUpcomingSessionsCount(long upcomingSessionsCount) {
        this.upcomingSessionsCount = upcomingSessionsCount;
    }

    public long getDispatchedNotificationsCount() {
        return dispatchedNotificationsCount;
    }

    public void setDispatchedNotificationsCount(long dispatchedNotificationsCount) {
        this.dispatchedNotificationsCount = dispatchedNotificationsCount;
    }

    public List<AdvisorStudentSummaryDTO> getPendingPlanStudents() {
        return pendingPlanStudents;
    }

    public void setPendingPlanStudents(List<AdvisorStudentSummaryDTO> pendingPlanStudents) {
        this.pendingPlanStudents = pendingPlanStudents;
    }

    public List<AppointmentDTO> getUpcomingAppointments() {
        return upcomingAppointments;
    }

    public void setUpcomingAppointments(List<AppointmentDTO> upcomingAppointments) {
        this.upcomingAppointments = upcomingAppointments;
    }

    public List<NotificationDTO> getRecentNotifications() {
        return recentNotifications;
    }

    public void setRecentNotifications(List<NotificationDTO> recentNotifications) {
        this.recentNotifications = recentNotifications != null ? recentNotifications : new ArrayList<>();
    }
}
