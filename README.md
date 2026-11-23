# CS241: Cloud-Cluster CPU Scheduling Simulator

A Java-based operating system CPU scheduling simulator designed for a cloud node executing mixed containerized workloads—balancing latency-sensitive interactive services (e.g., live web servers) and CPU-heavy batch jobs (e.g., PyTorch model training)[cite: 1].

Developed for **CS241: Operating Systems - 1** (Faculty of Computers and Artificial Intelligence, Cairo University, Fall 2026)[cite: 1].

---

## Overview & Algorithms

The simulator models CPU execution with explicit **Context Switching (`CS`)** overhead and tracks process metrics alongside step-by-step queue states[cite: 1].

### 1. Preemptive Shortest-Job First (SRTF)
* Dynamically schedules the arrived process with the shortest remaining burst time[cite: 1].
* Accounts for context switching (`CS`) penalties whenever a running process is preempted or completes[cite: 1].

### 2. Adaptive Container Scheduler (ACS)
A custom 3-tier multi-level feedback scheduler engineered for mixed cloud workloads[cite: 1]:
* **Tier 1 (Round Robin):** All newly arriving processes enter a Round Robin queue with a static time quantum ($Q$) to guarantee low response times for interactive tasks[cite: 1]. Tier 1 strictly preempts Tier 2[cite: 2, 4].
* **Tier 2 (Non-Preemptive Priority):** Processes that consume their entire Tier 1 quantum without completing are classified as CPU-bound batch jobs and demoted to a Non-Preemptive Priority queue[cite: 1]. Once a Tier 2 process begins executing, it runs to completion without preemption (lower priority numbers indicate higher priority)[cite: 1, 4].
* **Tier 3 (Aging Mechanism):** Prevents starvation in Tier 2 by dynamically boosting the priority of waiting batch processes over time[cite: 1]:
  $$\text{Effective Priority} = \text{Initial Priority} - \left\lfloor \frac{\text{Wait Time in Tier 2}}{4} \right\rfloor$$

---

## Features

* **Step-by-Step Execution Trace:** Outputs heuristic demotion matrices and queue states at every time unit[cite: 1].
* **Performance Metrics:** Calculates per-process and average **Waiting Time**, **Turnaround Time**, and **Response Time**[cite: 1].
* **Graphical User Interface (GUI):** Interactive desktop visualization for configuring workloads, viewing Gantt charts, and inspecting queue transitions.

---

## Project Structure

```text
├── src/
│   ├── model/
│   │   ├── Process.java                # Process attributes & metric fields
│   │   └── SimulationResult.java       # Execution logs & summary metrics container
│   ├── scheduler/
│   │   ├── Scheduler.java              # Common scheduler interface
│   │   ├── PreemptiveSJFScheduler.java # Preemptive SJF (SRTF) implementation
│   │   └── ACSScheduler.java           # Adaptive Container Scheduler (Tiers 1-3)
│   ├── ui/
│   │   ├── CLI.java                    # Console runner & formatted ASCII tables
│   │   └── SchedulerGUI.java           # Java Swing/JavaFX GUI (Bonus)
│   └── Main.java                       # Application entry point
├── test_cases/                         # Sample & benchmark workload inputs
├── report/                             # PDF analysis, Q/CS sensitivity graphs & trade-offs
└── README.md
