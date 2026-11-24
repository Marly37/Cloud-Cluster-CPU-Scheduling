package src.gui;

import src.model.Process;
import src.model.ProcessMetrics;
import src.model.SimulationResult;
import src.scheduler.ACSScheduler;
import src.scheduler.PreemptiveSJFScheduler;
import src.scheduler.Scheduler;
import src.utils.ProcessUtils;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bonus GUI for the CPU scheduling simulator.
 * Run with: java -cp out gui.MainGUI
 */
public class MainGUI extends JFrame {

    // ---- input widgets
    private final DefaultTableModel inputModel = new DefaultTableModel(
            new Object[] { "Process ID", "Arrival", "Burst", "Priority" }, 0);
    private final JTable inputTable = new JTable(inputModel);
    private final JSpinner quantumSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 1000, 1));
    private final JSpinner csSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 1000, 1));
    private final JComboBox<String> algoBox = new JComboBox<>(
            new String[] { "Preemptive SJF", "ACS (Adaptive Container Scheduler)" });

    // ---- output widgets
    private final GanttPanel gantt = new GanttPanel();
    private final DefaultTableModel queueModel = readOnlyModel(
            new Object[] { "Time", "Running", "Tier 1 (RR) / Ready queue", "Tier 2 (Priority)" });
    private final JTable queueTable = new JTable(queueModel);
    private final DefaultTableModel metricsModel = readOnlyModel(
            new Object[] { "Process", "Arrival", "Burst", "Finish", "Turnaround", "Waiting", "Response" });
    private final JTable metricsTable = new JTable(metricsModel);
    private final JLabel averagesLabel = new JLabel(" ");
    private final JLabel titleLabel = new JLabel(" ");

    // ---- playback
    private final JButton playButton = new JButton("Play");
    private final javax.swing.Timer playTimer;
    private List<ResultAdapter.Step> currentSteps = new ArrayList<>();

    public MainGUI() {
        super("Cloud-Cluster CPU Scheduling Simulator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setLayout(new BorderLayout(8, 8));

        playTimer = new javax.swing.Timer(600, e -> playNextStep());

        add(buildInputPanel(), BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);
        add(buildMetricsPanel(), BorderLayout.SOUTH);

        setSize(1050, 820);
        setLocationRelativeTo(null);
        loadTestCase1();
    }

    // ================================================================ layout

    private JPanel buildInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder("Input"));

        JScrollPane tableScroll = new JScrollPane(inputTable);
        tableScroll.setPreferredSize(new Dimension(420, 130));
        panel.add(tableScroll, BorderLayout.CENTER);

        // buttons under the table
        JPanel tableButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton add = new JButton("Add Process");
        JButton remove = new JButton("Remove Selected");
        JButton clear = new JButton("Clear");
        JButton tc1 = new JButton("Test Case 1");
        JButton tc2 = new JButton("Test Case 2");
        add.addActionListener(e -> addRow());
        remove.addActionListener(e -> removeSelectedRows());
        clear.addActionListener(e -> {
            stopEditing();
            inputModel.setRowCount(0);
        });
        tc1.addActionListener(e -> loadTestCase1());
        tc2.addActionListener(e -> loadTestCase2());
        tableButtons.add(add);
        tableButtons.add(remove);
        tableButtons.add(clear);
        tableButtons.add(tc1);
        tableButtons.add(tc2);
        panel.add(tableButtons, BorderLayout.SOUTH);

        // settings on the right
        JPanel settings = new JPanel();
        settings.setLayout(new javax.swing.BoxLayout(settings, javax.swing.BoxLayout.Y_AXIS));
        settings.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        settings.add(labelled("Algorithm", algoBox));
        settings.add(labelled("Quantum (Q)", quantumSpinner));
        settings.add(labelled("Context Switch (CS)", csSpinner));
        JButton run = new JButton("Run Simulation");
        run.setFont(run.getFont().deriveFont(Font.BOLD, 14f));
        run.addActionListener(e -> runSimulation());
        settings.add(javax.swing.Box.createVerticalStrut(8));
        run.setAlignmentX(Component.LEFT_ALIGNMENT);
        settings.add(run);
        panel.add(settings, BorderLayout.EAST);

        return panel;
    }

    private JPanel buildCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(8, 8));

        // Gantt
        JPanel ganttPanel = new JPanel(new BorderLayout());
        ganttPanel.setBorder(BorderFactory.createTitledBorder("Gantt Chart"));
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD));
        ganttPanel.add(titleLabel, BorderLayout.NORTH);
        JScrollPane ganttScroll = new JScrollPane(gantt);
        ganttScroll.setPreferredSize(new Dimension(900, 115));
        ganttPanel.add(ganttScroll, BorderLayout.CENTER);
        center.add(ganttPanel, BorderLayout.NORTH);

        // Queue state
        JPanel queuePanel = new JPanel(new BorderLayout());
        queuePanel
                .setBorder(BorderFactory.createTitledBorder("Queue State per Time Step (select a row, or press Play)"));
        queueTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        queueTable.getColumnModel().getColumn(0).setMaxWidth(60);
        queueTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        queueTable.getColumnModel().getColumn(2).setPreferredWidth(330);
        queueTable.getColumnModel().getColumn(3).setPreferredWidth(330);
        queueTable.setDefaultRenderer(Object.class, new QueueRenderer());
        queueTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onStepSelected();
            }
        });
        queuePanel.add(new JScrollPane(queueTable), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton prev = new JButton("< Prev");
        JButton next = new JButton("Next >");
        JButton full = new JButton("Show Full Chart");
        playButton.addActionListener(e -> togglePlay());
        prev.addActionListener(e -> moveSelection(-1));
        next.addActionListener(e -> moveSelection(1));
        full.addActionListener(e -> {
            stopPlaying();
            queueTable.clearSelection();
            gantt.setProgress(-1);
        });
        controls.add(prev);
        controls.add(playButton);
        controls.add(next);
        controls.add(full);
        queuePanel.add(controls, BorderLayout.SOUTH);

        center.add(queuePanel, BorderLayout.CENTER);
        return center;
    }

    private JPanel buildMetricsPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Metrics"));
        JScrollPane scroll = new JScrollPane(metricsTable);
        scroll.setPreferredSize(new Dimension(900, 120));
        panel.add(scroll, BorderLayout.CENTER);
        averagesLabel.setFont(averagesLabel.getFont().deriveFont(Font.BOLD));
        panel.add(averagesLabel, BorderLayout.SOUTH);
        return panel;
    }

    private static JPanel labelled(String text, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(4, 2));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(new JLabel(text), BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(260, 50));
        return p;
    }

    private static DefaultTableModel readOnlyModel(Object[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // ============================================================ input table

    private void stopEditing() {
        if (inputTable.isEditing()) {
            inputTable.getCellEditor().stopCellEditing();
        }
    }

    private void addRow() {
        stopEditing();
        inputModel.addRow(new Object[] { "P" + (inputModel.getRowCount() + 1), 0, 1, 1 });
    }

    private void removeSelectedRows() {
        stopEditing();
        int[] rows = inputTable.getSelectedRows();
        for (int i = rows.length - 1; i >= 0; i--) {
            inputModel.removeRow(rows[i]);
        }
    }

    private void loadTestCase1() {
        loadRows(new Object[][] { { "P1", 0, 4, 2 }, { "P2", 1, 7, 3 }, { "P3", 3, 2, 1 } }, 3, 0);
    }

    private void loadTestCase2() {
        loadRows(new Object[][] { { "P1", 0, 5, 4 }, { "P2", 1, 6, 2 }, { "P3", 4, 4, 3 } }, 3, 1);
    }

    private void loadRows(Object[][] rows, int q, int cs) {
        stopEditing();
        inputModel.setRowCount(0);
        for (Object[] r : rows) {
            inputModel.addRow(r);
        }
        quantumSpinner.setValue(q);
        csSpinner.setValue(cs);
    }

    /**
     * Reads + validates the table. Throws IllegalArgumentException with a readable
     * message.
     */
    private List<Process> readProcesses() {
        stopEditing();
        if (inputModel.getRowCount() == 0) {
            throw new IllegalArgumentException("Add at least one process.");
        }
        List<Process> list = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (int r = 0; r < inputModel.getRowCount(); r++) {
            int row = r + 1;
            String id = String.valueOf(inputModel.getValueAt(r, 0)).trim();
            if (id.isEmpty() || id.equals("null")) {
                throw new IllegalArgumentException("Row " + row + ": Process ID is empty.");
            }
            if (!ids.add(id)) {
                throw new IllegalArgumentException("Row " + row + ": duplicate Process ID '" + id + "'.");
            }
            int arrival = readInt(r, 1, "Arrival", row);
            int burst = readInt(r, 2, "Burst", row);
            int priority = readInt(r, 3, "Priority", row);
            if (arrival < 0) {
                throw new IllegalArgumentException("Row " + row + ": Arrival cannot be negative.");
            }
            if (burst <= 0) {
                throw new IllegalArgumentException("Row " + row + ": Burst must be greater than 0.");
            }
            list.add(new Process(id, arrival, burst, priority));
        }
        return list;
    }

    private int readInt(int r, int c, String name, int row) {
        try {
            return Integer.parseInt(String.valueOf(inputModel.getValueAt(r, c)).trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Row " + row + ": " + name + " must be a whole number.");
        }
    }

    // ========================================================== run simulation

    private void runSimulation() {
        stopPlaying();
        try {
            List<Process> processes = readProcesses();
            int quantum = (Integer) quantumSpinner.getValue();
            int cs = (Integer) csSpinner.getValue();

            // ---- the only place where the GUI touches the real schedulers ----
            Scheduler scheduler = algoBox.getSelectedIndex() == 0
                    ? new PreemptiveSJFScheduler()
                    : new ACSScheduler();
            SimulationResult result = scheduler.schedule(ProcessUtils.deepCopy(processes), quantum, cs);
            // -------------------------------------------------------------------

            showResult(result, processes, quantum, cs);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Simulation failed: " + ex,
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showResult(SimulationResult result, List<Process> processes, int q, int cs) {
        List<String> order = new ArrayList<>();
        Map<String, Process> byId = new LinkedHashMap<>();
        for (Process p : processes) {
            order.add(p.getId());
            byId.put(p.getId(), p);
        }

        titleLabel.setText((algoBox.getSelectedIndex() == 0 ? "Preemptive SJF" : "ACS")
                + "   (Q=" + q + ", CS=" + cs + ")");

        // Gantt
        gantt.setData(ResultAdapter.segments(result), order);

        // Queue state
        currentSteps = ResultAdapter.steps(result, processes);
        queueModel.setRowCount(0);
        for (ResultAdapter.Step s : currentSteps) {
            queueModel.addRow(new Object[] { s.time, s.running, s.tier1, s.tier2 });
        }

        // Metrics (SJF's metrics don't carry arrival/burst/finish, so fill them from
        // the input)
        metricsModel.setRowCount(0);
        for (ProcessMetrics m : result.getProcessMetrics()) {
            Process p = byId.get(m.getProcessId());
            int arrival = p != null ? p.getArrivalTime() : m.getArrivalTime();
            int burst = p != null ? p.getBurstTime() : m.getBurstTime();
            int finish = arrival + m.getTurnaroundTime();
            metricsModel.addRow(new Object[] { m.getProcessId(), arrival, burst, finish,
                    m.getTurnaroundTime(), m.getWaitingTime(), m.getResponseTime() });
        }
        averagesLabel.setText(String.format(
                "Average Waiting Time: %.2f     Average Turnaround Time: %.2f     Average Response Time: %.2f",
                result.getAverageWaitingTime(), result.getAverageTurnaroundTime(),
                result.getAverageResponseTime()));
    }

    // ============================================================== playback

    private void onStepSelected() {
        int row = queueTable.getSelectedRow();
        if (row >= 0 && row < currentSteps.size()) {
            gantt.setProgress(currentSteps.get(row).time + 1);
        }
    }

    private void moveSelection(int delta) {
        int n = queueModel.getRowCount();
        if (n == 0) {
            return;
        }
        int row = queueTable.getSelectedRow();
        int target = row < 0 ? (delta > 0 ? 0 : n - 1) : Math.max(0, Math.min(n - 1, row + delta));
        selectRow(target);
    }

    private void selectRow(int row) {
        queueTable.setRowSelectionInterval(row, row);
        queueTable.scrollRectToVisible(queueTable.getCellRect(row, 0, true));
    }

    private void togglePlay() {
        if (playTimer.isRunning()) {
            stopPlaying();
        } else if (queueModel.getRowCount() > 0) {
            if (queueTable.getSelectedRow() < 0 || queueTable.getSelectedRow() >= queueModel.getRowCount() - 1) {
                selectRow(0);
            }
            playButton.setText("Pause");
            playTimer.start();
        }
    }

    private void playNextStep() {
        int row = queueTable.getSelectedRow();
        if (row >= queueModel.getRowCount() - 1) {
            stopPlaying();
            return;
        }
        selectRow(row + 1);
    }

    private void stopPlaying() {
        playTimer.stop();
        playButton.setText("Play");
    }

    // ============================================================== renderer

    /** Greys out Context-Switch rows, bold for the running process. */
    private static class QueueRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, col);
            if (!selected) {
                String running = String.valueOf(table.getValueAt(row, 1));
                c.setBackground(running.toUpperCase().startsWith("CS") ? new Color(0xE0E0E0) : Color.WHITE);
            }
            return c;
        }
    }

    // ================================================================= main

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new MainGUI().setVisible(true);
        });
    }
}
