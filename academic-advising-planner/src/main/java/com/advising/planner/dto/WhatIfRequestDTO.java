package com.advising.planner.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Request payload for the read-only "What-If" Career & Course Scenario Simulator.
 */
public class WhatIfRequestDTO {

    private Long simulatedCareerId;
    private List<Long> extraCourseIds = new ArrayList<>();

    public WhatIfRequestDTO() {
    }

    public Long getSimulatedCareerId() {
        return simulatedCareerId;
    }

    public void setSimulatedCareerId(Long simulatedCareerId) {
        this.simulatedCareerId = simulatedCareerId;
    }

    public List<Long> getExtraCourseIds() {
        return extraCourseIds;
    }

    public void setExtraCourseIds(List<Long> extraCourseIds) {
        this.extraCourseIds = extraCourseIds != null ? extraCourseIds : new ArrayList<>();
    }
}
