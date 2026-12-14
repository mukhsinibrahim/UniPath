package com.advising.planner.repository;

import com.advising.planner.model.AdvisorSlot;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AdvisorSlotRepository extends JpaRepository<AdvisorSlot, Long> {

    List<AdvisorSlot> findByAdvisorOrderByStartTimeUtcAsc(User advisor);

    List<AdvisorSlot> findByAdvisorAndBookedFalseAndStartTimeUtcAfterOrderByStartTimeUtcAsc(User advisor, ZonedDateTime now);

    long countByAdvisor(User advisor);

    Optional<AdvisorSlot> findByIdAndAdvisor(Long id, User advisor);
}
