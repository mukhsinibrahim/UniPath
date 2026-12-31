package com.advising.planner.controller;

import com.advising.planner.dto.ContactMethodDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.model.ContactType;
import com.advising.planner.service.DegreeAuditService;
import com.advising.planner.service.StudentContactService;
import com.advising.planner.service.StudentPlannerService;
import jakarta.validation.Valid;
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

/**
 * Controller for the Student Academic Profile, Transcript, Multi-Channel Contact Preferences, and Password Update.
 */
@Controller
@RequestMapping("/student/profile")
@PreAuthorize("hasRole('STUDENT')")
public class StudentProfileController {

    private final DegreeAuditService degreeAuditService;
    private final StudentPlannerService studentPlannerService;
    private final StudentContactService studentContactService;

    public StudentProfileController(
            DegreeAuditService degreeAuditService,
            StudentPlannerService studentPlannerService,
            StudentContactService studentContactService) {
        this.degreeAuditService = degreeAuditService;
        this.studentPlannerService = studentPlannerService;
        this.studentContactService = studentContactService;
    }

    @GetMapping
    public String profile(Model model) {
        if (!model.containsAttribute("contactForm")) {
            ContactMethodDTO form = new ContactMethodDTO();
            form.setType(ContactType.WHATSAPP);
            model.addAttribute("contactForm", form);
        }
        populateProfileModel(model);
        return "student/profile";
    }

    @PostMapping("/contacts")
    public String addOrUpdateContact(
            @Valid @ModelAttribute("contactForm") ContactMethodDTO contactForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateProfileModel(model);
            return "student/profile";
        }

        try {
            ContactMethodDTO saved = studentContactService.addOrUpdateContactMethod(contactForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Saved " + saved.getTypeLabel() + " (" + saved.getValue()
                            + "). Demo verification OTP: " + saved.getDemoOtpCode()
                            + " — enter this code below to verify your channel.");
            return "redirect:/student/profile#contacts";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateProfileModel(model);
            return "student/profile";
        }
    }

    @PostMapping("/contacts/{id}/verify")
    public String verifyOtp(
            @PathVariable Long id,
            @RequestParam("otpCode") String otpCode,
            RedirectAttributes redirectAttributes) {

        try {
            ContactMethodDTO verified = studentContactService.verifyOtp(id, otpCode);
            redirectAttributes.addFlashAttribute("successMessage",
                    verified.getTypeLabel() + " (" + verified.getValue() + ") is now verified.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/profile#contacts";
    }

    @PostMapping("/contacts/{id}/resend-otp")
    public String resendOtp(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            ContactMethodDTO resent = studentContactService.resendOtp(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "New demo verification OTP for " + resent.getValue() + ": " + resent.getDemoOtpCode());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/profile#contacts";
    }

    @PostMapping("/contacts/{id}/toggle")
    public String toggleActive(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            ContactMethodDTO updated = studentContactService.toggleActive(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    updated.getTypeLabel() + " (" + updated.getValue() + ") is now "
                            + (updated.isActive() ? "Active" : "Paused") + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/profile#contacts";
    }

    @PostMapping("/contacts/{id}/delete")
    public String deleteContact(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            studentContactService.deleteContactMethod(id);
            redirectAttributes.addFlashAttribute("successMessage", "Contact method removed.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/profile#contacts";
    }

    @PostMapping("/password")
    public String changePassword(
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            RedirectAttributes redirectAttributes) {

        try {
            studentContactService.changePassword(currentPassword, newPassword, confirmPassword);
            redirectAttributes.addFlashAttribute("passwordSuccessMessage",
                    "Your password has been updated successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("passwordErrorMessage", ex.getMessage());
        }
        return "redirect:/student/profile#security";
    }

    @PostMapping("/avatar")
    public String uploadAvatar(
            @RequestParam("avatarFile") MultipartFile avatarFile,
            RedirectAttributes redirectAttributes) {
        try {
            studentContactService.updateAvatar(avatarFile);
            redirectAttributes.addFlashAttribute("avatarSuccessMessage",
                    "Profile picture updated successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("avatarErrorMessage", ex.getMessage());
        }
        return "redirect:/student/profile";
    }

    @PostMapping("/program")
    public String updateProgram(
            @RequestParam(value = "programId", required = false) Long programId,
            RedirectAttributes redirectAttributes) {
        try {
            var selected = studentPlannerService.selectActiveProgram(programId);
            redirectAttributes.addFlashAttribute("programSuccessMessage",
                    "Academic program updated to " + selected.getCode() + " — " + selected.getName() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("programErrorMessage", ex.getMessage());
        }
        return "redirect:/student/profile#program";
    }

    private void populateProfileModel(Model model) {
        StudentDashboardDTO dashboard = degreeAuditService.getStudentDashboard();
        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("transcriptCourses", studentPlannerService.getTranscriptCourses());
        model.addAttribute("contacts", studentContactService.getContactMethods());
        model.addAttribute("contactTypes", ContactType.values());
        model.addAttribute("activePrograms", studentPlannerService.getActivePrograms());
        model.addAttribute("latestProgramRequest", studentPlannerService.getLatestProgramRequestForCurrentStudent());
        model.addAttribute("pageTitle", "Academic Profile & Preferences");
        model.addAttribute("activePage", "profile");
    }
}
