package com.advising.planner.event;

import com.advising.planner.model.AcademicPlanStatus;

/**
 * Domain event published when an academic advisor approves or requests revision on a student's plan.
 */
public record PlanReviewedEvent(
        Long studentId,
        Long advisorId,
        AcademicPlanStatus newStatus,
        String advisorFeedback
) {
}
