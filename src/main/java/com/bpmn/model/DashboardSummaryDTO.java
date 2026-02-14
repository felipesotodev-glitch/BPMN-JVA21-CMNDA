package com.bpmn.model;

import java.util.List;
import java.util.Map;

public class DashboardSummaryDTO {

    private long totalProcesses;
    private long activeCount;
    private long completedCount;
    private long rejectedCount;
    private long cancelledCount;
    private long pendingTasks;
    private List<Map<String, Object>> stageDistribution;
    private List<ProcessStateDTO> recentProcesses;

    public DashboardSummaryDTO() {
    }

    // Getters and Setters

    public long getTotalProcesses() {
        return totalProcesses;
    }

    public void setTotalProcesses(long totalProcesses) {
        this.totalProcesses = totalProcesses;
    }

    public long getActiveCount() {
        return activeCount;
    }

    public void setActiveCount(long activeCount) {
        this.activeCount = activeCount;
    }

    public long getCompletedCount() {
        return completedCount;
    }

    public void setCompletedCount(long completedCount) {
        this.completedCount = completedCount;
    }

    public long getRejectedCount() {
        return rejectedCount;
    }

    public void setRejectedCount(long rejectedCount) {
        this.rejectedCount = rejectedCount;
    }

    public long getCancelledCount() {
        return cancelledCount;
    }

    public void setCancelledCount(long cancelledCount) {
        this.cancelledCount = cancelledCount;
    }

    public long getPendingTasks() {
        return pendingTasks;
    }

    public void setPendingTasks(long pendingTasks) {
        this.pendingTasks = pendingTasks;
    }

    public List<Map<String, Object>> getStageDistribution() {
        return stageDistribution;
    }

    public void setStageDistribution(List<Map<String, Object>> stageDistribution) {
        this.stageDistribution = stageDistribution;
    }

    public List<ProcessStateDTO> getRecentProcesses() {
        return recentProcesses;
    }

    public void setRecentProcesses(List<ProcessStateDTO> recentProcesses) {
        this.recentProcesses = recentProcesses;
    }
}
