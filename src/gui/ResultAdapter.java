package src.gui;

import src.model.ExecutionSlice;
import src.model.Process;
import src.model.SimulationResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts a SimulationResult into what the GUI needs (Gantt segments +
 * per-step queue rows).
 *
 * - SJF returns a per-time-unit timeline (ExecutionSlice) -> we merge it into
 * blocks
 * and rebuild the ready queue from the input processes.
 * - ACS returns only text logs (stepLogs) -> we parse them.
 * Format expected (from ACSScheduler.formatStep):
 * "T= 0 | Exec: P1 | Tier 1:[...] | Tier 2:[...]"
 * so if Person 3 changes that format, only parseAcsSteps() here needs updating.
 */
public final class ResultAdapter {

    private ResultAdapter() {
    }

    /** One row of the queue-state table (one time unit). */
    public static class Step {
        public final int time;
        public final String running;
        public final String tier1;
        public final String tier2;

        public Step(int time, String running, String tier1, String tier2) {
            this.time = time;
            this.running = running;
            this.tier1 = tier1;
            this.tier2 = tier2;
        }
    }

    // ---------------------------------------------------------------- Gantt

    public static List<GanttPanel.Segment> segments(SimulationResult result) {
        List<GanttPanel.Segment> out = new ArrayList<>();

        if (result.getTimeline() != null && !result.getTimeline().isEmpty()) {
            for (ExecutionSlice s : result.getTimeline()) {
                addMerged(out, s.getProcessId(), s.getStartTime(), s.getEndTime());
            }
        } else if (result.getStepLogs() != null) {
            for (Step st : parseAcsSteps(result.getStepLogs())) {
                addMerged(out, st.running, st.time, st.time + 1);
            }
        }
        return out;
    }

    private static void addMerged(List<GanttPanel.Segment> out, String rawLabel, int start, int end) {
        GanttPanel.Kind kind = kindOf(rawLabel);
        String label = kind == GanttPanel.Kind.CS ? "CS"
                : kind == GanttPanel.Kind.IDLE ? "Idle" : rawLabel.trim();

        if (!out.isEmpty()) {
            GanttPanel.Segment last = out.get(out.size() - 1);
            if (last.label.equals(label) && last.end == start) {
                out.set(out.size() - 1, new GanttPanel.Segment(label, last.start, end, kind));
                return;
            }
        }
        out.add(new GanttPanel.Segment(label, start, end, kind));
    }

    private static GanttPanel.Kind kindOf(String label) {
        String l = label.trim();
        if (l.toUpperCase().startsWith("CS")) {
            return GanttPanel.Kind.CS;
        }
        if (l.equalsIgnoreCase("IDLE")) {
            return GanttPanel.Kind.IDLE;
        }
        return GanttPanel.Kind.RUN;
    }

    // ---------------------------------------------------------- Queue state

    public static List<Step> steps(SimulationResult result, List<Process> input) {
        if (result.getTimeline() != null && !result.getTimeline().isEmpty()) {
            return sjfSteps(result.getTimeline(), input);
        }
        if (result.getStepLogs() != null) {
            return parseAcsSteps(result.getStepLogs());
        }
        return new ArrayList<>();
    }

    /**
     * SJF has no queue info in its result, so rebuild the ready queue from the
     * timeline.
     */
    private static List<Step> sjfSteps(List<ExecutionSlice> timeline, List<Process> input) {
        Map<String, Integer> remaining = new LinkedHashMap<>();
        Map<String, Integer> arrival = new LinkedHashMap<>();
        for (Process p : input) {
            remaining.put(p.getId(), p.getBurstTime());
            arrival.put(p.getId(), p.getArrivalTime());
        }

        List<Step> steps = new ArrayList<>();
        for (ExecutionSlice slice : timeline) {
            GanttPanel.Kind kind = kindOf(slice.getProcessId());
            for (int t = slice.getStartTime(); t < slice.getEndTime(); t++) {
                StringBuilder ready = new StringBuilder();
                for (String id : remaining.keySet()) {
                    boolean isRunning = kind == GanttPanel.Kind.RUN && id.equals(slice.getProcessId());
                    if (!isRunning && arrival.get(id) <= t && remaining.get(id) > 0) {
                        if (ready.length() > 0) {
                            ready.append(", ");
                        }
                        ready.append(id).append("(rem:").append(remaining.get(id)).append(")");
                    }
                }
                String label = kind == GanttPanel.Kind.RUN ? slice.getProcessId() : slice.getProcessId().trim();
                steps.add(new Step(t, label, ready.length() == 0 ? "Empty" : ready.toString(), "-"));
            }
            if (kind == GanttPanel.Kind.RUN && remaining.containsKey(slice.getProcessId())) {
                int units = slice.getEndTime() - slice.getStartTime();
                remaining.put(slice.getProcessId(), remaining.get(slice.getProcessId()) - units);
            }
        }
        return steps;
    }

    private static List<Step> parseAcsSteps(List<String> logs) {
        List<Step> steps = new ArrayList<>();
        for (String line : logs) {
            try {
                String[] p = line.split("\\s\\|\\s");
                if (p.length < 4) {
                    continue;
                }
                int time = Integer.parseInt(p[0].replace("T=", "").trim());
                String exec = p[1].replace("Exec:", "").trim()
                        .replaceAll("\\s*\\(CS rem:\\s*\\d+\\)", "").trim();
                steps.add(new Step(time, exec, cleanTier(p[2], "Tier 1:"), cleanTier(p[3], "Tier 2:")));
            } catch (RuntimeException ignored) {
                // skip a line we cannot parse instead of crashing the GUI
            }
        }
        return steps;
    }

    private static String cleanTier(String part, String prefix) {
        String s = part.trim();
        if (s.startsWith(prefix)) {
            s = s.substring(prefix.length());
        }
        s = s.trim();
        if (s.startsWith("[") && s.endsWith("]")) {
            s = s.substring(1, s.length() - 1).trim();
        }
        return s.isEmpty() ? "Empty" : s;
    }
}
