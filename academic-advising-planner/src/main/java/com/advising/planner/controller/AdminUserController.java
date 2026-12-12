package com.advising.planner.controller;

import com.advising.planner.dto.AdvisorCreateDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.service.AdminUserService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Controller for Admin User, Advisor creation, and Student-Advisor assignment management.
 */
@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public String listUsers(
            @RequestParam(value = "tab", required = false, defaultValue = "advisors") String tab,
            @RequestParam(value = "newAdvisor", required = false, defaultValue = "false") boolean newAdvisor,
            Principal principal,
            Model model) {

        String normalizedTab = "students".equalsIgnoreCase(tab) ? "students" : "advisors";
        populateModel(principal, model, normalizedTab, new AdvisorCreateDTO(), newAdvisor);
        return "admin/users";
    }

    @PostMapping("/advisors")
    public String createAdvisor(
            @Valid @ModelAttribute("advisorForm") AdvisorCreateDTO advisorForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateModel(principal, model, "advisors", advisorForm, true);
            return "admin/users";
        }

        try {
            UserResponseDTO created = adminUserService.createAdvisor(advisorForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Advisor account for " + created.getFullName() + " created successfully.");
            return "redirect:/admin/users?tab=advisors";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateModel(principal, model, "advisors", advisorForm, true);
            return "admin/users";
        }
    }

    @PostMapping("/students/{studentId}/assign-advisor")
    public String assignAdvisor(
            @PathVariable Long studentId,
            @RequestParam(value = "advisorId", required = false) Long advisorId,
            RedirectAttributes redirectAttributes) {

        try {
            UserResponseDTO updated = adminUserService.assignAdvisor(studentId, advisorId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Assigned " + updated.getAssignedAdvisorName() + " as advisor for " + updated.getFullName() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users?tab=students";
    }

    private void populateModel(
            Principal principal,
            Model model,
            String activeTab,
            AdvisorCreateDTO advisorForm,
            boolean showAdvisorModal) {

        model.addAttribute("currentUser", adminUserService.getUserByEmail(principal.getName()));
        model.addAttribute("advisors", adminUserService.listAdvisors());
        model.addAttribute("students", adminUserService.listStudents());
        model.addAttribute("advisorForm", advisorForm);
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("showAdvisorModal", showAdvisorModal);
        model.addAttribute("pageTitle", "Users & Advisors");
        model.addAttribute("activePage", "users");
    }
}
