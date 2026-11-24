package src.scheduler;

import src.model.Process;
import src.model.SimulationResult;

import java.util.List;

public interface Scheduler {

    SimulationResult schedule(
            List<Process> processes,
            int quantum,
            int contextSwitch);
}