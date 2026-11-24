package scheduler;

import model.Process;
import model.SimulationResult;
import model.ExecutionSlice;
import model.ProcessMetrics;

import metrics.MetricsCalculator;
import utils.ProcessUtils;

import java.util.ArrayList;
import java.util.List;

public class PreemptiveSJFScheduler implements Scheduler {

    @Override
    public SimulationResult schedule(
            List<Process> processes,
            int quantum,
            int contextSwitch
    ) {

        // 1. Copy the processes
        List<Process> copiedProcesses =
                ProcessUtils.deepCopy(processes);

        // 2. Initialize simulation variables
        int currentTime = 0;

        String lastExecutedProcessId = null;

        // 3. Create the timeline
        List<ExecutionSlice> timeline = new ArrayList<>();

        // 4. Scheduling logic
        while (!allProcessesFinished(copiedProcesses)) {

            Process shortest = getShortestProcess(
                    copiedProcesses,
                    currentTime
            );

            // CPU is idle
            if (shortest == null) {

                int nextArrival = getNextArrivalTime(
                        copiedProcesses,
                        currentTime
                );

                timeline.add(new ExecutionSlice(
                        "Idle",
                        currentTime,
                        nextArrival
                ));

                currentTime = nextArrival;

                // No context switch after idle
                lastExecutedProcessId = null;

                continue;
            }

            // Context Switching
            if (lastExecutedProcessId != null
                    && !lastExecutedProcessId.equals(shortest.getId())) {

                if (contextSwitch > 0) {

                    timeline.add(new ExecutionSlice(
                            "CS",
                            currentTime,
                            currentTime + contextSwitch
                    ));

                    currentTime += contextSwitch;
                }

                // Re-select the shortest process after CS
                lastExecutedProcessId = null;

                continue;
            }

            // First time this process runs
            if (shortest.getFirstStartTime() == -1) {
                shortest.setFirstStartTime(currentTime);
            }

            // Execute for one time unit
            shortest.setRemainingTime(
                    shortest.getRemainingTime() - 1
            );

            // Record execution
            timeline.add(new ExecutionSlice(
                    shortest.getId(),
                    currentTime,
                    currentTime + 1
            ));

            // Advance time
            currentTime++;

            // Check if process finished
            if (shortest.getRemainingTime() == 0) {
                shortest.setFinishTime(currentTime);
            }

            // Save the last executed process
            lastExecutedProcessId = shortest.getId();
        }

        // 5. Calculate metrics
        List<ProcessMetrics> metrics =
                MetricsCalculator.calculate(copiedProcesses);

        // 6. Calculate averages
        double averageWaitingTime =
                MetricsCalculator.averageWaitingTime(metrics);

        double averageTurnaroundTime =
                MetricsCalculator.averageTurnaroundTime(metrics);

        double averageResponseTime =
                MetricsCalculator.averageResponseTime(metrics);

        // 7. Return SimulationResult
        return new SimulationResult(
                metrics,
                averageWaitingTime,
                averageTurnaroundTime,
                averageResponseTime,
                timeline
        );
    }

    private int getNextArrivalTime(
            List<Process> processes,
            int currentTime
    ) {

        int nextArrival = Integer.MAX_VALUE;

        for (Process process : processes) {

            if (process.getRemainingTime() > 0
                    && process.getArrivalTime() > currentTime) {

                if (process.getArrivalTime() < nextArrival) {
                    nextArrival = process.getArrivalTime();
                }
            }
        }

        return nextArrival;
    }

    private boolean allProcessesFinished(List<Process> processes) {

        for (Process process : processes) {

            if (process.getRemainingTime() > 0) {
                return false;
            }
        }

        return true;
    }

    private Process getShortestProcess(
            List<Process> processes,
            int currentTime
    ) {

        Process shortest = null;

        for (Process process : processes) {

            if (process.getArrivalTime() <= currentTime
                    && process.getRemainingTime() > 0) {

                if (shortest == null
                        || process.getRemainingTime()
                        < shortest.getRemainingTime()) {

                    shortest = process;
                }
            }
        }

        return shortest;
    }
}