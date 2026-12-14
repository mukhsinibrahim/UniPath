package com.advising.planner.controller;

import com.advising.planner.dto.AdvisorDashboardDTO;
import com.advising.planner.dto.AdvisorStudentSummaryDTO;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.service.AdvisorService;
import com.advising.planner.service.AppointmentService;
import com.advising.planner.service.NotificationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * Controller for Academic Advisor Portal pages: Dashboard, Assigned Students & Plan Review,
 * Advising Slot Management, Appointment Lifecycle, .ics Export, and Delivery Outbox.
 */
@Controller
@RequestMapping("/advisor")
@PreAuthorize("hasRole('ADVISOR')")
public class AdvisorController {

    private final AdvisorService advisorService;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;

    public AdvisorController(
            AdvisorService advisorService,
            AppointmentService appointmentService,
            NotificationService notificationService) {
        this.advisorService = advisorService;
        this.appointmentService = appointmentService;
        this.notificationService = notificationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        AdvisorDashboardDTO dashboard = advisorService.getAdvisorDashboard();
        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("pageTitle", "Advisor Workspace");
        model.addAttribute("activePage", "dashboard");
        return "advisor/dashboard";
    }

    @GetMapping("/students")
    public String assignedStudents(Model model) {
        AdvisorDashboardDTO dashboard = advisorService.getAdvisorDashboard();
        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("students", advisorService.getAssignedStudents());
        model.addAttribute("pageTitle", "Assigned Students & Plan Review");
        model.addAttribute("activePage", "students");
        return "advisor/students";
    }

    @PostMapping("/students/{studentId}/review")
    public String reviewStudentPlan(
            @PathVariable Long studentId,
            @RequestParam("decision") AcademicPlanStatus decision,
            @RequestParam(value = "advisorFeedback", required = false) String advisorFeedback,
            RedirectAttributes redirectAttributes) {
        try {
            AdvisorStudentSummaryDTO updated = advisorService.reviewStudentPlan(studentId, decision, advisorFeedback);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Updated " + updated.getFullName() + "'s academic plan status to "
                            + updated.getPlanStatusLabel() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/advisor/students";
    }

    @GetMapping("/appointments")
    public String appointmentsAndOutbox(Model model) {
        AdvisorDashboardDTO dashboard = advisorService.getAdvisorDashboard();
        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("slots", appointmentService.getSlotsForCurrentAdvisor());
        model.addAttribute("appointments", appointmentService.getAppointmentsForCurrentAdvisor());
        model.addAttribute("deliveryLogs", notificationService.getRecentDeliveryLogs());
        model.addAttribute("defaultSlotDate", LocalDate.now(ZoneOffset.UTC).plusDays(1));
        model.addAttribute("pageTitle", "Advising Appointments & Notification Outbox");
        model.addAttribute("activePage", "appointments");
        return "advisor/appointments";
    }

    @PostMapping("/slots")
    public String createSlot(
            @RequestParam("slotDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate slotDate,
            @RequestParam("startTime") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam("endTime") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam("locationOrLink") String locationOrLink,
            RedirectAttributes redirectAttributes) {
        try {
            ZonedDateTime startUtc = ZonedDateTime.of(slotDate, startTime, ZoneOffset.UTC);
            ZonedDateTime endUtc = ZonedDateTime.of(slotDate, endTime, ZoneOffset.UTC);
            appointmentService.createAdvisorSlot(startUtc, endUtc, locationOrLink);
            redirectAttributes.addFlashAttribute("successMessage", "New advising slot published.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/advisor/appointments";
    }

    @PostMapping("/appointments/{id}/confirm")
    public String confirmAppointment(
            @PathVariable Long id,
            @RequestParam(value = "advisorNotes", required = false) String advisorNotes,
            RedirectAttributes redirectAttributes) {
        try {
            appointmentService.confirmAppointment(id, advisorNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment #" + id + " confirmed.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/advisor/appointments";
    }

    @PostMapping("/appointments/{id}/complete")
    public String completeAppointment(
            @PathVariable Long id,
            @RequestParam(value = "advisorNotes", required = false) String advisorNotes,
            RedirectAttributes redirectAttributes) {
        try {
            appointmentService.completeAppointment(id, advisorNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment #" + id + " marked completed.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/advisor/appointments";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancelAppointment(
            @PathVariable Long id,
            @RequestParam(value = "advisorNotes", required = false) String advisorNotes,
            RedirectAttributes redirectAttributes) {
        try {
            appointmentService.cancelAppointment(id, advisorNotes);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Appointment #" + id + " cancelled and slot released.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/advisor/appointments";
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
