package com.advising.planner.service;

import com.advising.planner.dto.CareerPathDTO;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.Skill;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.SkillRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Admin-only service for Career Path CRUD and skill/course mappings.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class CareerPathService {

    private final CareerPathRepository careerPathRepository;
    private final SkillRepository skillRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final AcademicProgramRepository academicProgramRepository;

    public CareerPathService(
            CareerPathRepository careerPathRepository,
            SkillRepository skillRepository,
            CourseRepository courseRepository,
            UserRepository userRepository,
            AcademicProgramRepository academicProgramRepository) {
        this.careerPathRepository = careerPathRepository;
        this.skillRepository = skillRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.academicProgramRepository = academicProgramRepository;
    }

    @Transactional(readOnly = true)
    public List<CareerPathDTO> getAllCareerPaths(String searchQuery) {
        List<CareerPath> careerPaths;
        if (searchQuery != null && !searchQuery.isBlank()) {
            String trimmed = searchQuery.trim();
            careerPaths = careerPathRepository
                    .findByTitleContainingIgnoreCaseOrDemandLevelContainingIgnoreCaseOrderByTitleAsc(trimmed, trimmed);
        } else {
            careerPaths = careerPathRepository.findAllByOrderByTitleAsc();
        }
        return careerPaths.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CareerPathDTO getCareerPathById(Long id) {
        CareerPath careerPath = careerPathRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Career path not found with ID: " + id));
        return toDto(careerPath);
    }

    public CareerPathDTO createCareerPath(CareerPathDTO dto) {
        String title = dto.getTitle().trim();
        if (careerPathRepository.existsByTitleIgnoreCase(title)) {
            throw new IllegalArgumentException("Career path '" + title + "' already exists.");
        }

        CareerPath careerPath = new CareerPath();
        applyFields(careerPath, dto, title);
        careerPath.setRequiredSkills(resolveSkills(dto.getRequiredSkillIds()));
        careerPath.setRecommendedCourses(resolveCourses(dto.getRecommendedCourseIds()));

        CareerPath saved = careerPathRepository.save(careerPath);
        return toDto(saved);
    }

    public CareerPathDTO updateCareerPath(Long id, CareerPathDTO dto) {
        CareerPath careerPath = careerPathRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Career path not found with ID: " + id));

        String title = dto.getTitle().trim();
        if (careerPathRepository.existsByTitleIgnoreCaseAndIdNot(title, id)) {
            throw new IllegalArgumentException("Another career path named '" + title + "' already exists.");
        }

        applyFields(careerPath, dto, title);
        careerPath.setRequiredSkills(resolveSkills(dto.getRequiredSkillIds()));
        careerPath.setRecommendedCourses(resolveCourses(dto.getRecommendedCourseIds()));

        CareerPath saved = careerPathRepository.save(careerPath);
        return toDto(saved);
    }

    public void deleteCareerPath(Long id) {
        CareerPath careerPath = careerPathRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Career path not found with ID: " + id));

        List<User> linkedStudents = userRepository.findByTargetCareer_Id(id);
        for (User student : linkedStudents) {
            student.setTargetCareer(null);
            userRepository.save(student);
        }

        List<AcademicProgram> linkedPrograms = academicProgramRepository.findByCareerPaths_Id(id);
        for (AcademicProgram program : linkedPrograms) {
            program.getCareerPaths().remove(careerPath);
            academicProgramRepository.save(program);
        }

        careerPath.getRequiredSkills().clear();
        careerPath.getRecommendedCourses().clear();
        careerPathRepository.delete(careerPath);
    }

    private void applyFields(CareerPath careerPath, CareerPathDTO dto, String title) {
        careerPath.setTitle(title);
        careerPath.setDescription(dto.getDescription().trim());
        String salary = dto.getAverageSalaryRange();
        careerPath.setAverageSalaryRange(salary != null && !salary.isBlank() ? salary.trim() : null);
        careerPath.setDemandLevel(dto.getDemandLevel().trim());
    }

    private Set<Skill> resolveSkills(List<Long> skillIds) {
        Set<Skill> skills = new LinkedHashSet<>();
        if (skillIds == null || skillIds.isEmpty()) {
            return skills;
        }
        for (Long skillId : skillIds) {
            if (skillId == null) {
                continue;
            }
            Skill skill = skillRepository.findById(skillId)
                    .orElseThrow(() -> new IllegalArgumentException("Skill not found with ID: " + skillId));
            skills.add(skill);
        }
        return skills;
    }

    private Set<Course> resolveCourses(List<Long> courseIds) {
        Set<Course> courses = new LinkedHashSet<>();
        if (courseIds == null || courseIds.isEmpty()) {
            return courses;
        }
        for (Long courseId : courseIds) {
            if (courseId == null) {
                continue;
            }
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + courseId));
            courses.add(course);
        }
        return courses;
    }

    private CareerPathDTO toDto(CareerPath careerPath) {
        CareerPathDTO dto = new CareerPathDTO();
        dto.setId(careerPath.getId());
        dto.setTitle(careerPath.getTitle());
        dto.setDescription(careerPath.getDescription());
        dto.setAverageSalaryRange(careerPath.getAverageSalaryRange());
        dto.setDemandLevel(careerPath.getDemandLevel());

        List<Skill> sortedSkills = careerPath.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();
        dto.setRequiredSkillIds(sortedSkills.stream().map(Skill::getId).toList());
        dto.setRequiredSkillNames(sortedSkills.stream().map(Skill::getName).toList());

        List<Course> sortedCourses = careerPath.getRecommendedCourses().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .toList();
        dto.setRecommendedCourseIds(sortedCourses.stream().map(Course::getId).toList());
        dto.setRecommendedCourseCodes(sortedCourses.stream().map(Course::getCode).toList());

        return dto;
    }
}
