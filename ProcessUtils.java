package utils;

import model.Process;

import java.util.ArrayList;
import java.util.List;

public class ProcessUtils {

    public static List<Process> deepCopy(List<Process> processes) {

        List<Process> copiedProcesses = new ArrayList<>();

        for (Process process : processes) {

            copiedProcesses.add(process.deepCopy());
        }

        return copiedProcesses;
    }
}