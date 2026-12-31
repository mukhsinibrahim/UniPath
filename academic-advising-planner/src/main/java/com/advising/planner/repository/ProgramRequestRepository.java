package com.advising.planner.repository;

import com.advising.planner.model.ProgramRequest;
import com.advising.planner.model.ProgramRequestStatus;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProgramRequestRepository extends JpaRepository<ProgramRequest, Long> {

    List<ProgramRequest> findByStatusOrderByCreatedAtDesc(ProgramRequestStatus status);

    long countByStatus(ProgramRequestStatus status);

    Optional<ProgramRequest> findFirstByRequestedByAndStatusOrderByCreatedAtDesc(
            User requestedBy,
            ProgramRequestStatus status);

    Optional<ProgramRequest> findFirstByRequestedByOrderByCreatedAtDesc(User requestedBy);

    List<ProgramRequest> findByRequestedByAndStatus(User requestedBy, ProgramRequestStatus status);

    List<ProgramRequest> findByStatusAndRequestedNameIgnoreCase(
            ProgramRequestStatus status,
            String requestedName);

    boolean existsByResolvedProgram_Id(Long programId);
}
