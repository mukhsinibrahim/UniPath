package com.advising.planner.controller;

import com.advising.planner.dto.CareerPathDTO;
import com.advising.planner.dto.CourseDTO;
import com.advising.planner.dto.PlanCourseDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.dto.WhatIfRequestDTO;
import com.advising.planner.dto.WhatIfResultDTO;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.service.DegreeAuditService;
import com.advising.planner.service.StudentPlannerService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Controller for the Student Interactive Degree & Course Planner and Read-Only "What-If" Scenario Simulator.
 */
@Controller
@PreAuthorize("hasRole('STUDENT')")
public class StudentPlannerController {

    private final StudentPlannerService studentPlannerService;
    private final DegreeAuditService degreeAuditService;

    public StudentPlannerController(
            StudentPlannerService studentPlannerService,
            DegreeAuditService degreeAuditService) {
        this.studentPlannerService = studentPlannerService;
        this.degreeAuditService = degreeAuditService;
    }

    @GetMapping("/student/planner")
    public String planner(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "category", required = false, defaultValue = "ALL") String category,
            @RequestParam(value = "scope", required = false, defaultValue = "program") String scope,
            Model model) {

        boolean showAll = "all".equalsIgnoreCase(scope);
        StudentDashboardDTO dashboard = degreeAuditService.getStudentDashboard();
        List<PlanCourseDTO> plannedCourses = studentPlannerService.getPlanCourses();
        if (plannedCourses == null) {
            plannedCourses = List.of();
        }
        List<CourseDTO> catalogCourses = studentPlannerService.getCourseCatalog(query, category, showAll);
        if (catalogCourses == null) {
            catalogCourses = List.of();
        }
        List<CourseDTO> allCourses = studentPlannerService.getCourseCatalog(null, "ALL", true);
        if (allCourses == null) {
            allCourses = List.of();
        }
        List<CareerPathDTO> careers = studentPlannerService.getCareersForCurrentStudent(showAll);
        if (careers == null) {
            careers = List.of();
        }

        List<Integer> semesterNumbers = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8));
        Map<Integer, List<PlanCourseDTO>> semesterMap = new LinkedHashMap<>();
        Map<Integer, Integer> semesterCredits = new LinkedHashMap<>();
        for (int sem = 1; sem <= 8; sem++) {
            Integer key = Integer.valueOf(sem);
            semesterMap.put(key, new ArrayList<>());
            semesterCredits.put(key, 0);
        }
        for (PlanCourseDTO course : plannedCourses) {
            Integer sem = course.getSemesterNumber();
            if (sem != null && semesterMap.containsKey(sem)) {
                semesterMap.get(sem).add(course);
                int credits = course.getCredits() != null ? course.getCredits() : 0;
                semesterCredits.put(sem, semesterCredits.get(sem) + credits);
            }
        }

        Set<Long> plannedCourseIds = studentPlannerService.getPlannedCourseIds();

        boolean hasUpperSemesters = plannedCourses.stream()
                .anyMatch(c -> c.getSemesterNumber() != null && c.getSemesterNumber() >= 7);

        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("semesterNumbers", semesterNumbers);
        model.addAttribute("semesterMap", semesterMap);
        model.addAttribute("semesterCredits", semesterCredits);
        model.addAttribute("plannedCourseIds", plannedCourseIds);
        model.addAttribute("roadmapEmpty", plannedCourses.isEmpty());
        model.addAttribute("hasUpperSemesters", hasUpperSemesters);
        model.addAttribute("catalogCourses", catalogCourses);
        model.addAttribute("allCourses", allCourses);
        model.addAttribute("careers", careers);
        model.addAttribute("searchQuery", query != null ? query : "");
        model.addAttribute("selectedCategory", category != null && !category.isBlank() ? category : "ALL");
        model.addAttribute("showAll", showAll);
        model.addAttribute("currentScope", showAll ? "all" : "program");
        model.addAttribute("programScoped", !showAll && dashboard.getAcademicProgramName() != null);
        model.addAttribute("planStatuses", PlanCourseStatus.values());
        model.addAttribute("reviewHistory", studentPlannerService.getPlanReviewHistory());
        model.addAttribute("pageTitle", "Degree & Course Planner");
        model.addAttribute("activePage", "planner");
        return "student/planner";
    }

    @PostMapping({"/student/planner/add", "/student/planner/courses"})
    public String addCourseToPlan(
            @RequestParam("courseId") Long courseId,
            @RequestParam("semesterNumber") Integer semesterNumber,
            @RequestParam(value = "status", defaultValue = "PLANNED") PlanCourseStatus status,
            @RequestParam(value = "grade", required = false) String grade,
            RedirectAttributes redirectAttributes) {

        try {
            PlanCourseDTO added = studentPlannerService.addCourseToPlan(courseId, semesterNumber, status, grade);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Added " + added.getCourseCode() + " (" + added.getCourseTitle() + ") to Semester "
                            + added.getSemesterNumber() + ".");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("prereqErrorMessage", ex.getMessage());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/planner";
    }

    @PostMapping("/student/planner/auto-populate")
    public String autoPopulateRoadmap(RedirectAttributes redirectAttributes) {
        try {
            int count = studentPlannerService.autoPopulateProgramRoadmap();
            redirectAttributes.addFlashAttribute("successMessage",
                    "Loaded " + count + " recommended starter course(s) from your academic program into your degree roadmap.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/planner";
    }

    @PostMapping("/student/planner/courses/{planId}/remove")
    public String removeCourseFromPlan(
            @PathVariable Long planId,
            RedirectAttributes redirectAttributes) {

        try {
            studentPlannerService.removeCourseFromPlan(planId);
            redirectAttributes.addFlashAttribute("successMessage", "Course removed from your degree plan.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/planner";
    }

    @PostMapping("/student/planner/career")
    public String updateTargetCareer(
            @RequestParam("careerPathId") Long careerPathId,
            RedirectAttributes redirectAttributes) {

        try {
            CareerPathDTO updated = studentPlannerService.updateTargetCareer(careerPathId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Target career updated to " + updated.getTitle() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/planner";
    }

    @PostMapping("/student/planner/submit")
    public String submitPlan(RedirectAttributes redirectAttributes) {
        try {
            studentPlannerService.submitPlanForApproval();
            redirectAttributes.addFlashAttribute("successMessage",
                    "Your degree plan has been submitted to your academic advisor for approval.");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/planner";
    }

    @PostMapping("/api/student/what-if")
    @ResponseBody
    public ResponseEntity<?> simulateWhatIf(@RequestBody WhatIfRequestDTO request) {
        try {
            WhatIfResultDTO result = degreeAuditService.simulateWhatIf(request);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }
}
