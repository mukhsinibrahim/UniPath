package com.advising.planner.service;

import com.advising.planner.dto.OpportunityDTO;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.Opportunity;
import com.advising.planner.model.Skill;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.SkillRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Admin-only service for managing internships, projects, and research opportunities.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class OpportunityService {

    private final OpportunityRepository opportunityRepository;
    private final SkillRepository skillRepository;
    private final AcademicProgramRepository academicProgramRepository;

    public OpportunityService(
            OpportunityRepository opportunityRepository,
            SkillRepository skillRepository,
            AcademicProgramRepository academicProgramRepository) {
        this.opportunityRepository = opportunityRepository;
        this.skillRepository = skillRepository;
        this.academicProgramRepository = academicProgramRepository;
    }

    @Transactional(readOnly = true)
    public List<OpportunityDTO> getAllOpportunities(String searchQuery) {
        List<Opportunity> opportunities;
        if (searchQuery != null && !searchQuery.isBlank()) {
            String trimmed = searchQuery.trim();
            opportunities = opportunityRepository
                    .findByTitleContainingIgnoreCaseOrOrganizationContainingIgnoreCaseOrderByDeadlineAsc(
                            trimmed, trimmed);
        } else {
            opportunities = opportunityRepository.findAllByOrderByDeadlineAscTitleAsc();
        }
        return opportunities.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public OpportunityDTO getOpportunityById(Long id) {
        Opportunity opportunity = opportunityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found with ID: " + id));
        return toDto(opportunity);
    }

    public OpportunityDTO createOpportunity(OpportunityDTO dto) {
        Opportunity opportunity = new Opportunity();
        applyFields(opportunity, dto);
        opportunity.setRequiredSkills(resolveSkills(dto.getRequiredSkillIds()));

        Opportunity saved = opportunityRepository.save(opportunity);
        return toDto(saved);
    }

    public OpportunityDTO updateOpportunity(Long id, OpportunityDTO dto) {
        Opportunity opportunity = opportunityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found with ID: " + id));

        applyFields(opportunity, dto);
        opportunity.setRequiredSkills(resolveSkills(dto.getRequiredSkillIds()));

        Opportunity saved = opportunityRepository.save(opportunity);
        return toDto(saved);
    }

    public void deleteOpportunity(Long id) {
        Opportunity opportunity = opportunityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Opportunity not found with ID: " + id));
        List<AcademicProgram> linkedPrograms = academicProgramRepository.findByOpportunities_Id(id);
        for (AcademicProgram program : linkedPrograms) {
            program.getOpportunities().remove(opportunity);
            academicProgramRepository.save(program);
        }
        opportunity.getRequiredSkills().clear();
        opportunityRepository.delete(opportunity);
    }

    private void applyFields(Opportunity opportunity, OpportunityDTO dto) {
        opportunity.setTitle(dto.getTitle().trim());
        opportunity.setOrganization(dto.getOrganization().trim());
        opportunity.setType(dto.getType());
        opportunity.setLocation(dto.getLocation().trim());
        opportunity.setDeadline(dto.getDeadline());
        opportunity.setDescription(dto.getDescription().trim());
        String appUrl = dto.getApplicationUrl();
        opportunity.setApplicationUrl(appUrl != null && !appUrl.isBlank() ? appUrl.trim() : null);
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

    private OpportunityDTO toDto(Opportunity opportunity) {
        OpportunityDTO dto = new OpportunityDTO();
        dto.setId(opportunity.getId());
        dto.setTitle(opportunity.getTitle());
        dto.setOrganization(opportunity.getOrganization());
        dto.setType(opportunity.getType());
        dto.setLocation(opportunity.getLocation());
        dto.setDeadline(opportunity.getDeadline());
        dto.setDescription(opportunity.getDescription());
        dto.setApplicationUrl(opportunity.getApplicationUrl());

        List<Skill> sortedSkills = opportunity.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();
        dto.setRequiredSkillIds(sortedSkills.stream().map(Skill::getId).toList());
        dto.setRequiredSkillNames(sortedSkills.stream().map(Skill::getName).toList());

        return dto;
    }
}
