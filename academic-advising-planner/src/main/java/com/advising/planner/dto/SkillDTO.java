package com.advising.planner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request/response DTO for Skill management.
 */
public class SkillDTO {

    private Long id;

    @NotBlank(message = "Skill name is required")
    @Size(max = 120, message = "Skill name must not exceed 120 characters")
    private String name;

    @NotBlank(message = "Category is required")
    @Size(max = 80, message = "Category must not exceed 80 characters")
    private String category;

    private long usageCount;

    public SkillDTO() {
    }

    public SkillDTO(Long id, String name, String category, long usageCount) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.usageCount = usageCount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public long getUsageCount() {
        return usageCount;
    }

    public void setUsageCount(long usageCount) {
        this.usageCount = usageCount;
    }
}
