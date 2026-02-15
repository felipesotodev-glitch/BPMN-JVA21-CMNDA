package com.bpmn.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ProcessStateDTO {

    private String processInstanceId;
    private String processDefinitionKey;
    private String businessKey;
    private String additionalData;
    private ProcessStatus status;
    private int currentStage;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime endTime;

    private List<StageInfoDTO> stages;
    private ProcessMetricsDTO metrics;

    public ProcessStateDTO() {
        this.stages = new ArrayList<>();
        this.metrics = new ProcessMetricsDTO();
    }

    // Getters and Setters

    public String getProcessInstanceId() {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId) {
        this.processInstanceId = processInstanceId;
    }

    public String getProcessDefinitionKey() {
        return processDefinitionKey;
    }

    public void setProcessDefinitionKey(String processDefinitionKey) {
        this.processDefinitionKey = processDefinitionKey;
    }

    public String getBusinessKey() {
        return businessKey;
    }

    public void setBusinessKey(String businessKey) {
        this.businessKey = businessKey;
    }

    public String getAdditionalData() {
        return additionalData;
    }

    public void setAdditionalData(String additionalData) {
        this.additionalData = additionalData;
    }

    public ProcessStatus getStatus() {
        return status;
    }

    public void setStatus(ProcessStatus status) {
        this.status = status;
    }

    public int getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(int currentStage) {
        this.currentStage = currentStage;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public List<StageInfoDTO> getStages() {
        return stages;
    }

    public void setStages(List<StageInfoDTO> stages) {
        this.stages = stages;
    }

    public ProcessMetricsDTO getMetrics() {
        return metrics;
    }

    public void setMetrics(ProcessMetricsDTO metrics) {
        this.metrics = metrics;
    }
}
