package com.advising.planner.controller;

import com.advising.planner.dto.ProgressChartDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.service.DegreeAuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Controller for the Student Hub visual progress dashboard and Chart.js progress JSON endpoint.
 */
@Controller
@PreAuthorize("hasRole('STUDENT')")
public class StudentDashboardController {

    private final DegreeAuditService degreeAuditService;

    public StudentDashboardController(DegreeAuditService degreeAuditService) {
        this.degreeAuditService = degreeAuditService;
    }

    @GetMapping("/student/dashboard")
    public String dashboard(Model model) {
        StudentDashboardDTO dashboard = degreeAuditService.getStudentDashboard();
        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("pageTitle", "Student Hub");
        model.addAttribute("activePage", "dashboard");
        return "student/dashboard";
    }

    @GetMapping("/api/student/progress")
    @ResponseBody
    public ProgressChartDTO progressData() {
        return degreeAuditService.getProgressChartData();
    }
}
