package com.advising.planner.service;

import com.advising.planner.dto.CareerPathDTO;
import com.advising.planner.dto.CourseDTO;
import com.advising.planner.dto.PlanCourseDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Student-only service managing degree course planning, prerequisite enforcement,
 * target career selection, and advisor approval submission.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional
public class StudentPlannerService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final DegreeAuditService degreeAuditService;

    public StudentPlannerService(
            UserRepository userRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            DegreeAuditService degreeAuditService) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.degreeAuditService = degreeAuditService;
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getCurrentStudentDto() {
        return degreeAuditService.toUserResponseDto(degreeAuditService.resolveCurrentStudent());
    }

    @Transactional(readOnly = true)
    public List<PlanCourseDTO> getPlanCourses() {
        User student = degreeAuditService.resolveCurrentStudent();
        return studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student)
                .stream()
                .map(degreeAuditService::toPlanCourseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PlanCourseDTO> getTranscriptCourses() {
        return getPlanCourses().stream()
                .filter(c -> c.getStatus() == PlanCourseStatus.COMPLETED || c.getStatus() == PlanCourseStatus.IN_PROGRESS)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CourseDTO> getCourseCatalog(String searchQuery, String category) {
        List<Course> courses;
        if (searchQuery != null && !searchQuery.isBlank()) {
            String trimmed = searchQuery.trim();
            courses = courseRepository
                    .findByCodeContainingIgnoreCaseOrTitleContainingIgnoreCaseOrderByCodeAsc(trimmed, trimmed);
        } else {
            courses = courseRepository.findAllByOrderByCodeAsc();
        }

        return courses.stream()
                .filter(c -> category == null || category.isBlank()
                        || category.equalsIgnoreCase("ALL")
                        || c.getCategory().equalsIgnoreCase(category.trim()))
                .map(this::toCourseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CareerPathDTO> getAllCareers() {
        return careerPathRepository.findAllByOrderByTitleAsc().stream()
                .map(this::toCareerDto)
                .toList();
    }

    /**
     * Adds a course to the authenticated student's degree plan after duplicate and prerequisite checks.
     * Resets an APPROVED or PENDING_APPROVAL plan back to DRAFT upon modification.
     */
    public PlanCourseDTO addCourseToPlan(Long courseId, Integer semesterNumber, PlanCourseStatus status, String grade) {
        User student = degreeAuditService.resolveCurrentStudent();

        if (courseId == null) {
            throw new IllegalArgumentException("Please select a course to add.");
        }
        if (semesterNumber == null || semesterNumber < 1 || semesterNumber > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Course status is required.");
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + courseId));

        if (studentCoursePlanRepository.existsByStudentAndCourse(student, course)) {
            throw new IllegalArgumentException(
                    course.getCode() + " (" + course.getTitle() + ") is already in your degree plan.");
        }

        List<String> missingPrereqs = degreeAuditService.validatePrerequisites(student, course, semesterNumber);
        if (!missingPrereqs.isEmpty()) {
            throw new IllegalStateException(
                    "Prerequisite check failed for " + course.getCode() + " in Semester " + semesterNumber
                            + ". Complete or schedule in an earlier semester: "
                            + String.join(", ", missingPrereqs) + ".");
        }

        String normalizedGrade = normalizeGradeForStatus(status, grade);

        StudentCoursePlan plan = new StudentCoursePlan(student, course, semesterNumber, status, normalizedGrade);
        StudentCoursePlan saved = studentCoursePlanRepository.save(plan);

        resetPlanStatusIfEditedAfterApproval(student);
        return degreeAuditService.toPlanCourseDto(saved);
    }

    /**
     * Removes a course entry owned by the authenticated student.
     */
    public void removeCourseFromPlan(Long planId) {
        User student = degreeAuditService.resolveCurrentStudent();
        StudentCoursePlan plan = studentCoursePlanRepository.findByIdAndStudent(planId, student)
                .orElseThrow(() -> {
                    if (studentCoursePlanRepository.existsById(planId)) {
                        return new AccessDeniedException("You cannot modify another student's degree plan.");
                    }
                    return new IllegalArgumentException("Planned course entry not found.");
                });

        studentCoursePlanRepository.delete(plan);
        resetPlanStatusIfEditedAfterApproval(student);
    }

    /**
     * Updates the authenticated student's target career path.
     */
    public CareerPathDTO updateTargetCareer(Long careerPathId) {
        User student = degreeAuditService.resolveCurrentStudent();
        if (careerPathId == null) {
            throw new IllegalArgumentException("Please select a target career path.");
        }

        CareerPath careerPath = careerPathRepository.findById(careerPathId)
                .orElseThrow(() -> new IllegalArgumentException("Career path not found with ID: " + careerPathId));

        student.setTargetCareer(careerPath);
        userRepository.save(student);
        return toCareerDto(careerPath);
    }

    /**
     * Submits the authenticated student's plan for advisor review.
     */
    public void submitPlanForApproval() {
        User student = degreeAuditService.resolveCurrentStudent();
        if (studentCoursePlanRepository.countByStudent(student) == 0) {
            throw new IllegalStateException("Add at least one course to your degree plan before submitting for approval.");
        }
        student.setPlanStatus(AcademicPlanStatus.PENDING_APPROVAL);
        userRepository.save(student);
    }

    private void resetPlanStatusIfEditedAfterApproval(User student) {
        AcademicPlanStatus currentStatus = student.getPlanStatus();
        if (currentStatus == AcademicPlanStatus.APPROVED || currentStatus == AcademicPlanStatus.PENDING_APPROVAL) {
            student.setPlanStatus(AcademicPlanStatus.DRAFT);
            userRepository.save(student);
        }
    }

    private String normalizeGradeForStatus(PlanCourseStatus status, String grade) {
        if (status != PlanCourseStatus.COMPLETED) {
            return null;
        }
        if (grade == null || grade.isBlank()) {
            return "B";
        }
        String normalized = grade.trim().toUpperCase(Locale.ROOT);
        if (!degreeAuditService.isValidGrade(normalized)) {
            throw new IllegalArgumentException(
                    "Invalid grade '" + grade + "'. Allowed grades: A, B+, B, C+, C, D, F.");
        }
        return normalized;
    }

    private CourseDTO toCourseDto(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setCode(course.getCode());
        dto.setTitle(course.getTitle());
        dto.setDescription(course.getDescription());
        dto.setCredits(course.getCredits());
        dto.setSemesterOffered(course.getSemesterOffered());
        dto.setCategory(course.getCategory());
        dto.setPrerequisiteCodes(course.getPrerequisites().stream()
                .map(Course::getCode)
                .sorted()
                .toList());
        dto.setSkillNames(course.getSkills().stream()
                .map(Skill::getName)
                .sorted()
                .toList());
        return dto;
    }

    private CareerPathDTO toCareerDto(CareerPath careerPath) {
        CareerPathDTO dto = new CareerPathDTO();
        dto.setId(careerPath.getId());
        dto.setTitle(careerPath.getTitle());
        dto.setDescription(careerPath.getDescription());
        dto.setAverageSalaryRange(careerPath.getAverageSalaryRange());
        dto.setDemandLevel(careerPath.getDemandLevel());
        dto.setRequiredSkillNames(careerPath.getRequiredSkills().stream()
                .map(Skill::getName)
                .sorted()
                .toList());
        dto.setRecommendedCourseCodes(careerPath.getRecommendedCourses().stream()
                .map(Course::getCode)
                .sorted()
                .toList());
        dto.setRecommendedCourseIds(careerPath.getRecommendedCourses().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .map(Course::getId)
                .toList());
        return dto;
    }
}
