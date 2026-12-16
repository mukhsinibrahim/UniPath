package com.advising.planner.controller;

import com.advising.planner.dto.AdvisorDashboardDTO;
import com.advising.planner.dto.AdvisorStudentSummaryDTO;
import com.advising.planner.dto.ContactMethodDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.ContactType;
import com.advising.planner.service.AdvisorService;
import com.advising.planner.service.AppointmentService;
import com.advising.planner.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Controller for Academic Advisor Portal pages: Dashboard, Assigned Students & Plan Review,
 * Advising Slot Management, Appointment Lifecycle, .ics Export, and Delivery Outbox.
 */
@Controller
@RequestMapping("/advisor")
@PreAuthorize("hasRole('ADVISOR')")
public class AdvisorController {

    private static final List<String> ACADEMIC_RANKS = List.of(
            "Tutorial Assistant",
            "Assistant Lecturer",
            "Lecturer",
            "Senior Lecturer",
            "Associate Professor",
            "Professor",
            "Industry Mentor"
    );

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

    @PostMapping("/students/{studentId}/verify-grades")
    public String verifyStudentGrades(
            @PathVariable Long studentId,
            RedirectAttributes redirectAttributes) {
        try {
            AdvisorStudentSummaryDTO updated = advisorService.verifyStudentGrades(studentId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Verified all completed course grades for " + updated.getFullName() + ".");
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
            @RequestParam(value = "meetingPlatform", required = false, defaultValue = "In-Person") String meetingPlatform,
            @RequestParam(value = "locationOrLink", required = false) String locationOrLink,
            @RequestParam(value = "meetingLink", required = false) String meetingLink,
            @RequestParam(value = "meetingId", required = false) String meetingId,
            @RequestParam(value = "meetingPasscode", required = false) String meetingPasscode,
            RedirectAttributes redirectAttributes) {
        try {
            ZonedDateTime startUtc = ZonedDateTime.of(slotDate, startTime, ZoneOffset.UTC);
            ZonedDateTime endUtc = ZonedDateTime.of(slotDate, endTime, ZoneOffset.UTC);
            appointmentService.createAdvisorSlot(
                    startUtc, endUtc, meetingPlatform, locationOrLink, meetingLink, meetingId, meetingPasscode);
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

    @GetMapping("/profile")
    public String advisorProfile(Model model) {
        if (!model.containsAttribute("contactForm")) {
            ContactMethodDTO form = new ContactMethodDTO();
            form.setType(ContactType.WHATSAPP);
            model.addAttribute("contactForm", form);
        }
        populateAdvisorProfileModel(model);
        return "advisor/profile";
    }

    @PostMapping("/profile/avatar")
    public String uploadAdvisorAvatar(
            @RequestParam("avatarFile") MultipartFile avatarFile,
            RedirectAttributes redirectAttributes) {
        try {
            advisorService.updateAdvisorAvatar(avatarFile);
            redirectAttributes.addFlashAttribute("avatarSuccessMessage", "Profile picture updated successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("avatarErrorMessage", ex.getMessage());
        }
        return "redirect:/advisor/profile";
    }

    @PostMapping("/profile/credentials")
    public String updateAdvisorCredentials(
            @RequestParam("fullName") String fullName,
            @RequestParam(value = "department", required = false) String department,
            @RequestParam("academicRank") String academicRank,
            @RequestParam("institutionStatus") String institutionStatus,
            @RequestParam("highestQualification") String highestQualification,
            @RequestParam(value = "yearsOfExperience", defaultValue = "1") Integer yearsOfExperience,
            @RequestParam(value = "specialization", required = false) String specialization,
            @RequestParam(value = "bioSummary", required = false) String bioSummary,
            @RequestParam(value = "cvFile", required = false) MultipartFile cvFile,
            RedirectAttributes redirectAttributes) {
        try {
            advisorService.updateAdvisorCredentials(
                    fullName, department, academicRank, institutionStatus,
                    highestQualification, yearsOfExperience, specialization, bioSummary, cvFile);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Advisor credentials and CV profile updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/advisor/profile";
    }

    @PostMapping("/profile/contacts")
    public String addOrUpdateAdvisorContact(
            @Valid @ModelAttribute("contactForm") ContactMethodDTO contactForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateAdvisorProfileModel(model);
            return "advisor/profile";
        }
        try {
            ContactMethodDTO saved = advisorService.addOrUpdateAdvisorContact(contactForm);
            redirectAttributes.addFlashAttribute("contactSuccessMessage",
                    "Saved " + saved.getTypeLabel() + " (" + saved.getValue()
                            + "). Demo verification OTP: " + saved.getDemoOtpCode()
                            + " — enter this code below to verify your channel.");
            return "redirect:/advisor/profile#contacts";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("contactErrorMessage", ex.getMessage());
            populateAdvisorProfileModel(model);
            return "advisor/profile";
        }
    }

    @PostMapping("/profile/contacts/{id}/verify")
    public String verifyAdvisorContactOtp(
            @PathVariable Long id,
            @RequestParam("otpCode") String otpCode,
            RedirectAttributes redirectAttributes) {
        try {
            ContactMethodDTO verified = advisorService.verifyAdvisorContactOtp(id, otpCode);
            redirectAttributes.addFlashAttribute("contactSuccessMessage",
                    verified.getTypeLabel() + " (" + verified.getValue() + ") is now verified.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("contactErrorMessage", ex.getMessage());
        }
        return "redirect:/advisor/profile#contacts";
    }

    @PostMapping("/profile/contacts/{id}/resend-otp")
    public String resendAdvisorContactOtp(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            ContactMethodDTO resent = advisorService.resendAdvisorContactOtp(id);
            redirectAttributes.addFlashAttribute("contactSuccessMessage",
                    "New demo verification OTP for " + resent.getValue() + ": " + resent.getDemoOtpCode());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("contactErrorMessage", ex.getMessage());
        }
        return "redirect:/advisor/profile#contacts";
    }

    @PostMapping("/profile/contacts/{id}/toggle")
    public String toggleAdvisorContactActive(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            ContactMethodDTO updated = advisorService.toggleAdvisorContactActive(id);
            redirectAttributes.addFlashAttribute("contactSuccessMessage",
                    updated.getTypeLabel() + " (" + updated.getValue() + ") is now "
                            + (updated.isActive() ? "Active" : "Paused") + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("contactErrorMessage", ex.getMessage());
        }
        return "redirect:/advisor/profile#contacts";
    }

    @PostMapping("/profile/contacts/{id}/delete")
    public String deleteAdvisorContact(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            advisorService.deleteAdvisorContact(id);
            redirectAttributes.addFlashAttribute("contactSuccessMessage", "Contact method removed.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("contactErrorMessage", ex.getMessage());
        }
        return "redirect:/advisor/profile#contacts";
    }

    @PostMapping("/profile/password")
    public String changeAdvisorPassword(
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            RedirectAttributes redirectAttributes) {
        try {
            advisorService.changeAdvisorPassword(currentPassword, newPassword, confirmPassword);
            redirectAttributes.addFlashAttribute("passwordSuccessMessage",
                    "Your password has been updated successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("passwordErrorMessage", ex.getMessage());
        }
        return "redirect:/advisor/profile#security";
    }

    private void populateAdvisorProfileModel(Model model) {
        UserResponseDTO profileUser = advisorService.getAdvisorProfileDto();
        model.addAttribute("currentUser", profileUser);
        model.addAttribute("advisorProfile", profileUser);
        model.addAttribute("academicRanks", ACADEMIC_RANKS);
        model.addAttribute("contacts", advisorService.getAdvisorContacts());
        model.addAttribute("contactTypes", ContactType.values());
        model.addAttribute("pageTitle", "Advisor Profile & Credentials");
        model.addAttribute("activePage", "profile");
    }
}
