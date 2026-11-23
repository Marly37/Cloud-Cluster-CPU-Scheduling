package metrics;

import model.Process;
import model.ProcessMetrics;

import java.util.ArrayList;
import java.util.List;

public class MetricsCalculator {

    public static List<ProcessMetrics> calculate(
            List<Process> processes) {

        List<ProcessMetrics> results = new ArrayList<>();

        for (Process p : processes) {

            int turnaroundTime =
                    p.getFinishTime() - p.getArrivalTime();

            int waitingTime =
                    turnaroundTime - p.getBurstTime();

            int responseTime =
                    p.getFirstStartTime() - p.getArrivalTime();

            ProcessMetrics metrics = new ProcessMetrics(
                    p.getId(),
                    waitingTime,
                    turnaroundTime,
                    responseTime
            );

            results.add(metrics);
        }

        return results;
    }

    public static double averageWaitingTime(
            List<ProcessMetrics> metrics) {

        double total = 0;

        for (ProcessMetrics m : metrics) {
            total += m.getWaitingTime();
        }

        return metrics.isEmpty() ? 0 : total / metrics.size();
    }

    public static double averageTurnaroundTime(
            List<ProcessMetrics> metrics) {

        double total = 0;

        for (ProcessMetrics m : metrics) {
            total += m.getTurnaroundTime();
        }

        return metrics.isEmpty() ? 0 : total / metrics.size();
    }

    public static double averageResponseTime(
            List<ProcessMetrics> metrics) {

        double total = 0;

        for (ProcessMetrics m : metrics) {
            total += m.getResponseTime();
        }

        return metrics.isEmpty() ? 0 : total / metrics.size();
    }
}