package com.advising.planner.controller;

import com.advising.planner.dto.AdvisorRegistrationDto;
import com.advising.planner.dto.StudentRegistrationDto;
import com.advising.planner.model.AcademicLevel;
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

        if (registrationDto.getAcademicProgramId() == null
                && (registrationDto.getProgram() == null || registrationDto.getProgram().isBlank())) {
            bindingResult.rejectValue("academicProgramId", "program.required", "Academic program is required.");
        }

        if (registrationDto.getAcademicProgramId() != null && registrationDto.getAcademicLevel() == null) {
            bindingResult.rejectValue("academicLevel", "level.required", "Academic level is required.");
        }

        if (registrationDto.getPassword() != null
                && registrationDto.getConfirmPassword() != null
                && !registrationDto.getPassword().equals(registrationDto.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match.");
        }

        if (bindingResult.hasErrors()) {
            populateStudentRegisterOptions(model);
            return "register";
        }

        try {
            userService.registerStudent(registrationDto);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("registrationError", ex.getMessage());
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
        model.addAttribute("academicLevels", AcademicLevel.values());
        model.addAttribute("academicPrograms", academicProgramRepository.findAllByOrderByNameAsc());
    }

    private void populateAdvisorRegisterOptions(Model model) {
        model.addAttribute("academicRanks", ACADEMIC_RANKS);
    }
}
