package com.bpmn.model;

public class StartProcessRequestDTO {

    private String businessKey;
    private String description;
    private Object additionalData; // Acepta String o JSON Object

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

    public Object getAdditionalData() {
        return additionalData;
    }

    public void setAdditionalData(Object additionalData) {
        this.additionalData = additionalData;
    }

    /**
     * Retorna additionalData como String.
     * Si es un objeto, lo serializa a JSON string.
     */
    public String getAdditionalDataAsString() {
        if (additionalData == null) {
            return null;
        }
        if (additionalData instanceof String) {
            return (String) additionalData;
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(additionalData);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            return additionalData.toString();
        }
    }
}
