package com.advising.planner.controller;

import com.advising.planner.dto.CourseDTO;
import com.advising.planner.dto.SkillDTO;
import com.advising.planner.service.AdminUserService;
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
 * Controller for Admin Course Catalog & Skills management.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCourseController {

    private final CourseService courseService;
    private final SkillService skillService;
    private final AdminUserService adminUserService;

    public AdminCourseController(
            CourseService courseService,
            SkillService skillService,
            AdminUserService adminUserService) {
        this.courseService = courseService;
        this.skillService = skillService;
        this.adminUserService = adminUserService;
    }

    @GetMapping("/courses")
    public String listCourses(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "editId", required = false) Long editId,
            @RequestParam(value = "newCourse", required = false, defaultValue = "false") boolean newCourse,
            @RequestParam(value = "skills", required = false, defaultValue = "false") boolean showSkills,
            Principal principal,
            Model model) {

        CourseDTO courseForm;
        boolean editMode = false;
        boolean showCourseModal = newCourse;

        if (editId != null) {
            courseForm = courseService.getCourseById(editId);
            editMode = true;
            showCourseModal = true;
        } else {
            courseForm = new CourseDTO();
            courseForm.setCredits(3);
            courseForm.setSemesterOffered("Semester 1");
            courseForm.setCategory("Core");
        }

        populateModel(principal, model, query, courseForm, new SkillDTO(), editMode, showCourseModal, showSkills);
        return "admin/courses";
    }

    @PostMapping("/courses")
    public String createCourse(
            @Valid @ModelAttribute("courseForm") CourseDTO courseForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateModel(principal, model, null, courseForm, new SkillDTO(), false, true, false);
            return "admin/courses";
        }

        try {
            CourseDTO created = courseService.createCourse(courseForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Course " + created.getCode() + " (" + created.getTitle() + ") created successfully.");
            return "redirect:/admin/courses";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateModel(principal, model, null, courseForm, new SkillDTO(), false, true, false);
            return "admin/courses";
        }
    }

    @PostMapping("/courses/{id}")
    public String updateCourse(
            @PathVariable Long id,
            @Valid @ModelAttribute("courseForm") CourseDTO courseForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        courseForm.setId(id);
        if (bindingResult.hasErrors()) {
            populateModel(principal, model, null, courseForm, new SkillDTO(), true, true, false);
            return "admin/courses";
        }

        try {
            CourseDTO updated = courseService.updateCourse(id, courseForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Course " + updated.getCode() + " updated successfully.");
            return "redirect:/admin/courses";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateModel(principal, model, null, courseForm, new SkillDTO(), true, true, false);
            return "admin/courses";
        }
    }

    @PostMapping("/courses/{id}/delete")
    public String deleteCourse(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            courseService.deleteCourse(id);
            redirectAttributes.addFlashAttribute("successMessage", "Course deleted successfully.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/courses";
    }

    @PostMapping("/skills")
    public String createSkill(
            @Valid @ModelAttribute("skillForm") SkillDTO skillForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            CourseDTO emptyCourse = new CourseDTO();
            emptyCourse.setCredits(3);
            populateModel(principal, model, null, emptyCourse, skillForm, false, false, true);
            return "admin/courses";
        }

        try {
            SkillDTO created = skillService.createSkill(skillForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Skill '" + created.getName() + "' added successfully.");
            return "redirect:/admin/courses?skills=true";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            CourseDTO emptyCourse = new CourseDTO();
            emptyCourse.setCredits(3);
            populateModel(principal, model, null, emptyCourse, skillForm, false, false, true);
            return "admin/courses";
        }
    }

    @PostMapping("/skills/{id}/delete")
    public String deleteSkill(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            skillService.deleteSkill(id);
            redirectAttributes.addFlashAttribute("successMessage", "Skill deleted successfully.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/courses?skills=true";
    }

    private void populateModel(
            Principal principal,
            Model model,
            String query,
            CourseDTO courseForm,
            SkillDTO skillForm,
            boolean editMode,
            boolean showCourseModal,
            boolean showSkillsDrawer) {

        model.addAttribute("currentUser", adminUserService.getUserByEmail(principal.getName()));
        model.addAttribute("courses", courseService.getAllCourses(query));
        model.addAttribute("allCourses", courseService.getAllCourses(null));
        model.addAttribute("skills", skillService.getAllSkills());
        model.addAttribute("searchQuery", query != null ? query : "");
        model.addAttribute("courseForm", courseForm);
        model.addAttribute("skillForm", skillForm);
        model.addAttribute("editMode", editMode);
        model.addAttribute("showCourseModal", showCourseModal);
        model.addAttribute("showSkillsDrawer", showSkillsDrawer);
        model.addAttribute("pageTitle", "Manage Courses & Skills");
        model.addAttribute("activePage", "courses");
    }
}
