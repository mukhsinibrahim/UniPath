package com.advising.planner.controller;

import com.advising.planner.dto.AdvisorRegistrationDto;
import com.advising.planner.dto.StudentRegistrationDto;
import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Handles root routing, login page rendering, student registration, and advisor self-registration.
 */
@Controller
public class AuthController {

    private static final List<String> ACADEMIC_RANKS = List.of(
            "Tutorial Assistant",
            "Assistant Lecturer",
            "Lecturer",
            "Senior Lecturer",
            "Associate Professor",
            "Professor",
            "Industry Mentor"
    );

    private final UserService userService;
    private final AcademicProgramRepository academicProgramRepository;

    public AuthController(UserService userService, AcademicProgramRepository academicProgramRepository) {
        this.userService = userService;
        this.academicProgramRepository = academicProgramRepository;
    }

    @GetMapping("/")
    public String home(Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            for (GrantedAuthority authority : authentication.getAuthorities()) {
                String role = authority.getAuthority();
                if ("ROLE_ADMIN".equals(role)) {
                    return "redirect:/admin/dashboard";
                }
                if ("ROLE_ADVISOR".equals(role)) {
                    return "redirect:/advisor/dashboard";
                }
                if ("ROLE_STUDENT".equals(role)) {
                    return "redirect:/student/dashboard";
                }
            }
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String showLoginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        if (!model.containsAttribute("registrationDto")) {
            model.addAttribute("registrationDto", new StudentRegistrationDto());
        }
        populateStudentRegisterOptions(model);
        return "register";
    }

    @PostMapping("/register")
    public String registerStudent(
            @Valid @ModelAttribute("registrationDto") StudentRegistrationDto registrationDto,
            BindingResult bindingResult,
            Model model) {

        if (registrationDto.getEmail() != null
                && !registrationDto.getEmail().isBlank()
                && userService.existsByEmail(registrationDto.getEmail())) {
            bindingResult.rejectValue("email", "email.duplicate", "An account with this email already exists.");
        }

        Long selectedProgramId = registrationDto.resolveSelectedProgramId();
        String requestedName = registrationDto.getRequestedProgramName() != null
                ? registrationDto.getRequestedProgramName().trim()
                : "";
        boolean hasRequestedName = !requestedName.isEmpty();
        boolean hasLegacyProgram = registrationDto.getProgram() != null && !registrationDto.getProgram().isBlank();

        if (selectedProgramId == null && !hasRequestedName && !hasLegacyProgram) {
            bindingResult.rejectValue("programId", "program.required",
                    "Please select an academic program or submit a request to add yours.");
        }

        if (selectedProgramId == null && hasRequestedName) {
            if (requestedName.length() < 3 || requestedName.length() > 120) {
                bindingResult.rejectValue("requestedProgramName", "program.request.length",
                        "Requested program name must be between 3 and 120 characters.");
            }
            if (registrationDto.getRequestedQualificationLevel() == null
                    || registrationDto.getRequestedQualificationLevel().isBlank()) {
                bindingResult.rejectValue("requestedQualificationLevel", "program.request.level",
                        "Please select the qualification level for your requested program.");
            }
        }

        if (registrationDto.getPassword() != null
                && registrationDto.getConfirmPassword() != null
                && !registrationDto.getPassword().equals(registrationDto.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match.");
        }

        if (bindingResult.hasErrors()) {
            boolean fallbackOpen = selectedProgramId == null && (hasRequestedName
                    || bindingResult.hasFieldErrors("requestedProgramName")
                    || bindingResult.hasFieldErrors("requestedQualificationLevel"));
            model.addAttribute("requestFallbackOpen", fallbackOpen);
            if (selectedProgramId != null) {
                academicProgramRepository.findById(selectedProgramId).ifPresent(prog ->
                        model.addAttribute("selectedProgramDisplay", prog.getCode() + " — " + prog.getName()));
            }
            populateStudentRegisterOptions(model);
            return "register";
        }

        try {
            userService.registerStudent(registrationDto);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("registrationError", ex.getMessage());
            model.addAttribute("requestFallbackOpen", selectedProgramId == null && hasRequestedName);
            populateStudentRegisterOptions(model);
            return "register";
        }

        return "redirect:/login?registered";
    }

    @GetMapping("/register/advisor")
    public String showAdvisorRegisterPage(Model model) {
        if (!model.containsAttribute("advisorRegistrationDto")) {
            model.addAttribute("advisorRegistrationDto", new AdvisorRegistrationDto());
        }
        populateAdvisorRegisterOptions(model);
        return "register-advisor";
    }

    @PostMapping("/register/advisor")
    public String registerAdvisor(
            @Valid @ModelAttribute("advisorRegistrationDto") AdvisorRegistrationDto advisorRegistrationDto,
            BindingResult bindingResult,
            @RequestParam(value = "cvFile", required = false) MultipartFile cvFile,
            Model model) {

        if (advisorRegistrationDto.getEmail() != null
                && !advisorRegistrationDto.getEmail().isBlank()
                && userService.existsByEmail(advisorRegistrationDto.getEmail())) {
            bindingResult.rejectValue("email", "email.duplicate", "An account with this email already exists.");
        }

        if (advisorRegistrationDto.getPassword() != null
                && advisorRegistrationDto.getConfirmPassword() != null
                && !advisorRegistrationDto.getPassword().equals(advisorRegistrationDto.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match.");
        }

        if (cvFile == null || cvFile.isEmpty()) {
            model.addAttribute("cvError", "Please upload your academic CV as a PDF file (max 5 MB).");
        }

        if (bindingResult.hasErrors() || cvFile == null || cvFile.isEmpty()) {
            populateAdvisorRegisterOptions(model);
            return "register-advisor";
        }

        try {
            userService.registerAdvisor(advisorRegistrationDto, cvFile);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("registrationError", ex.getMessage());
            populateAdvisorRegisterOptions(model);
            return "register-advisor";
        }

        return "redirect:/login?advisorPending";
    }

    private void populateStudentRegisterOptions(Model model) {
        List<AcademicProgram> activePrograms = academicProgramRepository.findByActiveTrueOrderByNameAsc();
        model.addAttribute("academicLevels", AcademicLevel.values());
        model.addAttribute("activePrograms", activePrograms);
        model.addAttribute("academicPrograms", activePrograms);
        if (!model.containsAttribute("requestFallbackOpen")) {
            model.addAttribute("requestFallbackOpen", false);
        }
    }

    private void populateAdvisorRegisterOptions(Model model) {
        model.addAttribute("academicRanks", ACADEMIC_RANKS);
    }
}
