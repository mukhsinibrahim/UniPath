package com.advising.planner.repository;

import com.advising.planner.model.PlanReviewHistory;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlanReviewHistoryRepository extends JpaRepository<PlanReviewHistory, Long> {

    List<PlanReviewHistory> findByStudentOrderByCreatedAtDesc(User student);
}
