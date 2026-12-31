package com.advising.planner.controller;

import com.advising.planner.dto.AcademicProgramDTO;
import com.advising.planner.dto.ProgramRequestDTO;
import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.service.AcademicProgramService;
import com.advising.planner.service.AdminUserService;
import com.advising.planner.service.CareerPathService;
import com.advising.planner.service.CourseService;
import com.advising.planner.service.OpportunityService;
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
import java.util.List;

/**
 * Controller for Admin Academic Programs management, unlisted program requests, and curriculum linking.
 */
@Controller
@RequestMapping("/admin/programs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProgramController {

    private final AcademicProgramService academicProgramService;
    private final CourseService courseService;
    private final CareerPathService careerPathService;
    private final OpportunityService opportunityService;
    private final AdminUserService adminUserService;

    public AdminProgramController(
            AcademicProgramService academicProgramService,
            CourseService courseService,
            CareerPathService careerPathService,
            OpportunityService opportunityService,
            AdminUserService adminUserService) {
        this.academicProgramService = academicProgramService;
        this.courseService = courseService;
        this.careerPathService = careerPathService;
        this.opportunityService = opportunityService;
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public String listPrograms(
            @RequestParam(value = "q", required = false) String query,
            @RequestParam(value = "status", required = false, defaultValue = "all") String status,
            @RequestParam(value = "editId", required = false) Long editId,
            @RequestParam(value = "newProgram", required = false, defaultValue = "false") boolean newProgram,
            @RequestParam(value = "resolveRequestId", required = false) Long resolveRequestId,
            Principal principal,
            Model model) {

        AcademicProgramDTO programForm;
        boolean editMode = false;
        boolean showProgramModal = newProgram;

        if (editId != null) {
            programForm = academicProgramService.getProgramDetail(editId);
            editMode = true;
            showProgramModal = true;
        } else {
            programForm = new AcademicProgramDTO();
            programForm.setLevel(AcademicLevel.BACHELOR_DEGREE);
            programForm.setDurationSemesters(6);
            programForm.setRequiredCredits(360);
            if (resolveRequestId != null) {
                try {
                    ProgramRequestDTO req = academicProgramService.getPendingRequestById(resolveRequestId);
                    programForm.setResolveRequestId(req.getId());
                    programForm.setName(req.getRequestedName());
                    programForm.setDepartment(req.getRequestedDepartment());
                    AcademicLevel level = req.getSuggestedLevel() != null
                            ? req.getSuggestedLevel()
                            : AcademicLevel.BACHELOR_DEGREE;
                    programForm.setLevel(level);
                    programForm.setDurationSemesters(AcademicProgram.defaultDurationForLevel(level));
                    programForm.setRequiredCredits(level.getDefaultRequiredCredits());
                    showProgramModal = true;
                } catch (IllegalArgumentException ex) {
                    model.addAttribute("errorMessage", ex.getMessage());
                }
            }
        }

        populateListModel(principal, model, query, status, programForm, editMode, showProgramModal);
        return "admin/programs";
    }

    @PostMapping
    public String createProgram(
            @Valid @ModelAttribute("programForm") AcademicProgramDTO programForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateListModel(principal, model, null, "all", programForm, false, true);
            return "admin/programs";
        }

        try {
            AcademicProgramDTO created = academicProgramService.createProgram(programForm);
            String msg = "Program " + created.getCode() + " (" + created.getName() + ") created successfully.";
            if (programForm.getResolveRequestId() != null) {
                msg += " Matching pending program request(s) were resolved and students were notified.";
            }
            redirectAttributes.addFlashAttribute("successMessage", msg);
            return "redirect:/admin/programs";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateListModel(principal, model, null, "all", programForm, false, true);
            return "admin/programs";
        }
    }

    @PostMapping("/{id}")
    public String updateProgram(
            @PathVariable Long id,
            @Valid @ModelAttribute("programForm") AcademicProgramDTO programForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        programForm.setId(id);
        if (bindingResult.hasErrors()) {
            populateListModel(principal, model, null, "all", programForm, true, true);
            return "admin/programs";
        }

        try {
            AcademicProgramDTO updated = academicProgramService.updateProgram(id, programForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Program " + updated.getCode() + " updated successfully.");
            return "redirect:/admin/programs";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateListModel(principal, model, null, "all", programForm, true, true);
            return "admin/programs";
        }
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            AcademicProgramDTO updated = academicProgramService.toggleActive(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Program " + updated.getCode() + " is now " + (updated.isActive() ? "Active." : "Archived."));
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/programs";
    }

    @PostMapping("/{id}/delete")
    public String deleteProgram(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            academicProgramService.deleteProgram(id);
            redirectAttributes.addFlashAttribute("successMessage", "Academic program deleted successfully.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/programs";
    }

    @PostMapping("/requests/{requestId}/map")
    public String mapRequest(
            @PathVariable Long requestId,
            @RequestParam(value = "programId", required = false) Long programId,
            RedirectAttributes redirectAttributes) {
        try {
            ProgramRequestDTO resolved = academicProgramService.mapRequestToExistingProgram(requestId, programId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Mapped " + resolved.getStudentName() + "'s request to "
                            + resolved.getResolvedProgramCode() + " — " + resolved.getResolvedProgramName()
                            + " and notified the student.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/programs";
    }

    @PostMapping("/requests/{requestId}/dismiss")
    public String dismissRequest(
            @PathVariable Long requestId,
            @RequestParam(value = "adminNote", required = false) String adminNote,
            RedirectAttributes redirectAttributes) {
        try {
            ProgramRequestDTO dismissed = academicProgramService.dismissProgramRequest(requestId, adminNote);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Dismissed program request for '" + dismissed.getRequestedName()
                            + "' and notified " + dismissed.getStudentName() + ".");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/programs";
    }

    @GetMapping("/{id}")
    public String programDetail(
            @PathVariable Long id,
            @RequestParam(value = "tab", required = false, defaultValue = "courses") String tab,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            AcademicProgramDTO program = academicProgramService.getProgramDetail(id);
            String activeTab = ("careers".equalsIgnoreCase(tab) || "opportunities".equalsIgnoreCase(tab))
                    ? tab.toLowerCase()
                    : "courses";

            model.addAttribute("currentUser", adminUserService.getUserByEmail(principal.getName()));
            model.addAttribute("program", program);
            model.addAttribute("allCourses", courseService.getAllCourses(null));
            model.addAttribute("allCareers", careerPathService.getAllCareerPaths(null));
            model.addAttribute("allOpportunities", opportunityService.getAllOpportunities(null));
            model.addAttribute("activeTab", activeTab);
            model.addAttribute("pageTitle", program.getCode() + " — Curriculum Linking");
            model.addAttribute("activePage", "programs");
            return "admin/program-detail";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/programs";
        }
    }

    @PostMapping("/{id}/courses")
    public String updateCourses(
            @PathVariable Long id,
            @RequestParam(value = "courseIds", required = false) List<Long> courseIds,
            RedirectAttributes redirectAttributes) {
        try {
            academicProgramService.updateProgramCourses(id, courseIds);
            int count = courseIds != null ? courseIds.size() : 0;
            redirectAttributes.addFlashAttribute("successMessage",
                    "Updated linked courses (" + count + " assigned).");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/programs/" + id + "?tab=courses";
    }

    @PostMapping("/{id}/careers")
    public String updateCareers(
            @PathVariable Long id,
            @RequestParam(value = "careerIds", required = false) List<Long> careerIds,
            RedirectAttributes redirectAttributes) {
        try {
            academicProgramService.updateProgramCareers(id, careerIds);
            int count = careerIds != null ? careerIds.size() : 0;
            redirectAttributes.addFlashAttribute("successMessage",
                    "Updated linked career paths (" + count + " assigned).");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/programs/" + id + "?tab=careers";
    }

    @PostMapping("/{id}/opportunities")
    public String updateOpportunities(
            @PathVariable Long id,
            @RequestParam(value = "opportunityIds", required = false) List<Long> opportunityIds,
            RedirectAttributes redirectAttributes) {
        try {
            academicProgramService.updateProgramOpportunities(id, opportunityIds);
            int count = opportunityIds != null ? opportunityIds.size() : 0;
            redirectAttributes.addFlashAttribute("successMessage",
                    "Updated linked opportunities (" + count + " assigned).");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/programs/" + id + "?tab=opportunities";
    }

    private void populateListModel(
            Principal principal,
            Model model,
            String query,
            String status,
            AcademicProgramDTO programForm,
            boolean editMode,
            boolean showProgramModal) {

        String normalizedStatus = ("active".equalsIgnoreCase(status) || "archived".equalsIgnoreCase(status))
                ? status.toLowerCase()
                : "all";

        List<ProgramRequestDTO> pendingRequests = academicProgramService.listPendingProgramRequests();

        model.addAttribute("currentUser", adminUserService.getUserByEmail(principal.getName()));
        model.addAttribute("programs", academicProgramService.listPrograms(query, normalizedStatus));
        model.addAttribute("activePrograms", academicProgramService.listActivePrograms());
        model.addAttribute("pendingRequests", pendingRequests);
        model.addAttribute("academicLevels", AcademicLevel.values());
        model.addAttribute("searchQuery", query != null ? query : "");
        model.addAttribute("statusFilter", normalizedStatus);
        model.addAttribute("programForm", programForm);
        model.addAttribute("editMode", editMode);
        model.addAttribute("showProgramModal", showProgramModal);
        model.addAttribute("pageTitle", "Academic Programs");
        model.addAttribute("activePage", "programs");
    }
}
