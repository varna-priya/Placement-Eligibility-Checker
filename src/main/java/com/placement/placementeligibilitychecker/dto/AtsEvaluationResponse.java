package com.placement.placementeligibilitychecker.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class AtsEvaluationResponse {

    private int score;
    private String feedback;
    private boolean eligible;
    private List<String> missingKeywords;
    private List<String> suggestions;
    private boolean submitted;

    // Getters and Setters
    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public List<String> getMissingKeywords() {
        return missingKeywords;
    }

    public void setMissingKeywords(List<String> missingKeywords) {
        this.missingKeywords = missingKeywords;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(List<String> suggestions) {
        this.suggestions = suggestions;
    }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public boolean isSubmitted() {
        return submitted;
    }

    public void setSubmitted(boolean submitted) {
        this.submitted = submitted;
    }
}
