package com.bpmn.model;

public class TaskCompleteRequestDTO {

    private String decision; // "APPROVED" or "REJECTED"
    private String comments;

    public TaskCompleteRequestDTO() {
    }

    // Getters and Setters

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }
}
