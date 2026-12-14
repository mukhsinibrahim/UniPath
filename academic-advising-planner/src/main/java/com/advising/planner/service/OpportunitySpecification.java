package com.advising.planner.service;

import com.advising.planner.model.Opportunity;
import com.advising.planner.model.OpportunityType;
import com.advising.planner.model.Skill;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Spring Data JPA Specifications for dynamic multi-criteria filtering on the Opportunity Board.
 */
public final class OpportunitySpecification {

    private OpportunitySpecification() {
    }

    public static Specification<Opportunity> withFilters(
            String keyword,
            OpportunityType type,
            String location,
            boolean matchedSkillsOnly,
            Set<Long> studentSkillIds) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("organization")), pattern)
                ));
            }

            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }

            if (location != null && !location.isBlank()) {
                String locPattern = "%" + location.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("location")), locPattern));
            }

            if (matchedSkillsOnly) {
                if (studentSkillIds == null || studentSkillIds.isEmpty()) {
                    predicates.add(cb.disjunction());
                } else {
                    if (query != null) {
                        query.distinct(true);
                    }
                    Join<Opportunity, Skill> skillJoin = root.join("requiredSkills", JoinType.INNER);
                    predicates.add(skillJoin.get("id").in(studentSkillIds));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
