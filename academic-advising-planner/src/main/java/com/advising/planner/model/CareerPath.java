package com.advising.planner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Represents a target career track mapped to required skills and recommended courses.
 */
@Entity
@Table(name = "career_paths")
public class CareerPath {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 180)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = true, length = 120)
    private String averageSalaryRange;

    @Column(nullable = false, length = 60)
    private String demandLevel;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "career_skills",
            joinColumns = @JoinColumn(name = "career_path_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private Set<Skill> requiredSkills = new LinkedHashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "career_courses",
            joinColumns = @JoinColumn(name = "career_path_id"),
            inverseJoinColumns = @JoinColumn(name = "course_id")
    )
    private Set<Course> recommendedCourses = new LinkedHashSet<>();

    public CareerPath() {
    }

    public CareerPath(String title, String description, String averageSalaryRange, String demandLevel) {
        this.title = title;
        this.description = description;
        this.averageSalaryRange = averageSalaryRange;
        this.demandLevel = demandLevel;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAverageSalaryRange() {
        return averageSalaryRange;
    }

    public void setAverageSalaryRange(String averageSalaryRange) {
        this.averageSalaryRange = averageSalaryRange;
    }

    public String getDemandLevel() {
        return demandLevel;
    }

    public void setDemandLevel(String demandLevel) {
        this.demandLevel = demandLevel;
    }

    public Set<Skill> getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(Set<Skill> requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public Set<Course> getRecommendedCourses() {
        return recommendedCourses;
    }

    public void setRecommendedCourses(Set<Course> recommendedCourses) {
        this.recommendedCourses = recommendedCourses;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        CareerPath that = (CareerPath) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
