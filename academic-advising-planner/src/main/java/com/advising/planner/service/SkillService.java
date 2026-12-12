package com.advising.planner.service;

import com.advising.planner.dto.SkillDTO;
import com.advising.planner.model.Skill;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.SkillRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin-only service for managing normalized academic and career skills.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class SkillService {

    private final SkillRepository skillRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final OpportunityRepository opportunityRepository;

    public SkillService(
            SkillRepository skillRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            OpportunityRepository opportunityRepository) {
        this.skillRepository = skillRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.opportunityRepository = opportunityRepository;
    }

    @Transactional(readOnly = true)
    public List<SkillDTO> getAllSkills() {
        return skillRepository.findAllByOrderByCategoryAscNameAsc().stream()
                .map(this::toDto)
                .toList();
    }

    public SkillDTO createSkill(SkillDTO dto) {
        String trimmedName = dto.getName() != null ? dto.getName().trim() : "";
        String trimmedCategory = dto.getCategory() != null ? dto.getCategory().trim() : "";

        if (trimmedName.isEmpty() || trimmedCategory.isEmpty()) {
            throw new IllegalArgumentException("Skill name and category are required.");
        }
        if (skillRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new IllegalArgumentException("Skill '" + trimmedName + "' already exists.");
        }

        Skill saved = skillRepository.save(new Skill(trimmedName, trimmedCategory));
        return toDto(saved);
    }

    public void deleteSkill(Long id) {
        Skill skill = skillRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Skill not found with ID: " + id));

        long usageCount = calculateUsageCount(id);
        if (usageCount > 0) {
            throw new IllegalStateException(
                    "Cannot delete skill '" + skill.getName()
                            + "' because it is currently in use by courses, career paths, or opportunities.");
        }

        skillRepository.delete(skill);
    }

    private long calculateUsageCount(Long skillId) {
        return courseRepository.countBySkills_Id(skillId)
                + careerPathRepository.countByRequiredSkills_Id(skillId)
                + opportunityRepository.countByRequiredSkills_Id(skillId);
    }

    private SkillDTO toDto(Skill skill) {
        return new SkillDTO(
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                calculateUsageCount(skill.getId())
        );
    }
}
