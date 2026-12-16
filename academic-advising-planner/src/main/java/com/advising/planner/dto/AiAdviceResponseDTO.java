package com.advising.planner.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Structured response from the Hybrid AI Academic & Career Co-Pilot (Gemini API or deterministic fallback).
 */
public class AiAdviceResponseDTO {

    private String mode;
    private String modelLabel;
    private String targetCareerTitle;
    private int weightedReadinessPercent;
    private int projectedReadinessPercent;
    private String summary;
    private List<String> actionItems = new ArrayList<>();
    private String generatedAt;

    public AiAdviceResponseDTO() {
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getModelLabel() {
        return modelLabel;
    }

    public void setModelLabel(String modelLabel) {
        this.modelLabel = modelLabel;
    }

    public String getTargetCareerTitle() {
        return targetCareerTitle;
    }

    public void setTargetCareerTitle(String targetCareerTitle) {
        this.targetCareerTitle = targetCareerTitle;
    }

    public int getWeightedReadinessPercent() {
        return weightedReadinessPercent;
    }

    public void setWeightedReadinessPercent(int weightedReadinessPercent) {
        this.weightedReadinessPercent = weightedReadinessPercent;
    }

    public int getProjectedReadinessPercent() {
        return projectedReadinessPercent;
    }

    public void setProjectedReadinessPercent(int projectedReadinessPercent) {
        this.projectedReadinessPercent = projectedReadinessPercent;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getActionItems() {
        return actionItems;
    }

    public void setActionItems(List<String> actionItems) {
        this.actionItems = actionItems != null ? actionItems : new ArrayList<>();
    }

    public String getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(String generatedAt) {
        this.generatedAt = generatedAt;
    }
}
