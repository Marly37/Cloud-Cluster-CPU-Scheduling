package model;

public class ProcessMetrics {

    private String processId;

    private int arrivalTime;
    private int burstTime;
    private int finishTime;

    private int waitingTime;
    private int turnaroundTime;
    private int responseTime;

    public ProcessMetrics(
            String processId,
            int waitingTime,
            int turnaroundTime,
            int responseTime
    ) {

        this.processId = processId;
        this.waitingTime = waitingTime;
        this.turnaroundTime = turnaroundTime;
        this.responseTime = responseTime;
    }

    public ProcessMetrics(
            String processId,
            int arrivalTime,
            int burstTime,
            int finishTime,
            int turnaroundTime,
            int waitingTime,
            int responseTime
    ) {

        this.processId = processId;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.finishTime = finishTime;

        this.turnaroundTime = turnaroundTime;
        this.waitingTime = waitingTime;
        this.responseTime = responseTime;
    }

    public String getProcessId() {
        return processId;
    }

    public int getArrivalTime() {
        return arrivalTime;
    }

    public int getBurstTime() {
        return burstTime;
    }

    public int getFinishTime() {
        return finishTime;
    }

    public int getWaitingTime() {
        return waitingTime;
    }

    public int getTurnaroundTime() {
        return turnaroundTime;
    }

    public int getResponseTime() {
        return responseTime;
    }
}