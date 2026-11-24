package cli;

import model.ProcessMetrics;
import model.SimulationResult;
import model.ExecutionSlice;

public class TablePrinter {

    public static void printResults(SimulationResult result) {

        if (result.getAlgorithmName() != null) {

            System.out.println("\n" + result.getAlgorithmName());
        }

        System.out.println("\nProcess Scheduling Results");

        // ACS Results
        if (result.getAlgorithmName() != null) {

            System.out.printf(
                    "%-12s %-12s %-12s %-12s %-12s%n",
                    "Process",
                    "Arrival",
                    "Finish",
                    "Turnaround",
                    "Waiting"
            );

            for (ProcessMetrics metric : result.getProcessMetrics()) {

                System.out.printf(
                        "%-12s %-12d %-12d %-12d %-12d%n",
                        metric.getProcessId(),
                        metric.getArrivalTime(),
                        metric.getFinishTime(),
                        metric.getTurnaroundTime(),
                        metric.getWaitingTime()
                );
            }

        } else {

            // SJF Results
            System.out.printf(
                    "%-12s %-12s %-12s %-12s%n",
                    "Process",
                    "Waiting",
                    "Turnaround",
                    "Response"
            );

            for (ProcessMetrics metric : result.getProcessMetrics()) {

                System.out.printf(
                        "%-12s %-12d %-12d %-12d%n",
                        metric.getProcessId(),
                        metric.getWaitingTime(),
                        metric.getTurnaroundTime(),
                        metric.getResponseTime()
                );
            }
        }

        System.out.println();

        System.out.printf(
                "Average Waiting Time: %.2f%n",
                result.getAverageWaitingTime()
        );

        System.out.printf(
                "Average Turnaround Time: %.2f%n",
                result.getAverageTurnaroundTime()
        );

        System.out.printf(
                "Average Response Time: %.2f%n",
                result.getAverageResponseTime()
        );

        // Print SJF Timeline
        if (result.getTimeline() != null
                && !result.getTimeline().isEmpty()) {

            System.out.println("\nSJF Scheduling Timeline:");

            for (ExecutionSlice slice : result.getTimeline()) {

                System.out.printf(
                        "%-10s | %d - %d%n",
                        slice.getProcessId(),
                        slice.getStartTime(),
                        slice.getEndTime()
                );
            }
        }

        // Print ACS Timeline
        if (result.getStepLogs() != null) {

            System.out.println("\nScheduling Timeline:");

            for (String log : result.getStepLogs()) {

                System.out.println(log);
            }
        }
    }
}