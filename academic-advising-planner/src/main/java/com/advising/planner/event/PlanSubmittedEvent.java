package com.advising.planner.event;

import java.util.List;

/**
 * Domain event published when a student submits their academic degree plan or updates their target career
 * requiring advisor review, carrying full career alignment context.
 */
public record PlanSubmittedEvent(
        Long studentId,
        Long advisorId,
        String studentName,
        String studentEmail,
        String registrationNumber,
        String programName,
        int totalCoursesCount,
        String targetCareerTitle,
        String careerDemandLevel,
        String careerSalaryRange,
        String careerDescription,
        int weightedReadinessPercent,
        int projectedReadinessPercent,
        List<String> missingSkills,
        String submissionReason
) {
}
