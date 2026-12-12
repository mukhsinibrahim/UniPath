package com.advising.planner.controller;

import com.advising.planner.dto.OpportunityDTO;
import com.advising.planner.model.OpportunityType;
import com.advising.planner.service.AdminUserService;
import com.advising.planner.service.OpportunityService;
import com.advising.planner.service.SkillService;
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
import java.time.LocalDate;

/**
 * Controller for Admin Internships, Projects, and Research Opportunities management.
 */
@Controller
@RequestMapping("/admin/opportunities")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOpportunityController {

    private final OpportunityService opportunityService;
    private final SkillService skillService;
    private final AdminUserService adminUserService;

    public AdminOpportunityController(
            OpportunityService opportunityService,
            SkillService skillService,
            AdminUserService adminUserService) {
        this.opportunityService = opportunityService;
        this.skillService = skillService;
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public String listOpportunities(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "editId", required = false) Long editId,
            @RequestParam(value = "newOpportunity", required = false, defaultValue = "false") boolean newOpportunity,
            Principal principal,
            Model model) {

        OpportunityDTO opportunityForm;
        boolean editMode = false;
        boolean showOpportunityModal = newOpportunity;

        if (editId != null) {
            opportunityForm = opportunityService.getOpportunityById(editId);
            editMode = true;
            showOpportunityModal = true;
        } else {
            opportunityForm = new OpportunityDTO();
            opportunityForm.setType(OpportunityType.INTERNSHIP);
            opportunityForm.setDeadline(LocalDate.now().plusMonths(1));
        }

        populateModel(principal, model, query, opportunityForm, editMode, showOpportunityModal);
        return "admin/opportunities";
    }

    @PostMapping
    public String createOpportunity(
            @Valid @ModelAttribute("opportunityForm") OpportunityDTO opportunityForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateModel(principal, model, null, opportunityForm, false, true);
            return "admin/opportunities";
        }

        try {
            OpportunityDTO created = opportunityService.createOpportunity(opportunityForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Opportunity '" + created.getTitle() + "' created successfully.");
            return "redirect:/admin/opportunities";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateModel(principal, model, null, opportunityForm, false, true);
            return "admin/opportunities";
        }
    }

    @PostMapping("/{id}")
    public String updateOpportunity(
            @PathVariable Long id,
            @Valid @ModelAttribute("opportunityForm") OpportunityDTO opportunityForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        opportunityForm.setId(id);
        if (bindingResult.hasErrors()) {
            populateModel(principal, model, null, opportunityForm, true, true);
            return "admin/opportunities";
        }

        try {
            OpportunityDTO updated = opportunityService.updateOpportunity(id, opportunityForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Opportunity '" + updated.getTitle() + "' updated successfully.");
            return "redirect:/admin/opportunities";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateModel(principal, model, null, opportunityForm, true, true);
            return "admin/opportunities";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteOpportunity(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            opportunityService.deleteOpportunity(id);
            redirectAttributes.addFlashAttribute("successMessage", "Opportunity deleted successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/opportunities";
    }

    private void populateModel(
            Principal principal,
            Model model,
            String query,
            OpportunityDTO opportunityForm,
            boolean editMode,
            boolean showOpportunityModal) {

        model.addAttribute("currentUser", adminUserService.getUserByEmail(principal.getName()));
        model.addAttribute("opportunities", opportunityService.getAllOpportunities(query));
        model.addAttribute("allSkills", skillService.getAllSkills());
        model.addAttribute("opportunityTypes", OpportunityType.values());
        model.addAttribute("searchQuery", query != null ? query : "");
        model.addAttribute("opportunityForm", opportunityForm);
        model.addAttribute("editMode", editMode);
        model.addAttribute("showOpportunityModal", showOpportunityModal);
        model.addAttribute("pageTitle", "Manage Opportunities");
        model.addAttribute("activePage", "opportunities");
    }
}
