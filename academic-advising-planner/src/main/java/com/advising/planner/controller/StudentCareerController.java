package com.advising.planner.controller;

import com.advising.planner.dto.CareerPathDTO;
import com.advising.planner.dto.PlanCourseDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.service.DegreeAuditService;
import com.advising.planner.service.StudentCareerService;
import com.advising.planner.service.StudentPlannerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller for the Student Career Path Explorer and Rule-Based Course Recommendation Engine.
 */
@Controller
@RequestMapping("/student/careers")
@PreAuthorize("hasRole('STUDENT')")
public class StudentCareerController {

    private final DegreeAuditService degreeAuditService;
    private final StudentCareerService studentCareerService;
    private final StudentPlannerService studentPlannerService;

    public StudentCareerController(
            DegreeAuditService degreeAuditService,
            StudentCareerService studentCareerService,
            StudentPlannerService studentPlannerService) {
        this.degreeAuditService = degreeAuditService;
        this.studentCareerService = studentCareerService;
        this.studentPlannerService = studentPlannerService;
    }

    @GetMapping
    public String exploreCareers(
            @RequestParam(value = "scope", required = false, defaultValue = "program") String scope,
            Model model) {
        boolean showAll = "all".equalsIgnoreCase(scope);
        StudentDashboardDTO dashboard = degreeAuditService.getStudentDashboard();
        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("careers", studentCareerService.getCareerExplorerCards(showAll));
        model.addAttribute("recommendations", studentCareerService.getRecommendedCourses());
        model.addAttribute("showAll", showAll);
        model.addAttribute("currentScope", showAll ? "all" : "program");
        model.addAttribute("programScoped", !showAll && dashboard.getAcademicProgramName() != null);
        model.addAttribute("pageTitle", "Career Path Explorer");
        model.addAttribute("activePage", "careers");
        return "student/careers";
    }

    @PostMapping("/target")
    public String setTargetCareer(
            @RequestParam("careerPathId") Long careerPathId,
            RedirectAttributes redirectAttributes) {
        try {
            CareerPathDTO updated = studentPlannerService.updateTargetCareer(careerPathId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Target career path updated to " + updated.getTitle() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/careers";
    }

    @PostMapping("/recommendations/add")
    public String addRecommendedCourseToPlanner(
            @RequestParam("courseId") Long courseId,
            @RequestParam(value = "semesterNumber", defaultValue = "4") Integer semesterNumber,
            RedirectAttributes redirectAttributes) {
        try {
            PlanCourseDTO added = studentPlannerService.addCourseToPlan(
                    courseId, semesterNumber, PlanCourseStatus.PLANNED, null);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Added " + added.getCourseCode() + " (" + added.getCourseTitle() + ") to Semester "
                            + added.getSemesterNumber() + " in your degree plan.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/careers";
    }
}
