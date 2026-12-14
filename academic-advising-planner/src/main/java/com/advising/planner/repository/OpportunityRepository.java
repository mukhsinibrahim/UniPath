package com.advising.planner.repository;

import com.advising.planner.model.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OpportunityRepository extends JpaRepository<Opportunity, Long>, JpaSpecificationExecutor<Opportunity> {

    List<Opportunity> findAllByOrderByDeadlineAscTitleAsc();

    List<Opportunity> findByTitleContainingIgnoreCaseOrOrganizationContainingIgnoreCaseOrderByDeadlineAsc(String title, String organization);

    long countByRequiredSkills_Id(Long skillId);
}
