package com.bpmn.model;

public class ProcessMetricsDTO {

    private long totalDurationInMillis;
    private int completedStages;
    private int pendingStages;
    private double completionPercentage;
    private String bottleneckStage;

    public ProcessMetricsDTO() {
        this.pendingStages = 6;
        this.completionPercentage = 0.0;
        this.bottleneckStage = "N/A";
    }

    // Getters and Setters

    public long getTotalDurationInMillis() {
        return totalDurationInMillis;
    }

    public void setTotalDurationInMillis(long totalDurationInMillis) {
        this.totalDurationInMillis = totalDurationInMillis;
    }

    public int getCompletedStages() {
        return completedStages;
    }

    public void setCompletedStages(int completedStages) {
        this.completedStages = completedStages;
    }

    public int getPendingStages() {
        return pendingStages;
    }

    public void setPendingStages(int pendingStages) {
        this.pendingStages = pendingStages;
    }

    public double getCompletionPercentage() {
        return completionPercentage;
    }

    public void setCompletionPercentage(double completionPercentage) {
        this.completionPercentage = completionPercentage;
    }

    public String getBottleneckStage() {
        return bottleneckStage;
    }

    public void setBottleneckStage(String bottleneckStage) {
        this.bottleneckStage = bottleneckStage;
    }
}
