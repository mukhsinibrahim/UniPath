package com.advising.planner.controller;

import com.advising.planner.dto.AdminDashboardStatsDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.service.AdminUserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.List;

/**
 * Controller for the System Administration dashboard.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminUserService adminUserService;

    public AdminController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        UserResponseDTO currentUser = adminUserService.getUserByEmail(principal.getName());
        AdminDashboardStatsDTO stats = adminUserService.getDashboardStats();
        List<UserResponseDTO> users = adminUserService.listAllUsers();

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("stats", stats);
        model.addAttribute("totalStudents", stats.getTotalStudents());
        model.addAttribute("totalAdvisors", stats.getTotalAdvisors());
        model.addAttribute("totalCourses", stats.getTotalCourses());
        model.addAttribute("activeCareerPaths", stats.getActiveCareerPaths());
        model.addAttribute("totalUsers", stats.getTotalUsers());
        model.addAttribute("activeProgramsCount", stats.getActivePrograms());
        model.addAttribute("pendingProgramRequestsCount", stats.getPendingProgramRequests());
        model.addAttribute("users", users);
        model.addAttribute("pageTitle", "System Administration");
        model.addAttribute("activePage", "dashboard");
        return "admin/dashboard";
    }
}
