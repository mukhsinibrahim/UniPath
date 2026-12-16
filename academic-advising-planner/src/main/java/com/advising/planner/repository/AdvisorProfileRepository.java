package com.advising.planner.repository;

import com.advising.planner.model.AdvisorProfile;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdvisorProfileRepository extends JpaRepository<AdvisorProfile, Long> {

    Optional<AdvisorProfile> findByUser(User user);

    Optional<AdvisorProfile> findByUser_Id(Long userId);

    List<AdvisorProfile> findByApprovalStatusOrderByIdDesc(String approvalStatus);

    long countByApprovalStatus(String approvalStatus);
}
