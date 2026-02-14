package com.bpmn.model;

public class StartProcessRequestDTO {

    private String businessKey;
    private String description;
    private String additionalData; // JSON string libre

    public StartProcessRequestDTO() {
    }

    // Getters and Setters

    public String getBusinessKey() {
        return businessKey;
    }

    public void setBusinessKey(String businessKey) {
        this.businessKey = businessKey;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAdditionalData() {
        return additionalData;
    }

    public void setAdditionalData(String additionalData) {
        this.additionalData = additionalData;
    }
}
