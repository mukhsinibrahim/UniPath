package com.advising.planner.dto;

/**
 * Request payload for the Hybrid AI Academic & Career Co-Pilot endpoint.
 */
public class AiAdviceRequestDTO {

    private String question;
    private Long careerPathId;

    public AiAdviceRequestDTO() {
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public Long getCareerPathId() {
        return careerPathId;
    }

    public void setCareerPathId(Long careerPathId) {
        this.careerPathId = careerPathId;
    }
}
