package scheduler;

import model.Process;
import model.ProcessMetrics;
import model.SimulationResult;

import java.util.*;

public class ACSScheduler implements Scheduler {
    private static final int AGING_INTERVAL = 4;

    private enum Tier {
        Tier_1_RR,
        Tier_2_Priority
    }

    private static class RuntimeSatate {
        final Process process;
        int remainingBurst;
        int tier_2_Waiting_Time;
        Integer firstStartTime;
        Integer finishTime;

        RuntimeSatate(Process process) {
            this.process = process;
            this.remainingBurst = process.getBurstTime();
            this.tier_2_Waiting_Time = 0;
            this.firstStartTime = null;
            this.finishTime = null;
        }

        int getEffectivePriority() {
            int agingBonus = tier_2_Waiting_Time / AGING_INTERVAL;
            return process.getInitialPriority() - agingBonus;
        }
    }

    @Override
    public SimulationResult schedule(List<Process> processes, int quantum, int contextSwitch) {
        if (quantum <= 0) {
            throw new IllegalArgumentException("Quantum must be positive.");
        }
        if (contextSwitch < 0) {
            throw new IllegalArgumentException("Context switch CS cannot be negative.");
        }
        Map<String, RuntimeSatate> statesByID = new LinkedHashMap<>();
        List<RuntimeSatate> unarrived = new ArrayList<>();
        for (Process p : processes) {
            Process copy = p.deepCopy();
            RuntimeSatate state = new RuntimeSatate(copy);
            statesByID.put(copy.getID(), state);
            unarrived.add(state);
        }
        unarrived.sort(Comparator.comparingInt((RuntimeSatate s) -> s.process.getArrivalTime())
                .thenComparing(s -> s.process.getID()));
        Deque<RuntimeSatate> tier1Queue = new ArrayDeque<>();
        List<RuntimeSatate> tier2List = new ArrayList<>();
        List<String> stepLogs = new ArrayList<>();
        RuntimeSatate currentProcess = null;
        Tier currentTier = null;
        int currentQuantumUsed = 0;
        int csRemaining = 0;
        RuntimeSatate pendingSwitchTarget = null;
        Tier pendingSwitchTier = null;
        int time = 0;
        int completedCount = 0;
        int totalProcesses = statesByID.size();
        while (completedCount < totalProcesses) {
            Iterator<RuntimeSatate> it = unarrived.iterator();
            while (it.hasNext()) {
                RuntimeSatate arriving = it.next();
                if (arriving.process.getArrivalTime() == time) {
                    tier1Queue.addLast(arriving);
                    it.remove();
                }
            }
            for (RuntimeSatate s : tier2List) {
                if (s != currentProcess) {
                    s.tier_2_Waiting_Time++;
                }
            }
            if (csRemaining > 0) {
                csRemaining--;
                stepLogs.add(formatStep(time, "CS (" + pendingSwitchTarget.process.getID() + ")", tier1Queue, tier2List,
                        csRemaining));
                if (csRemaining == 0 && pendingSwitchTarget != null) {
                    currentProcess = pendingSwitchTarget;
                    currentTier = pendingSwitchTier;
                    currentQuantumUsed = 0;
                    pendingSwitchTarget = null;
                    pendingSwitchTier = null;
                }
                time++;
                continue;
            }
            if (currentProcess == null) {
                if (!tier1Queue.isEmpty()) {
                    RuntimeSatate next = tier1Queue.pollFirst();
                    if (contextSwitch > 0) {
                        csRemaining = contextSwitch;
                        pendingSwitchTarget = next;
                        pendingSwitchTier = Tier.Tier_1_RR;
                        stepLogs.add(
                                formatStep(time, "CS -> " + next.process.getID(), tier1Queue, tier2List, csRemaining));
                        time++;
                        continue;
                    } else {
                        currentProcess = next;
                        currentTier = Tier.Tier_1_RR;
                        currentQuantumUsed = 0;
                    }
                } else if (!tier2List.isEmpty()) {
                    RuntimeSatate next = selectHighestPriorityTier2(tier2List);
                    tier2List.remove(next);
                    if (contextSwitch > 0) {
                        csRemaining = contextSwitch;
                        pendingSwitchTarget = next;
                        pendingSwitchTier = Tier.Tier_2_Priority;
                        stepLogs.add(
                                formatStep(time, "CS -> " + next.process.getID(), tier1Queue, tier2List, csRemaining));
                        time++;
                        continue;
                    } else {
                        currentProcess = next;
                        currentTier = Tier.Tier_2_Priority;
                        currentQuantumUsed = 0;
                    }
                } else {
                    stepLogs.add(formatStep(time, "IDLE", tier1Queue, tier2List, 0));
                    time++;
                    continue;
                }
            }
            if (currentProcess.firstStartTime == null) {
                currentProcess.firstStartTime = time;
            }
            currentProcess.remainingBurst--;
            if (currentTier == Tier.Tier_1_RR) {
                currentQuantumUsed++;
            }
            stepLogs.add(formatStep(time, currentProcess.process.getID(), tier1Queue, tier2List, 0));
            time++;
            if (currentProcess.remainingBurst == 0) {
                currentProcess.finishTime = time;
                completedCount++;
                currentProcess = null;
                currentTier = null;
                currentQuantumUsed = 0;
            } else if (currentTier == Tier.Tier_1_RR && currentQuantumUsed >= quantum) {
                currentProcess.tier_2_Waiting_Time = 0;
                tier2List.add(currentProcess);
                currentProcess = null;
                currentTier = null;
                currentQuantumUsed = 0;
            }
        }
        List<ProcessMetrics> metricsList = new ArrayList<>();
        double sumTaT = 0.0;
        double sumWt = 0.0;
        double sumRt = 0.0;
        for (RuntimeSatate state : statesByID.values()) {
            int arrival = state.process.getArrivalTime();
            int burst = state.process.getBurstTime();
            int finish = state.finishTime != null ? state.finishTime : time;
            int start = state.firstStartTime != null ? state.firstStartTime : finish;
            int TaT = finish - arrival;
            int WT = TaT - burst;
            int RT = start - arrival;
            sumTaT += TaT;
            sumWt += WT;
            sumRt += RT;
            metricsList.add(new ProcessMetrics(state.process.getID(), arrival, burst, finish, TaT, WT, RT));
        }
        int n = Math.max(1, metricsList.size());
        return new SimulationResult("ACS (Q=" + quantum + " , CS=" + contextSwitch + ")", metricsList, sumTaT / n,
                sumWt / n, sumRt / n, stepLogs);
    }

    private RuntimeSatate selectHighestPriorityTier2(List<RuntimeSatate> tier2List) {
        RuntimeSatate best = tier2List.get(0);
        for (int i = 1; i < tier2List.size(); ++i) {
            RuntimeSatate candidate = tier2List.get(i);
            int best_priority = best.getEffectivePriority();
            int candidate_priority = candidate.getEffectivePriority();
            if (candidate_priority < best_priority) {
                best = candidate;
            } else if (candidate_priority == best_priority) {
                if (candidate.tier_2_Waiting_Time != best.tier_2_Waiting_Time) {
                    if (candidate.tier_2_Waiting_Time > best.tier_2_Waiting_Time) {
                        best = candidate;
                    }
                } else if (candidate.process.getArrivalTime() != best.process.getArrivalTime()) {
                    if (candidate.process.getArrivalTime() < best.process.getArrivalTime()) {
                        best = candidate;
                    }
                } else if (candidate.process.getID().compareTo(best.process.getID()) < 0) {
                    best = candidate;
                }
            }
        }
        return best;
    }

    private String formatStep(int t, String activeLabel, Deque<RuntimeSatate> tier1, List<RuntimeSatate> tier2,
            int csRem) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("T=%2d | Exec: %-12s", t, activeLabel));
        if (csRem > 0) {
            sb.append(" (CS rem: ").append(csRem).append(")");
        }
        sb.append(" | Tier 1:[");
        boolean first = true;
        for (RuntimeSatate s : tier1) {
            if (!first)
                sb.append(", ");
            sb.append(s.process.getID())
                    .append("(rem:").append(s.remainingBurst)
                    .append(", prio:").append(s.getEffectivePriority()).append(")");
            first = false;
        }
        sb.append("] | Tier 2:[");
        first = true;
        for (RuntimeSatate s : tier2) {
            if (!first)
                sb.append(", ");
            sb.append(s.process.getID())
                    .append("(rem:").append(s.remainingBurst)
                    .append(", wait:").append(s.tier_2_Waiting_Time)
                    .append(", effPrio:").append(s.getEffectivePriority()).append(")");
            first = false;
        }
        sb.append("]");
        return sb.toString();
    }
}
