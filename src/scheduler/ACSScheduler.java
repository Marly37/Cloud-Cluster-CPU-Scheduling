package src.scheduler;

import src.model.Process;
import src.model.ProcessMetrics;
import src.model.SimulationResult;

import java.util.*;//for collections, lists,maps

public class ACSScheduler implements Scheduler {// el class el asasy bta3 el Adaptive Container Scheduler
    private static final int AGING_INTERVAL = 4;

    private enum Tier {
        Tier_1_RR,
        Tier_2_Priority
    }

    private static class RuntimeSatate {// inner class byshil el data elly bttghayar l kol process w hya btshtghl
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

        int getEffectivePriority() {// bn7sb kam mara khdt aging bonus b floor(wait / 4)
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
        } // map 3shan nwsal l state ay process b el ID bta3ha b tarteb el dkhol
        Map<String, RuntimeSatate> statesByID = new LinkedHashMap<>();
        List<RuntimeSatate> unarrived = new ArrayList<>();// list ll processes ely lsa magt4 l8ayt el w2t el haly
        for (Process p : processes) {
            Process copy = p.deepCopy();
            RuntimeSatate state = new RuntimeSatate(copy);// bn3ml RuntimeState gdeda ll copy de
            statesByID.put(copy.getID(), state);// bnda5lha f el map
            unarrived.add(state);// bnda5la f unarrived l8ayt ma arrivalTime yegy
        } // bnratb el unarrived bl arrival time w lw nafs el waqt bnratb bl ID
        unarrived.sort(Comparator.comparingInt((RuntimeSatate s) -> s.process.getArrivalTime())
                .thenComparing(s -> s.process.getID()));
        Deque<RuntimeSatate> tier1Queue = new ArrayDeque<>();
        List<RuntimeSatate> tier2List = new ArrayList<>();
        List<String> stepLogs = new ArrayList<>();// log byshil kol step btsl f kol time unit
        RuntimeSatate currentProcess = null;
        Tier currentTier = null;
        int currentQuantumUsed = 0;
        int csRemaining = 0;
        RuntimeSatate pendingSwitchTarget = null;// el process elly hn-switch leha b3d ma el CS ykhls
        Tier pendingSwitchTier = null;// el tier bta3t el process elly hn-switch leha
        int time = 0;
        boolean firstDispatch = true;
        int completedCount = 0;
        int totalProcesses = statesByID.size();
        while (completedCount < totalProcesses) {
            Iterator<RuntimeSatate> it = unarrived.iterator();
            while (it.hasNext()) {// bnshuf meen by arrive f el time el haly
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
                        csRemaining));// bnsgl f el log en fih CS shghal dlwaqty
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

                    if (contextSwitch > 0 && !firstDispatch) {
                        csRemaining = contextSwitch;
                        pendingSwitchTarget = next;
                        pendingSwitchTier = Tier.Tier_1_RR;
                        continue;
                    } else {// lw CS == 0 aw de awl dispatch, bnshghlha 3la tool
                        currentProcess = next;
                        currentTier = Tier.Tier_1_RR;
                        currentQuantumUsed = 0;
                        firstDispatch = false;
                    }

                } else if (!tier2List.isEmpty()) {
                    RuntimeSatate next = selectHighestPriorityTier2(tier2List);
                    tier2List.remove(next);

                    if (contextSwitch > 0 && !firstDispatch) {
                        csRemaining = contextSwitch;
                        pendingSwitchTarget = next;
                        pendingSwitchTier = Tier.Tier_2_Priority;
                        continue;
                    } else {
                        currentProcess = next;
                        currentTier = Tier.Tier_2_Priority;
                        currentQuantumUsed = 0;
                        firstDispatch = false;
                    }

                } else {// lw el etnen tiers fadyen w mafesh ay process wslt lsa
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
        } // bnbd2 n7sb el metrics l kol process (TaT, WT, RT)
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
            sumRt += RT;// bndef el metrics bta3t el process de f el list
            metricsList.add(new ProcessMetrics(state.process.getID(), arrival, burst, finish, TaT, WT, RT));
        } // bn-tmn en el denominator msh b zero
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
            } else if (candidate_priority == best_priority) {// awl tie-breaker: elly estnt aktr f Tier 2
                if (candidate.tier_2_Waiting_Time != best.tier_2_Waiting_Time) {
                    if (candidate.tier_2_Waiting_Time > best.tier_2_Waiting_Time) {
                        best = candidate;
                    } // tany tie-breaker: elly arrival time bta3ha aqdam
                } else if (candidate.process.getArrivalTime() != best.process.getArrivalTime()) {
                    if (candidate.process.getArrivalTime() < best.process.getArrivalTime()) {
                        best = candidate;
                    } // talet tie-breaker: bl ID
                } else if (candidate.process.getID().compareTo(best.process.getID()) < 0) {
                    best = candidate;
                }
            }
        }
        return best;
    }// method bt-format kol step f shkl string wadeh ll log w ll GUI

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