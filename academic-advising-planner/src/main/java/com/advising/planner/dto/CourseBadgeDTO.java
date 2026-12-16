package com.advising.planner.dto;

/**
 * Compact course badge DTO carrying code, full title, and plan-membership state for tooltips and checklists.
 */
public class CourseBadgeDTO {

    private Long id;
    private String code;
    private String title;
    private Integer credits;
    private String category;
    private boolean inStudentPlan;

    public CourseBadgeDTO() {
    }

    public CourseBadgeDTO(Long id, String code, String title, Integer credits, String category, boolean inStudentPlan) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.credits = credits;
        this.category = category;
        this.inStudentPlan = inStudentPlan;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getCredits() {
        return credits;
    }

    public void setCredits(Integer credits) {
        this.credits = credits;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isInStudentPlan() {
        return inStudentPlan;
    }

    public void setInStudentPlan(boolean inStudentPlan) {
        this.inStudentPlan = inStudentPlan;
    }
}
