package com.advising.planner.controller;

import com.advising.planner.dto.CareerPathDTO;
import com.advising.planner.service.AdminUserService;
import com.advising.planner.service.CareerPathService;
import com.advising.planner.service.CourseService;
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

/**
 * Controller for Admin Career Path & Skill/Course Matrix management.
 */
@Controller
@RequestMapping("/admin/careers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCareerController {

    private final CareerPathService careerPathService;
    private final SkillService skillService;
    private final CourseService courseService;
    private final AdminUserService adminUserService;

    public AdminCareerController(
            CareerPathService careerPathService,
            SkillService skillService,
            CourseService courseService,
            AdminUserService adminUserService) {
        this.careerPathService = careerPathService;
        this.skillService = skillService;
        this.courseService = courseService;
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public String listCareers(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "editId", required = false) Long editId,
            @RequestParam(value = "newCareer", required = false, defaultValue = "false") boolean newCareer,
            Principal principal,
            Model model) {

        CareerPathDTO careerForm;
        boolean editMode = false;
        boolean showCareerModal = newCareer;

        if (editId != null) {
            careerForm = careerPathService.getCareerPathById(editId);
            editMode = true;
            showCareerModal = true;
        } else {
            careerForm = new CareerPathDTO();
            careerForm.setDemandLevel("High");
        }

        populateModel(principal, model, query, careerForm, editMode, showCareerModal);
        return "admin/careers";
    }

    @PostMapping
    public String createCareerPath(
            @Valid @ModelAttribute("careerForm") CareerPathDTO careerForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateModel(principal, model, null, careerForm, false, true);
            return "admin/careers";
        }

        try {
            CareerPathDTO created = careerPathService.createCareerPath(careerForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Career path '" + created.getTitle() + "' created successfully.");
            return "redirect:/admin/careers";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateModel(principal, model, null, careerForm, false, true);
            return "admin/careers";
        }
    }

    @PostMapping("/{id}")
    public String updateCareerPath(
            @PathVariable Long id,
            @Valid @ModelAttribute("careerForm") CareerPathDTO careerForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        careerForm.setId(id);
        if (bindingResult.hasErrors()) {
            populateModel(principal, model, null, careerForm, true, true);
            return "admin/careers";
        }

        try {
            CareerPathDTO updated = careerPathService.updateCareerPath(id, careerForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Career path '" + updated.getTitle() + "' updated successfully.");
            return "redirect:/admin/careers";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateModel(principal, model, null, careerForm, true, true);
            return "admin/careers";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteCareerPath(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            careerPathService.deleteCareerPath(id);
            redirectAttributes.addFlashAttribute("successMessage", "Career path deleted successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/careers";
    }

    private void populateModel(
            Principal principal,
            Model model,
            String query,
            CareerPathDTO careerForm,
            boolean editMode,
            boolean showCareerModal) {

        model.addAttribute("currentUser", adminUserService.getUserByEmail(principal.getName()));
        model.addAttribute("careers", careerPathService.getAllCareerPaths(query));
        model.addAttribute("allSkills", skillService.getAllSkills());
        model.addAttribute("allCourses", courseService.getAllCourses(null));
        model.addAttribute("searchQuery", query != null ? query : "");
        model.addAttribute("careerForm", careerForm);
        model.addAttribute("editMode", editMode);
        model.addAttribute("showCareerModal", showCareerModal);
        model.addAttribute("pageTitle", "Manage Career Paths");
        model.addAttribute("activePage", "careers");
    }
}
