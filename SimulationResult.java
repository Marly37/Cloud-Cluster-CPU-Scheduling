package model;

import java.util.List;

public class SimulationResult {

    private String algorithmName;

    private List<ProcessMetrics> processMetrics;

    private double averageWaitingTime;
    private double averageTurnaroundTime;
    private double averageResponseTime;

    private List<ExecutionSlice> timeline;

    private List<String> stepLogs;

    // Constructor for Preemptive SJF

    public SimulationResult(
            List<ProcessMetrics> processMetrics,
            double averageWaitingTime,
            double averageTurnaroundTime,
            double averageResponseTime,
            List<ExecutionSlice> timeline
    ) {

        this.processMetrics = processMetrics;

        this.averageWaitingTime = averageWaitingTime;
        this.averageTurnaroundTime = averageTurnaroundTime;
        this.averageResponseTime = averageResponseTime;

        this.timeline = timeline;
    }

    // Constructor for ACS

    public SimulationResult(
            String algorithmName,
            List<ProcessMetrics> processMetrics,
            double averageTurnaroundTime,
            double averageWaitingTime,
            double averageResponseTime,
            List<String> stepLogs
    ) {

        this.algorithmName = algorithmName;

        this.processMetrics = processMetrics;

        this.averageTurnaroundTime = averageTurnaroundTime;
        this.averageWaitingTime = averageWaitingTime;
        this.averageResponseTime = averageResponseTime;

        this.stepLogs = stepLogs;
    }

    public String getAlgorithmName() {
        return algorithmName;
    }

    public List<ProcessMetrics> getProcessMetrics() {
        return processMetrics;
    }

    public double getAverageWaitingTime() {
        return averageWaitingTime;
    }

    public double getAverageTurnaroundTime() {
        return averageTurnaroundTime;
    }

    public double getAverageResponseTime() {
        return averageResponseTime;
    }

    public List<ExecutionSlice> getTimeline() {
        return timeline;
    }

    public List<String> getStepLogs() {
        return stepLogs;
    }
}