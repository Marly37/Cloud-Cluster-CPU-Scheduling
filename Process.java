package model;

public class Process {

    private String id;

    private int arrivalTime;
    private int burstTime;
    private int priority;

    private int initialPriority;
    private int remainingTime;

    private int firstStartTime;
    private int finishTime;

    public Process(String id, int arrivalTime, int burstTime, int priority) {

        this.id = id;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.priority = priority;

        this.initialPriority = priority;
        this.remainingTime = burstTime;

        this.firstStartTime = -1;
        this.finishTime = -1;
    }

    public String getId() {
        return id;
    }

    public String getID() {
        return id;
    }

    public int getArrivalTime() {
        return arrivalTime;
    }

    public int getBurstTime() {
        return burstTime;
    }

    public int getPriority() {
        return priority;
    }

    public int getInitialPriority() {
        return initialPriority;
    }

    public int getRemainingTime() {
        return remainingTime;
    }

    public int getFirstStartTime() {
        return firstStartTime;
    }

    public int getFinishTime() {
        return finishTime;
    }

    public void setRemainingTime(int remainingTime) {
        this.remainingTime = remainingTime;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public void setFirstStartTime(int firstStartTime) {
        this.firstStartTime = firstStartTime;
    }

    public void setFinishTime(int finishTime) {
        this.finishTime = finishTime;
    }

    public Process deepCopy() {

        return new Process(
                id,
                arrivalTime,
                burstTime,
                initialPriority
        );
    }
}