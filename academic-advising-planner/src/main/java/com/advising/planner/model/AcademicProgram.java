package com.advising.planner.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Represents a Tanzanian university academic program (e.g., BCS, BIT, ODCS)
 * linked to an AcademicLevel (UQF/NTA) and scoped to relevant courses and career paths.
 */
@Entity
@Table(name = "academic_programs")
public class AcademicProgram {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, unique = true, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AcademicLevel level;

    @Column(nullable = true, length = 150)
    private String department;

    @Column(name = "required_credits", nullable = false)
    private Integer requiredCredits;

    @Column(name = "duration_semesters", nullable = false, columnDefinition = "INT DEFAULT 6")
    private Integer durationSemesters = 6;

    @Column(columnDefinition = "TEXT", nullable = true)
    private String description;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private Boolean active = Boolean.TRUE;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "program_courses",
            joinColumns = @JoinColumn(name = "program_id"),
            inverseJoinColumns = @JoinColumn(name = "course_id")
    )
    private Set<Course> courses = new LinkedHashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "program_careers",
            joinColumns = @JoinColumn(name = "program_id"),
            inverseJoinColumns = @JoinColumn(name = "career_path_id")
    )
    private Set<CareerPath> careerPaths = new LinkedHashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "program_opportunities",
            joinColumns = @JoinColumn(name = "program_id"),
            inverseJoinColumns = @JoinColumn(name = "opportunity_id")
    )
    private Set<Opportunity> opportunities = new LinkedHashSet<>();

    public AcademicProgram() {
    }

    public AcademicProgram(String code, String name, AcademicLevel level, String department, Integer requiredCredits) {
        this.code = code;
        this.name = name;
        this.level = level;
        this.department = department;
        this.requiredCredits = requiredCredits;
        this.durationSemesters = defaultDurationForLevel(level);
        this.active = Boolean.TRUE;
    }

    public static int defaultDurationForLevel(AcademicLevel level) {
        if (level == null) {
            return 6;
        }
        return switch (level) {
            case CERTIFICATE, ORDINARY_DIPLOMA, MASTERS_DEGREE -> 4;
            case POSTGRADUATE_DIPLOMA -> 2;
            case HIGHER_DIPLOMA, BACHELOR_DEGREE, DOCTORATE -> 6;
        };
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AcademicLevel getLevel() {
        return level;
    }

    public void setLevel(AcademicLevel level) {
        this.level = level;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Integer getRequiredCredits() {
        return requiredCredits;
    }

    public void setRequiredCredits(Integer requiredCredits) {
        this.requiredCredits = requiredCredits;
    }

    public Integer getDurationSemesters() {
        return durationSemesters != null ? durationSemesters : 6;
    }

    public void setDurationSemesters(Integer durationSemesters) {
        this.durationSemesters = durationSemesters;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return !Boolean.FALSE.equals(active);
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Set<Course> getCourses() {
        return courses;
    }

    public void setCourses(Set<Course> courses) {
        this.courses = courses;
    }

    public Set<CareerPath> getCareerPaths() {
        return careerPaths;
    }

    public void setCareerPaths(Set<CareerPath> careerPaths) {
        this.careerPaths = careerPaths;
    }

    public Set<Opportunity> getOpportunities() {
        return opportunities;
    }

    public void setOpportunities(Set<Opportunity> opportunities) {
        this.opportunities = opportunities;
    }

    public String getQualificationLevel() {
        return level != null ? level.getDisplayLabel() : null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        AcademicProgram that = (AcademicProgram) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
