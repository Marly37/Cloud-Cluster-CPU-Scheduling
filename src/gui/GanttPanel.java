package src.gui;

import javax.swing.JPanel;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the Gantt chart: one coloured block per execution segment,
 * a time axis underneath, and an optional "progress" cursor
 * (everything after the cursor is drawn faded).
 */
public class GanttPanel extends JPanel {

    public enum Kind {
        RUN, CS, IDLE
    }

    /** One block on the chart: [start, end) */
    public static class Segment {
        public final String label;
        public final int start;
        public final int end;
        public final Kind kind;

        public Segment(String label, int start, int end, Kind kind) {
            this.label = label;
            this.start = start;
            this.end = end;
            this.kind = kind;
        }
    }

    private static final Color[] PALETTE = {
            new Color(0x8EC5FC), new Color(0xA8E6A3), new Color(0xFFD28C),
            new Color(0xF4A6C0), new Color(0xC9B6F2), new Color(0x9EE2D8),
            new Color(0xF7E27F), new Color(0xF2A38C), new Color(0xB8D4A0),
            new Color(0xA7B8F5)
    };
    private static final Color CS_COLOR = new Color(0x666666);
    private static final Color IDLE_COLOR = new Color(0xEEEEEE);

    private static final int UNIT = 32; // pixels per time unit
    private static final int LEFT = 20;
    private static final int TOP = 20;
    private static final int BAR_H = 44;

    private List<Segment> segments = new ArrayList<>();
    private final Map<String, Color> colors = new HashMap<>();
    private int maxTime = 0;
    private int progress = -1; // -1 = show everything

    public GanttPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(400, TOP + BAR_H + 40));
    }

    /**
     * @param processOrder process ids in input order (used to assign stable
     *                     colours)
     */
    public void setData(List<Segment> segs, List<String> processOrder) {
        this.segments = new ArrayList<>(segs);
        colors.clear();
        for (int i = 0; i < processOrder.size(); i++) {
            colors.put(processOrder.get(i), PALETTE[i % PALETTE.length]);
        }
        maxTime = 0;
        for (Segment s : segments) {
            maxTime = Math.max(maxTime, s.end);
        }
        progress = -1;
        setPreferredSize(new Dimension(LEFT * 2 + maxTime * UNIT, TOP + BAR_H + 40));
        revalidate();
        repaint();
    }

    /**
     * Show the chart "as of" time t (blocks after t are faded). -1 shows
     * everything.
     */
    public void setProgress(int t) {
        this.progress = t;
        repaint();
        if (t >= 0) {
            scrollRectToVisible(new Rectangle(LEFT + t * UNIT - UNIT * 4, 0, UNIT * 9, getHeight()));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (segments.isEmpty()) {
            g2.setColor(Color.GRAY);
            g2.drawString("Press Run to see the Gantt chart", 20, 40);
            g2.dispose();
            return;
        }

        if (progress >= 0) {
            drawSegments(g2, true); // faded "future"
            int px = LEFT + progress * UNIT;
            Shape oldClip = g2.getClip();
            g2.clipRect(0, 0, px, getHeight());
            drawSegments(g2, false); // solid "past"
            g2.setClip(oldClip);
            g2.setColor(new Color(0xD32F2F));
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(px, TOP - 8, px, TOP + BAR_H + 8);
        } else {
            drawSegments(g2, false);
        }
        drawAxis(g2);
        g2.dispose();
    }

    private void drawSegments(Graphics2D g2, boolean faded) {
        Composite old = g2.getComposite();
        if (faded) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
        }
        FontMetrics fm = g2.getFontMetrics();
        for (Segment s : segments) {
            int x = LEFT + s.start * UNIT;
            int w = (s.end - s.start) * UNIT;
            Color c = colorFor(s);
            g2.setColor(c);
            g2.fillRect(x, TOP, w, BAR_H);
            g2.setColor(c.darker());
            g2.setStroke(new BasicStroke(1f));
            g2.drawRect(x, TOP, w, BAR_H);

            String text = s.kind == Kind.IDLE ? "idle" : s.label;
            int tw = fm.stringWidth(text);
            if (tw < w - 4) {
                g2.setColor(s.kind == Kind.CS ? Color.WHITE : Color.BLACK);
                g2.drawString(text, x + (w - tw) / 2, TOP + (BAR_H + fm.getAscent()) / 2 - 2);
            }
        }
        g2.setComposite(old);
    }

    private void drawAxis(Graphics2D g2) {
        FontMetrics fm = g2.getFontMetrics();
        int baseY = TOP + BAR_H;
        g2.setColor(Color.DARK_GRAY);
        g2.setStroke(new BasicStroke(1f));
        for (int t = 0; t <= maxTime; t++) {
            int x = LEFT + t * UNIT;
            g2.drawLine(x, baseY, x, baseY + 5);
            String label = String.valueOf(t);
            g2.drawString(label, x - fm.stringWidth(label) / 2, baseY + 20);
        }
    }

    private Color colorFor(Segment s) {
        switch (s.kind) {
            case CS:
                return CS_COLOR;
            case IDLE:
                return IDLE_COLOR;
            default:
                Color c = colors.get(s.label);
                return c != null ? c : PALETTE[Math.abs(s.label.hashCode()) % PALETTE.length];
        }
    }
}
