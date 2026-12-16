package com.advising.planner.service;

import com.advising.planner.dto.AdvisorSlotDTO;
import com.advising.planner.dto.AppointmentAuditDTO;
import com.advising.planner.dto.AppointmentDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.event.AppointmentEvent;
import com.advising.planner.model.AdvisorSlot;
import com.advising.planner.model.Appointment;
import com.advising.planner.model.AppointmentAuditLog;
import com.advising.planner.model.AppointmentStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import com.advising.planner.repository.AdvisorProfileRepository;
import com.advising.planner.repository.AdvisorSlotRepository;
import com.advising.planner.repository.AppointmentAuditLogRepository;
import com.advising.planner.repository.AppointmentRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Concurrency-safe appointment scheduling, lifecycle state machine, immutable audit logging,
 * and RFC 5545 .ics calendar export service with strict ownership verification.
 */
@Service
@Transactional
public class AppointmentService {

    private static final DateTimeFormatter ICS_UTC_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private final UserRepository userRepository;
    private final AdvisorProfileRepository advisorProfileRepository;
    private final AdvisorSlotRepository advisorSlotRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentAuditLogRepository auditLogRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AppointmentService(
            UserRepository userRepository,
            AdvisorProfileRepository advisorProfileRepository,
            AdvisorSlotRepository advisorSlotRepository,
            AppointmentRepository appointmentRepository,
            AppointmentAuditLogRepository auditLogRepository,
            ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.advisorProfileRepository = advisorProfileRepository;
        this.advisorSlotRepository = advisorSlotRepository;
        this.appointmentRepository = appointmentRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
    }

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public UserResponseDTO getAssignedAdvisorForCurrentStudent() {
        User student = resolveCurrentStudent();
        User advisor = student.getAssignedAdvisor();
        if (advisor == null) {
            return null;
        }
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(advisor.getId());
        dto.setFullName(advisor.getFullName());
        dto.setEmail(advisor.getEmail());
        dto.setRole(advisor.getRole());
        dto.setDepartment(advisor.getDepartment());
        dto.setAvatarUrl(advisor.getAvatarUrl());
        advisorProfileRepository.findByUser(advisor).ifPresent(profile -> {
            dto.setAcademicRank(profile.getAcademicRank());
            dto.setInstitutionStatus(profile.getInstitutionStatus());
            dto.setHighestQualification(profile.getHighestQualification());
            dto.setYearsOfExperience(profile.getYearsOfExperience());
            dto.setSpecialization(profile.getSpecialization());
            dto.setBioSummary(profile.getBioSummary());
            dto.setCvFileUrl(profile.getCvFileUrl());
            dto.setApprovalStatus(profile.getApprovalStatus());
        });
        return dto;
    }

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public List<AdvisorSlotDTO> getAvailableSlotsForCurrentStudent() {
        User student = resolveCurrentStudent();
        User advisor = student.getAssignedAdvisor();
        if (advisor == null) {
            return List.of();
        }
        return advisorSlotRepository
                .findByAdvisorAndBookedFalseAndStartTimeUtcAfterOrderByStartTimeUtcAsc(
                        advisor, ZonedDateTime.now(ZoneOffset.UTC))
                .stream()
                .map(this::toSlotDto)
                .toList();
    }

    @PreAuthorize("hasRole('STUDENT')")
    @Transactional(readOnly = true)
    public List<AppointmentDTO> getAppointmentsForCurrentStudent() {
        User student = resolveCurrentStudent();
        return appointmentRepository.findByStudentOrderBySlot_StartTimeUtcDesc(student).stream()
                .map(a -> toAppointmentDto(a, true))
                .toList();
    }

    @PreAuthorize("hasRole('STUDENT')")
    public AppointmentDTO bookAppointment(Long slotId, String agenda, String prepNotes) {
        return bookAppointment(resolveCurrentStudent(), slotId, agenda, prepNotes);
    }

    /**
     * Books an open advisor slot using JPA optimistic locking (@Version) on AdvisorSlot
     * so concurrent clicks by two students never double-book the same slot.
     */
    @PreAuthorize("hasRole('STUDENT')")
    public AppointmentDTO bookAppointment(User student, Long slotId, String agenda, String prepNotes) {
        User currentStudent = resolveCurrentStudent();
        if (student == null || student.getId() == null || !student.getId().equals(currentStudent.getId())) {
            throw new AccessDeniedException("You cannot book an appointment on behalf of another student.");
        }
        if (slotId == null) {
            throw new IllegalArgumentException("Please select an available advising slot.");
        }
        if (agenda == null || agenda.isBlank()) {
            throw new IllegalArgumentException("Meeting agenda is required.");
        }
        if (currentStudent.getAssignedAdvisor() == null) {
            throw new IllegalStateException("No academic advisor is currently assigned to your profile.");
        }

        AdvisorSlot slot = advisorSlotRepository.findById(slotId)
                .orElseThrow(() -> new IllegalArgumentException("Advising slot not found."));

        if (!slot.getAdvisor().getId().equals(currentStudent.getAssignedAdvisor().getId())) {
            throw new AccessDeniedException("You can only book slots published by your assigned advisor.");
        }
        if (slot.isBooked()) {
            throw new IllegalStateException("This advising slot has already been booked. Please choose another time.");
        }

        slot.setBooked(true);
        advisorSlotRepository.saveAndFlush(slot);

        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        Appointment appointment = new Appointment(
                currentStudent,
                slot.getAdvisor(),
                slot,
                AppointmentStatus.PENDING,
                agenda.trim(),
                prepNotes != null && !prepNotes.isBlank() ? prepNotes.trim() : null,
                null,
                now
        );
        Appointment saved = appointmentRepository.save(appointment);

        auditLogRepository.save(new AppointmentAuditLog(
                saved,
                currentStudent.getEmail(),
                null,
                AppointmentStatus.PENDING,
                "Student requested advising appointment.",
                now
        ));

        eventPublisher.publishEvent(new AppointmentEvent(
                saved.getId(),
                currentStudent.getId(),
                slot.getAdvisor().getId(),
                null,
                AppointmentStatus.PENDING,
                saved.getMeetingAgenda(),
                slot.getStartTimeUtc(),
                slot.getLocationOrLink(),
                slot.getMeetingPlatform(),
                slot.getMeetingLink(),
                slot.getMeetingId(),
                slot.getMeetingPasscode(),
                currentStudent.getEmail(),
                saved.getPrepNotes()
        ));

        return toAppointmentDto(saved, true);
    }

    @PreAuthorize("hasRole('STUDENT')")
    public AppointmentDTO cancelAppointmentByStudent(Long appointmentId, String reason) {
        User student = resolveCurrentStudent();
        Appointment appointment = appointmentRepository.findByIdAndStudent(appointmentId, student)
                .orElseThrow(() -> {
                    if (appointmentRepository.existsById(appointmentId)) {
                        return new AccessDeniedException("You cannot cancel another student's appointment.");
                    }
                    return new IllegalArgumentException("Appointment not found.");
                });

        AppointmentStatus previous = appointment.getStatus();
        if (previous != AppointmentStatus.PENDING && previous != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException("Only Pending or Confirmed appointments can be cancelled.");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        AdvisorSlot slot = appointment.getSlot();
        slot.setBooked(false);
        advisorSlotRepository.save(slot);
        Appointment saved = appointmentRepository.save(appointment);

        String note = (reason != null && !reason.isBlank()) ? reason.trim() : "Cancelled by student.";
        auditLogRepository.save(new AppointmentAuditLog(
                saved,
                student.getEmail(),
                previous,
                AppointmentStatus.CANCELLED,
                note,
                ZonedDateTime.now(ZoneOffset.UTC)
        ));

        eventPublisher.publishEvent(new AppointmentEvent(
                saved.getId(),
                student.getId(),
                saved.getAdvisor().getId(),
                previous,
                AppointmentStatus.CANCELLED,
                saved.getMeetingAgenda(),
                slot.getStartTimeUtc(),
                slot.getLocationOrLink(),
                slot.getMeetingPlatform(),
                slot.getMeetingLink(),
                slot.getMeetingId(),
                slot.getMeetingPasscode(),
                student.getEmail(),
                note
        ));

        return toAppointmentDto(saved, true);
    }

    @PreAuthorize("hasRole('ADVISOR')")
    public AdvisorSlotDTO createAdvisorSlot(ZonedDateTime startTimeUtc, ZonedDateTime endTimeUtc, String locationOrLink) {
        return createAdvisorSlot(startTimeUtc, endTimeUtc, null, locationOrLink, null, null, null);
    }

    @PreAuthorize("hasRole('ADVISOR')")
    public AdvisorSlotDTO createAdvisorSlot(
            ZonedDateTime startTimeUtc,
            ZonedDateTime endTimeUtc,
            String meetingPlatform,
            String locationOrLink,
            String meetingLink,
            String meetingId,
            String meetingPasscode) {
        User advisor = resolveCurrentAdvisor();
        if (startTimeUtc == null || endTimeUtc == null) {
            throw new IllegalArgumentException("Start time and end time are required.");
        }
        if (!endTimeUtc.isAfter(startTimeUtc)) {
            throw new IllegalArgumentException("Slot end time must be after start time.");
        }

        boolean hasLocation = locationOrLink != null && !locationOrLink.isBlank();
        boolean hasMeetingLink = meetingLink != null && !meetingLink.isBlank();
        if (!hasLocation && !hasMeetingLink) {
            throw new IllegalArgumentException("Location or meeting link is required.");
        }

        AdvisorSlot slot = new AdvisorSlot(
                advisor,
                startTimeUtc.withZoneSameInstant(ZoneOffset.UTC),
                endTimeUtc.withZoneSameInstant(ZoneOffset.UTC),
                meetingPlatform,
                locationOrLink,
                meetingLink,
                meetingId,
                meetingPasscode
        );
        return toSlotDto(advisorSlotRepository.save(slot));
    }

    @PreAuthorize("hasRole('ADVISOR')")
    @Transactional(readOnly = true)
    public List<AdvisorSlotDTO> getSlotsForCurrentAdvisor() {
        User advisor = resolveCurrentAdvisor();
        return advisorSlotRepository.findByAdvisorOrderByStartTimeUtcAsc(advisor).stream()
                .map(this::toSlotDto)
                .toList();
    }

    @PreAuthorize("hasRole('ADVISOR')")
    @Transactional(readOnly = true)
    public List<AppointmentDTO> getAppointmentsForCurrentAdvisor() {
        User advisor = resolveCurrentAdvisor();
        return appointmentRepository.findByAdvisorOrderBySlot_StartTimeUtcDesc(advisor).stream()
                .map(a -> toAppointmentDto(a, true))
                .toList();
    }

    @PreAuthorize("hasRole('ADVISOR')")
    public AppointmentDTO confirmAppointment(Long appointmentId, String advisorNotes) {
        return transitionAdvisorAppointment(
                appointmentId,
                AppointmentStatus.CONFIRMED,
                advisorNotes,
                "Confirmed by advisor."
        );
    }

    @PreAuthorize("hasRole('ADVISOR')")
    public AppointmentDTO completeAppointment(Long appointmentId, String advisorNotes) {
        return transitionAdvisorAppointment(
                appointmentId,
                AppointmentStatus.COMPLETED,
                advisorNotes,
                "Marked completed by advisor."
        );
    }

    @PreAuthorize("hasRole('ADVISOR')")
    public AppointmentDTO cancelAppointment(Long appointmentId, String advisorNotes) {
        return transitionAdvisorAppointment(
                appointmentId,
                AppointmentStatus.CANCELLED,
                advisorNotes,
                "Cancelled by advisor."
        );
    }

    @PreAuthorize("hasRole('ADVISOR')")
    @Transactional(readOnly = true)
    public List<AppointmentAuditDTO> getAppointmentAuditTrail(Long appointmentId) {
        User advisor = resolveCurrentAdvisor();
        Appointment appointment = findOwnedAdvisorAppointment(appointmentId, advisor);
        return auditLogRepository.findByAppointmentOrderByChangedAtAsc(appointment).stream()
                .map(this::toAuditDto)
                .toList();
    }

    @PreAuthorize("hasAnyRole('STUDENT', 'ADVISOR')")
    @Transactional(readOnly = true)
    public String generateIcsContent(Long appointmentId) {
        return generateIcsContent(appointmentId, resolveCurrentUser());
    }

    /**
     * Generates an RFC 5545 VCALENDAR/VEVENT payload after verifying the caller owns the appointment
     * as either its assigned Student or its Advisor.
     */
    @PreAuthorize("hasAnyRole('STUDENT', 'ADVISOR')")
    @Transactional(readOnly = true)
    public String generateIcsContent(Long appointmentId, User currentUser) {
        User authenticated = resolveCurrentUser();
        if (currentUser == null || currentUser.getId() == null || !currentUser.getId().equals(authenticated.getId())) {
            throw new AccessDeniedException("Authenticated user mismatch.");
        }

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found."));

        boolean isOwner = appointment.getStudent().getId().equals(authenticated.getId())
                || appointment.getAdvisor().getId().equals(authenticated.getId());
        if (!isOwner) {
            throw new AccessDeniedException("You are not authorized to export this appointment.");
        }

        AdvisorSlot slot = appointment.getSlot();
        String dtStart = ICS_UTC_FORMAT.format(slot.getStartTimeUtc().withZoneSameInstant(ZoneOffset.UTC));
        String dtEnd = ICS_UTC_FORMAT.format(slot.getEndTimeUtc().withZoneSameInstant(ZoneOffset.UTC));
        String dtStamp = ICS_UTC_FORMAT.format(ZonedDateTime.now(ZoneOffset.UTC));

        String summary = escapeIcs("EduPath Advising: " + appointment.getMeetingAgenda());
        StringBuilder descBuilder = new StringBuilder();
        descBuilder.append("Student: ").append(appointment.getStudent().getFullName())
                .append(" | Advisor: ").append(appointment.getAdvisor().getFullName())
                .append(" | Status: ").append(appointment.getStatus().getDisplayLabel())
                .append(" | Platform: ").append(slot.getMeetingPlatform());
        if (slot.getMeetingLink() != null && !slot.getMeetingLink().isBlank()) {
            descBuilder.append(" | Join Link: ").append(slot.getMeetingLink());
        }
        if (slot.getMeetingId() != null && !slot.getMeetingId().isBlank()) {
            descBuilder.append(" | Meeting ID: ").append(slot.getMeetingId());
        }
        if (slot.getMeetingPasscode() != null && !slot.getMeetingPasscode().isBlank()) {
            descBuilder.append(" | Passcode: ").append(slot.getMeetingPasscode());
        }
        if (appointment.getPrepNotes() != null && !appointment.getPrepNotes().isBlank()) {
            descBuilder.append(" | Notes: ").append(appointment.getPrepNotes());
        }
        String description = escapeIcs(descBuilder.toString());
        String rawLocation = (slot.getMeetingLink() != null && !slot.getMeetingLink().isBlank()
                && !"In-Person".equalsIgnoreCase(slot.getMeetingPlatform()))
                ? slot.getMeetingLink()
                : slot.getLocationOrLink();
        String location = escapeIcs(rawLocation);

        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\n");
        sb.append("VERSION:2.0\r\n");
        sb.append("PRODID:-//EduPath//Academic Advising Planner//EN\r\n");
        sb.append("CALSCALE:GREGORIAN\r\n");
        sb.append("METHOD:PUBLISH\r\n");
        sb.append("BEGIN:VEVENT\r\n");
        sb.append("UID:edupath-appointment-").append(appointment.getId()).append("@edupath.edu\r\n");
        sb.append("DTSTAMP:").append(dtStamp).append("\r\n");
        sb.append("DTSTART:").append(dtStart).append("\r\n");
        sb.append("DTEND:").append(dtEnd).append("\r\n");
        sb.append("SUMMARY:").append(summary).append("\r\n");
        sb.append("DESCRIPTION:").append(description).append("\r\n");
        sb.append("LOCATION:").append(location).append("\r\n");
        sb.append("STATUS:").append(mapIcsStatus(appointment.getStatus())).append("\r\n");
        sb.append("END:VEVENT\r\n");
        sb.append("END:VCALENDAR\r\n");
        return sb.toString();
    }

    private AppointmentDTO transitionAdvisorAppointment(
            Long appointmentId,
            AppointmentStatus targetStatus,
            String advisorNotes,
            String defaultNote) {

        User advisor = resolveCurrentAdvisor();
        Appointment appointment = findOwnedAdvisorAppointment(appointmentId, advisor);
        AppointmentStatus previous = appointment.getStatus();

        validateAdvisorTransition(previous, targetStatus);

        appointment.setStatus(targetStatus);
        if (advisorNotes != null && !advisorNotes.isBlank()) {
            appointment.setAdvisorNotes(advisorNotes.trim());
        }

        AdvisorSlot slot = appointment.getSlot();
        if (targetStatus == AppointmentStatus.CANCELLED) {
            slot.setBooked(false);
            advisorSlotRepository.save(slot);
        }

        Appointment saved = appointmentRepository.save(appointment);
        String auditNote = (advisorNotes != null && !advisorNotes.isBlank()) ? advisorNotes.trim() : defaultNote;

        auditLogRepository.save(new AppointmentAuditLog(
                saved,
                advisor.getEmail(),
                previous,
                targetStatus,
                auditNote,
                ZonedDateTime.now(ZoneOffset.UTC)
        ));

        eventPublisher.publishEvent(new AppointmentEvent(
                saved.getId(),
                saved.getStudent().getId(),
                advisor.getId(),
                previous,
                targetStatus,
                saved.getMeetingAgenda(),
                slot.getStartTimeUtc(),
                slot.getLocationOrLink(),
                slot.getMeetingPlatform(),
                slot.getMeetingLink(),
                slot.getMeetingId(),
                slot.getMeetingPasscode(),
                advisor.getEmail(),
                auditNote
        ));

        return toAppointmentDto(saved, true);
    }

    private void validateAdvisorTransition(AppointmentStatus previous, AppointmentStatus target) {
        if (target == AppointmentStatus.CONFIRMED && previous != AppointmentStatus.PENDING) {
            throw new IllegalStateException("Only Pending appointments can be confirmed.");
        }
        if (target == AppointmentStatus.COMPLETED && previous != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException("Only Confirmed appointments can be marked as completed.");
        }
        if (target == AppointmentStatus.CANCELLED
                && previous != AppointmentStatus.PENDING
                && previous != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException("Only Pending or Confirmed appointments can be cancelled.");
        }
    }

    private Appointment findOwnedAdvisorAppointment(Long appointmentId, User advisor) {
        return appointmentRepository.findByIdAndAdvisor(appointmentId, advisor)
                .orElseThrow(() -> {
                    if (appointmentRepository.existsById(appointmentId)) {
                        return new AccessDeniedException("You cannot access another advisor's appointments.");
                    }
                    return new IllegalArgumentException("Appointment not found.");
                });
    }

    public AppointmentDTO toAppointmentDto(Appointment appointment, boolean includeAuditTrail) {
        AdvisorSlot slot = appointment.getSlot();
        AppointmentDTO dto = new AppointmentDTO();
        dto.setId(appointment.getId());
        dto.setSlotId(slot.getId());
        dto.setStudentId(appointment.getStudent().getId());
        dto.setStudentName(appointment.getStudent().getFullName());
        dto.setStudentEmail(appointment.getStudent().getEmail());
        dto.setStudentRegNo(appointment.getStudent().getRegistrationNumber());
        dto.setAdvisorId(appointment.getAdvisor().getId());
        dto.setAdvisorName(appointment.getAdvisor().getFullName());
        dto.setAdvisorEmail(appointment.getAdvisor().getEmail());
        dto.setStartTimeUtc(slot.getStartTimeUtc());
        dto.setEndTimeUtc(slot.getEndTimeUtc());
        dto.setLocationOrLink(slot.getLocationOrLink());
        dto.setMeetingPlatform(slot.getMeetingPlatform());
        dto.setMeetingLink(slot.getMeetingLink());
        dto.setMeetingId(slot.getMeetingId());
        dto.setMeetingPasscode(slot.getMeetingPasscode());
        dto.setStatus(appointment.getStatus());
        dto.setStatusLabel(appointment.getStatus().getDisplayLabel());
        dto.setMeetingAgenda(appointment.getMeetingAgenda());
        dto.setPrepNotes(appointment.getPrepNotes());
        dto.setAdvisorNotes(appointment.getAdvisorNotes());
        dto.setCreatedAt(appointment.getCreatedAt());
        if (includeAuditTrail) {
            dto.setAuditTrail(auditLogRepository.findByAppointmentOrderByChangedAtAsc(appointment).stream()
                    .map(this::toAuditDto)
                    .toList());
        }
        return dto;
    }

    private AdvisorSlotDTO toSlotDto(AdvisorSlot slot) {
        User advisor = slot.getAdvisor();
        AdvisorSlotDTO dto = new AdvisorSlotDTO();
        dto.setId(slot.getId());
        dto.setAdvisorId(advisor.getId());
        dto.setAdvisorName(advisor.getFullName());
        dto.setAdvisorEmail(advisor.getEmail());
        dto.setAdvisorDepartment(advisor.getDepartment());
        dto.setStartTimeUtc(slot.getStartTimeUtc());
        dto.setEndTimeUtc(slot.getEndTimeUtc());
        dto.setLocationOrLink(slot.getLocationOrLink());
        dto.setMeetingPlatform(slot.getMeetingPlatform());
        dto.setMeetingLink(slot.getMeetingLink());
        dto.setMeetingId(slot.getMeetingId());
        dto.setMeetingPasscode(slot.getMeetingPasscode());
        dto.setBooked(slot.isBooked());
        return dto;
    }

    private AppointmentAuditDTO toAuditDto(AppointmentAuditLog logEntry) {
        AppointmentAuditDTO dto = new AppointmentAuditDTO();
        dto.setId(logEntry.getId());
        dto.setAppointmentId(logEntry.getAppointment().getId());
        dto.setActorEmail(logEntry.getActorEmail());
        dto.setPreviousStatus(logEntry.getPreviousStatus());
        dto.setPreviousStatusLabel(logEntry.getPreviousStatus() != null ? logEntry.getPreviousStatus().getDisplayLabel() : "New");
        dto.setNewStatus(logEntry.getNewStatus());
        dto.setNewStatusLabel(logEntry.getNewStatus().getDisplayLabel());
        dto.setNote(logEntry.getNote());
        dto.setChangedAt(logEntry.getChangedAt());
        return dto;
    }

    private User resolveCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new AccessDeniedException("Authentication is required.");
        }
        String email = auth.getName().trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user account not found."));
    }

    private User resolveCurrentStudent() {
        User user = resolveCurrentUser();
        if (user.getRole() != Role.STUDENT) {
            throw new AccessDeniedException("Only student accounts can access this resource.");
        }
        return user;
    }

    private User resolveCurrentAdvisor() {
        User user = resolveCurrentUser();
        if (user.getRole() != Role.ADVISOR) {
            throw new AccessDeniedException("Only advisor accounts can access this resource.");
        }
        return user;
    }

    private String mapIcsStatus(AppointmentStatus status) {
        return switch (status) {
            case CONFIRMED, COMPLETED -> "CONFIRMED";
            case CANCELLED -> "CANCELLED";
            case PENDING -> "TENTATIVE";
        };
    }

    private String escapeIcs(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "\\n");
    }
}
