package com.advising.planner.service;

import com.advising.planner.dto.CourseDTO;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.Skill;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.SkillRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Admin-only service for full Course CRUD, prerequisite validation, and skill tagging.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final SkillRepository skillRepository;
    private final CareerPathRepository careerPathRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final AcademicProgramRepository academicProgramRepository;

    public CourseService(
            CourseRepository courseRepository,
            SkillRepository skillRepository,
            CareerPathRepository careerPathRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            AcademicProgramRepository academicProgramRepository) {
        this.courseRepository = courseRepository;
        this.skillRepository = skillRepository;
        this.careerPathRepository = careerPathRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.academicProgramRepository = academicProgramRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseDTO> getAllCourses(String searchQuery) {
        List<Course> courses;
        if (searchQuery != null && !searchQuery.isBlank()) {
            String trimmed = searchQuery.trim();
            courses = courseRepository.findByCodeContainingIgnoreCaseOrTitleContainingIgnoreCaseOrderByCodeAsc(
                    trimmed, trimmed);
        } else {
            courses = courseRepository.findAllByOrderByCodeAsc();
        }
        return courses.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CourseDTO getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + id));
        return toDto(course);
    }

    public CourseDTO createCourse(CourseDTO dto) {
        String normalizedCode = normalizeCode(dto.getCode());
        if (courseRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new IllegalArgumentException("Course code '" + normalizedCode + "' already exists.");
        }

        Course course = new Course();
        applyFields(course, dto, normalizedCode);
        course.setPrerequisites(resolvePrerequisites(null, dto.getPrerequisiteIds()));
        course.setSkills(resolveSkills(dto.getSkillIds()));

        Course saved = courseRepository.save(course);
        return toDto(saved);
    }

    public CourseDTO updateCourse(Long id, CourseDTO dto) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + id));

        String normalizedCode = normalizeCode(dto.getCode());
        if (courseRepository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new IllegalArgumentException("Another course with code '" + normalizedCode + "' already exists.");
        }

        if (dto.getPrerequisiteIds() != null && dto.getPrerequisiteIds().contains(id)) {
            throw new IllegalArgumentException("A course cannot be set as its own prerequisite.");
        }

        Set<Course> resolvedPrerequisites = resolvePrerequisites(id, dto.getPrerequisiteIds());

        applyFields(course, dto, normalizedCode);
        course.setPrerequisites(resolvedPrerequisites);
        course.setSkills(resolveSkills(dto.getSkillIds()));

        Course saved = courseRepository.save(course);
        return toDto(saved);
    }

    public void deleteCourse(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + id));

        if (studentCoursePlanRepository.existsByCourse_Id(id)) {
            throw new IllegalStateException(
                    "Cannot delete course " + course.getCode()
                            + " because it is currently in one or more student degree plans.");
        }

        List<Course> dependentCourses = courseRepository.findByPrerequisites_Id(id);
        if (!dependentCourses.isEmpty()) {
            String codes = dependentCourses.stream()
                    .map(Course::getCode)
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new IllegalStateException(
                    "Cannot delete course " + course.getCode()
                            + " because it is a prerequisite for: " + codes + ".");
        }

        List<CareerPath> linkedCareers = careerPathRepository.findByRecommendedCourses_Id(id);
        for (CareerPath careerPath : linkedCareers) {
            careerPath.getRecommendedCourses().remove(course);
            careerPathRepository.save(careerPath);
        }

        List<AcademicProgram> linkedPrograms = academicProgramRepository.findByCourses_Id(id);
        for (AcademicProgram program : linkedPrograms) {
            program.getCourses().remove(course);
            academicProgramRepository.save(program);
        }

        course.getPrerequisites().clear();
        course.getSkills().clear();
        courseRepository.delete(course);
    }

    private void applyFields(Course course, CourseDTO dto, String normalizedCode) {
        course.setCode(normalizedCode);
        course.setTitle(dto.getTitle().trim());
        course.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        course.setCredits(dto.getCredits());
        course.setSemesterOffered(dto.getSemesterOffered().trim());
        course.setCategory(dto.getCategory().trim());
    }

    private Set<Course> resolvePrerequisites(Long selfId, List<Long> prerequisiteIds) {
        Set<Course> prerequisites = new LinkedHashSet<>();
        if (prerequisiteIds == null || prerequisiteIds.isEmpty()) {
            return prerequisites;
        }

        for (Long prereqId : prerequisiteIds) {
            if (prereqId == null) {
                continue;
            }
            if (selfId != null && selfId.equals(prereqId)) {
                throw new IllegalArgumentException("A course cannot be set as its own prerequisite.");
            }
            Course prereq = courseRepository.findById(prereqId)
                    .orElseThrow(() -> new IllegalArgumentException("Prerequisite course not found with ID: " + prereqId));
            if (selfId != null && createsCycle(selfId, prereq, new HashSet<>())) {
                throw new IllegalArgumentException(
                        "Circular prerequisite dependency detected with course " + prereq.getCode() + ".");
            }
            prerequisites.add(prereq);
        }
        return prerequisites;
    }

    private boolean createsCycle(Long targetCourseId, Course candidate, Set<Long> visited) {
        if (candidate.getId() == null || !visited.add(candidate.getId())) {
            return false;
        }
        if (targetCourseId.equals(candidate.getId())) {
            return true;
        }
        for (Course upstream : candidate.getPrerequisites()) {
            if (createsCycle(targetCourseId, upstream, visited)) {
                return true;
            }
        }
        return false;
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

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private CourseDTO toDto(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setCode(course.getCode());
        dto.setTitle(course.getTitle());
        dto.setDescription(course.getDescription());
        dto.setCredits(course.getCredits());
        dto.setSemesterOffered(course.getSemesterOffered());
        dto.setCategory(course.getCategory());

        List<Course> sortedPrereqs = course.getPrerequisites().stream()
                .sorted(Comparator.comparing(Course::getCode))
                .toList();
        dto.setPrerequisiteIds(sortedPrereqs.stream().map(Course::getId).toList());
        dto.setPrerequisiteCodes(sortedPrereqs.stream().map(Course::getCode).toList());

        List<Skill> sortedSkills = course.getSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();
        dto.setSkillIds(sortedSkills.stream().map(Skill::getId).toList());
        dto.setSkillNames(sortedSkills.stream().map(Skill::getName).toList());

        return dto;
    }
}
