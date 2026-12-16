package com.advising.planner.event;

import com.advising.planner.model.AppointmentStatus;

import java.time.ZonedDateTime;

/**
 * Domain event published when a student books an appointment or its lifecycle status changes.
 * Stores immutable IDs and scalar fields so async listeners do not touch detached lazy proxies.
 */
public record AppointmentEvent(
        Long appointmentId,
        Long studentId,
        Long advisorId,
        AppointmentStatus previousStatus,
        AppointmentStatus newStatus,
        String meetingAgenda,
        ZonedDateTime startTimeUtc,
        String locationOrLink,
        String meetingPlatform,
        String meetingLink,
        String meetingId,
        String meetingPasscode,
        String actorEmail,
        String note
) {
}
