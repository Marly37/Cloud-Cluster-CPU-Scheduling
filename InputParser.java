package cli;

import model.Process;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class InputParser {

    public static List<Process> readProcesses(Scanner scanner) {

        List<Process> processes = new ArrayList<>();

        System.out.print("Enter number of processes: ");

        int n = scanner.nextInt();

        if (n <= 0) {
            throw new IllegalArgumentException(
                    "Number of processes must be positive."
            );
        }

        for (int i = 0; i < n; i++) {

            System.out.println("\nProcess " + (i + 1));

            System.out.print("Enter Process ID: ");
            String id = scanner.next();

            System.out.print("Enter Arrival Time: ");
            int arrivalTime = scanner.nextInt();

            System.out.print("Enter Burst Time: ");
            int burstTime = scanner.nextInt();

            System.out.print("Enter Priority: ");
            int priority = scanner.nextInt();

            if (arrivalTime < 0 || burstTime <= 0) {

                throw new IllegalArgumentException(
                        "Invalid arrival time or burst time."
                );
            }

            processes.add(
                    new Process(
                            id,
                            arrivalTime,
                            burstTime,
                            priority
                    )
            );
        }

        return processes;
    }
}