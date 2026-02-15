package com.bpmn.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class StartProcessRequestDTO {

    private static final ObjectMapper objectMapper = new ObjectMapper();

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
     * Retorna additionalData como String JSON.
     * Si ya es String, lo retorna tal cual.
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
            return objectMapper.writeValueAsString(additionalData);
        } catch (JsonProcessingException e) {
            return additionalData.toString();
        }
    }
}
