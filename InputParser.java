package cli;

import model.ProcessMetrics;
import model.SimulationResult;

public class TablePrinter {

    public static void printResults(SimulationResult result) {

        if (result.getAlgorithmName() != null) {
            System.out.println("\n========== " + result.getAlgorithmName() + " ==========");
        }

        if (result.getStepLogs() != null) {

            System.out.println("\nScheduling Timeline");
            System.out.println("------------------------------------------------------------");

            System.out.printf(
                    "%-8s %-22s %s%n",
                    "Time",
                    "Process",
                    "Tier"
            );

            System.out.println("------------------------------------------------------------");

            for (String log : result.getStepLogs()) {
                System.out.println(log);
            }
        }

        System.out.println("\n========== PROCESS METRICS ==========");

        System.out.printf(
                "%-15s %-15s %-15s %-15s %-15s%n",
                "Process",
                "Arrival",
                "Finish",
                "Turnaround",
                "Waiting"
        );

        System.out.println(
                "--------------------------------------------------------------------------"
        );

        for (ProcessMetrics metric : result.getProcessMetrics()) {

            String processId = "\u200E" + metric.getProcessId() + "\u200E";

            System.out.printf(
                    "%-20s %-20d %-10d %-15d %-10d%n",
                    processId,
                    metric.getArrivalTime(),
                    metric.getFinishTime(),
                    metric.getTurnaroundTime(),
                    metric.getWaitingTime()
            );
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
    }
}
