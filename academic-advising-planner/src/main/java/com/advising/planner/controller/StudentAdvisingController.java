package com.advising.planner.controller;

import com.advising.planner.dto.AppointmentDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.service.AppointmentService;
import com.advising.planner.service.DegreeAuditService;
import jakarta.persistence.OptimisticLockException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

/**
 * Controller for Student Advisor Appointment Scheduling, Cancellation, and .ics Calendar Export.
 */
@Controller
@RequestMapping("/student/advising")
@PreAuthorize("hasRole('STUDENT')")
public class StudentAdvisingController {

    private final DegreeAuditService degreeAuditService;
    private final AppointmentService appointmentService;

    public StudentAdvisingController(
            DegreeAuditService degreeAuditService,
            AppointmentService appointmentService) {
        this.degreeAuditService = degreeAuditService;
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public String advisingPage(Model model) {
        StudentDashboardDTO dashboard = degreeAuditService.getStudentDashboard();
        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("assignedAdvisor", appointmentService.getAssignedAdvisorForCurrentStudent());
        model.addAttribute("availableSlots", appointmentService.getAvailableSlotsForCurrentStudent());
        model.addAttribute("appointments", appointmentService.getAppointmentsForCurrentStudent());
        model.addAttribute("pageTitle", "Academic Advising & Appointments");
        model.addAttribute("activePage", "advising");
        return "student/advising";
    }

    @PostMapping("/book")
    public String bookSlot(
            @RequestParam("slotId") Long slotId,
            @RequestParam("meetingAgenda") String meetingAgenda,
            @RequestParam(value = "prepNotes", required = false) String prepNotes,
            RedirectAttributes redirectAttributes) {
        try {
            AppointmentDTO booked = appointmentService.bookAppointment(slotId, meetingAgenda, prepNotes);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Appointment #" + booked.getId() + " requested for '" + booked.getMeetingAgenda() + "'.");
        } catch (ObjectOptimisticLockingFailureException | OptimisticLockException ex) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Another student just booked this slot. Please select another available advising time.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/advising";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancelAppointment(
            @PathVariable Long id,
            @RequestParam(value = "reason", required = false) String reason,
            RedirectAttributes redirectAttributes) {
        try {
            appointmentService.cancelAppointmentByStudent(id, reason);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Appointment #" + id + " cancelled and the slot has been released.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/advising";
    }

    @GetMapping("/appointments/{id}/ics")
    public ResponseEntity<byte[]> downloadIcs(@PathVariable Long id) {
        String icsContent = appointmentService.generateIcsContent(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"edupath-appointment-" + id + ".ics\"")
                .contentType(MediaType.parseMediaType("text/calendar; charset=UTF-8"))
                .body(icsContent.getBytes(StandardCharsets.UTF_8));
    }
}
