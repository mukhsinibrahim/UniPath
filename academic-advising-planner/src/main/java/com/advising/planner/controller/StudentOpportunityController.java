package com.advising.planner.controller;

import com.advising.planner.dto.OpportunityCardDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.model.OpportunityType;
import com.advising.planner.service.DegreeAuditService;
import com.advising.planner.service.OpportunityBoardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Controller for the Student Opportunity Board powered by Spring Data JPA Specifications.
 */
@Controller
@RequestMapping("/student/opportunities")
@PreAuthorize("hasRole('STUDENT')")
public class StudentOpportunityController {

    private final DegreeAuditService degreeAuditService;
    private final OpportunityBoardService opportunityBoardService;

    public StudentOpportunityController(
            DegreeAuditService degreeAuditService,
            OpportunityBoardService opportunityBoardService) {
        this.degreeAuditService = degreeAuditService;
        this.opportunityBoardService = opportunityBoardService;
    }

    @GetMapping
    public String opportunityBoard(
            @RequestParam(value = "q", required = false) String keyword,
            @RequestParam(value = "type", required = false) OpportunityType type,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "matchedOnly", defaultValue = "false") boolean matchedOnly,
            Model model) {

        StudentDashboardDTO dashboard = degreeAuditService.getStudentDashboard();
        List<OpportunityCardDTO> opportunities = opportunityBoardService.searchOpportunities(
                keyword, type, location, matchedOnly);

        model.addAttribute("currentUser", dashboard.getCurrentUser());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("opportunities", opportunities);
        model.addAttribute("opportunityTypes", OpportunityType.values());
        model.addAttribute("keyword", keyword != null ? keyword : "");
        model.addAttribute("selectedType", type);
        model.addAttribute("locationFilter", location != null ? location : "");
        model.addAttribute("matchedOnly", matchedOnly);
        model.addAttribute("pageTitle", "Opportunity Board");
        model.addAttribute("activePage", "opportunities");
        return "student/opportunities";
    }
}
