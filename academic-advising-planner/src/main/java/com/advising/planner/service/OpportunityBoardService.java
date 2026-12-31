package com.advising.planner.service;

import com.advising.planner.dto.OpportunityCardDTO;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.Opportunity;
import com.advising.planner.model.OpportunityType;
import com.advising.planner.model.PlanCourseStatus;
import com.advising.planner.model.Skill;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Student-only service powering the dynamic Opportunity Board with JPA Specification filtering
 * and per-opportunity skill match percentage calculation.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional(readOnly = true)
public class OpportunityBoardService {

    private final OpportunityRepository opportunityRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final DegreeAuditService degreeAuditService;

    public OpportunityBoardService(
            OpportunityRepository opportunityRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            DegreeAuditService degreeAuditService) {
        this.opportunityRepository = opportunityRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.degreeAuditService = degreeAuditService;
    }

    public List<OpportunityCardDTO> searchOpportunities(
            String keyword,
            OpportunityType type,
            String location,
            boolean matchedSkillsOnly) {

        User student = degreeAuditService.resolveCurrentStudent();
        Set<Long> studentSkillIds = getStudentAcquiredAndInProgressSkillIds(student);
        AcademicProgram program = student.getAcademicProgram();
        Set<Long> programOpportunityIds = (program != null && program.getOpportunities() != null)
                ? program.getOpportunities().stream()
                        .map(Opportunity::getId)
                        .filter(java.util.Objects::nonNull)
                        .collect(Collectors.toSet())
                : Set.of();

        List<Opportunity> opportunities = opportunityRepository.findAll(
                OpportunitySpecification.withFilters(keyword, type, location, matchedSkillsOnly, studentSkillIds),
                Sort.by(Sort.Direction.ASC, "deadline", "title")
        );

        return opportunities.stream()
                .map(opp -> toCardDto(opp, studentSkillIds, programOpportunityIds))
                .sorted(Comparator.comparing(OpportunityCardDTO::isProgramRecommended).reversed()
                        .thenComparingInt(OpportunityCardDTO::getSkillMatchPercent).reversed()
                        .thenComparing(OpportunityCardDTO::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(OpportunityCardDTO::getTitle))
                .toList();
    }

    private Set<Long> getStudentAcquiredAndInProgressSkillIds(User student) {
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAsc(student);
        return plans.stream()
                .filter(p -> p.getCourse() != null)
                .filter(p -> p.getStatus() == PlanCourseStatus.IN_PROGRESS
                        || (p.getStatus() == PlanCourseStatus.COMPLETED && !"F".equalsIgnoreCase(p.getGrade())))
                .flatMap(p -> p.getCourse().getSkills().stream())
                .map(Skill::getId)
                .collect(Collectors.toSet());
    }

    private OpportunityCardDTO toCardDto(
            Opportunity opp,
            Set<Long> studentSkillIds,
            Set<Long> programOpportunityIds) {
        List<Skill> required = opp.getRequiredSkills().stream()
                .sorted(Comparator.comparing(Skill::getName))
                .toList();

        List<String> requiredNames = required.stream().map(Skill::getName).toList();
        List<String> matchedNames = required.stream()
                .filter(s -> studentSkillIds.contains(s.getId()))
                .map(Skill::getName)
                .toList();
        List<String> missingNames = required.stream()
                .filter(s -> !studentSkillIds.contains(s.getId()))
                .map(Skill::getName)
                .toList();

        int matchPercent = required.isEmpty()
                ? 100
                : (int) Math.round((matchedNames.size() * 100.0) / required.size());

        OpportunityCardDTO dto = new OpportunityCardDTO();
        dto.setId(opp.getId());
        dto.setTitle(opp.getTitle());
        dto.setOrganization(opp.getOrganization());
        dto.setType(opp.getType());
        dto.setTypeLabel(formatOpportunityType(opp.getType()));
        dto.setLocation(opp.getLocation());
        dto.setDeadline(opp.getDeadline());
        dto.setDescription(opp.getDescription());
        dto.setApplicationUrl(opp.getApplicationUrl());
        dto.setRequiredSkills(requiredNames);
        dto.setMatchedSkills(matchedNames);
        dto.setMissingSkills(missingNames);
        dto.setSkillMatchPercent(matchPercent);
        dto.setProgramRecommended(opp.getId() != null && programOpportunityIds.contains(opp.getId()));
        return dto;
    }

    private String formatOpportunityType(OpportunityType type) {
        if (type == null) {
            return "Opportunity";
        }
        return switch (type) {
            case INTERNSHIP -> "Internship";
            case PROJECT -> "Project";
            case RESEARCH -> "Research";
        };
    }
}
