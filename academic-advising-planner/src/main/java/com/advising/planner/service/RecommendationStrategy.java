package com.advising.planner.service;

import com.advising.planner.dto.CourseRecommendationDTO;
import com.advising.planner.model.User;

import java.util.List;

/**
 * Strategy interface for computing personalized course recommendations for a student.
 */
public interface RecommendationStrategy {

    List<CourseRecommendationDTO> recommendCourses(User student);
}
