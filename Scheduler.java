package scheduler;

import model.Process;
import model.SimulationResult;

import java.util.List;

public interface Scheduler {

    SimulationResult schedule(
            List<Process> processes,
            int quantum,
            int contextSwitch
    );
}