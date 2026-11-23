import cli.InputParser;
import cli.TablePrinter;

import model.Process;
import model.SimulationResult;

import scheduler.Scheduler;
import scheduler.ACSScheduler;
//import scheduler.PreemptiveSJFScheduler;

import utils.ProcessUtils;

import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Cloud Cluster Scheduling Simulator");

        try {

            List<Process> processes =
                    InputParser.readProcesses(scanner);

            System.out.print("Enter Quantum: ");
            int quantum = scanner.nextInt();

            System.out.print("Enter Context Switching: ");
            int contextSwitch = scanner.nextInt();

            if (quantum <= 0 || contextSwitch < 0) {

                throw new IllegalArgumentException(
                        "Invalid quantum or context switch."
                );
            }

            System.out.println("\nChoose Scheduler:");
            System.out.println("1. Preemptive SJF");
            System.out.println("2. ACS");

            int choice = scanner.nextInt();

            Scheduler scheduler = null;

            if (choice == 1) {

                //scheduler = new PreemptiveSJFScheduler();

            } else if (choice == 2) {

                scheduler = new ACSScheduler();

            } else {

                throw new IllegalArgumentException(
                        "Invalid scheduler choice."
                );
            }

            List<Process> simulationProcesses =
                    ProcessUtils.deepCopy(processes);

            SimulationResult result =
                    scheduler.schedule(
                            simulationProcesses,
                            quantum,
                            contextSwitch
                    );

            TablePrinter.printResults(result);

        } catch (Exception e) {

            System.out.println("Error: " + e.getMessage());

        } finally {

            scanner.close();
        }
    }
}