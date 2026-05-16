package com.thermoguard.desktop.ui;

import com.thermoguard.desktop.data.DatabaseHelper;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class HistoryPanel extends JPanel {

    private static final Color BG = new Color(0x0D1117);
    private static final Color TEXT = new Color(0xE6EDF3);
    private static final Color CYAN = new Color(0x00D4AA);
    private final DatabaseHelper db;

    public HistoryPanel(DatabaseHelper db) {
        this.db = db;
        setBackground(BG);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("历史数据");
        title.setForeground(CYAN); title.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT));
        chips.setBackground(BG);
        String[] labels = {"今天", "本周", "本月"};
        for (String l : labels) {
            JButton chip = new JButton(l);
            chip.setBackground(new Color(0x161B22)); chip.setForeground(TEXT);
            chips.add(chip);
        }
        add(chips, BorderLayout.SOUTH);

        add(new ChartCanvas(), BorderLayout.CENTER);
    }

    private static class ChartCanvas extends JPanel {
        ChartCanvas() { setBackground(BG); setPreferredSize(new Dimension(800, 350)); }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth() - 60, h = getHeight() - 60, ox = 50, oy = 20;
            g2.setColor(new Color(0x30363D));
            g2.drawLine(ox, oy, ox, oy + h);
            g2.drawLine(ox, oy + h, ox + w, oy + h);

            // Simulated sine wave
            g2.setColor(CYAN);
            g2.setStroke(new BasicStroke(2));
            Path2D path = new Path2D.Double();
            for (int x = 0; x <= w; x += 3) {
                double y = oy + h / 2 - Math.sin(x / 50.0) * h / 3 - Math.sin(x / 20.0) * 10;
                if (x == 0) path.moveTo(ox + x, y);
                else path.lineTo(ox + x, y);
            }
            g2.draw(path);

            // Labels
            g2.setFont(new Font("Microsoft YaHei", Font.PLAIN, 10));
            g2.setColor(new Color(0x8B949E));
            for (int t = 0; t <= 24; t += 6) {
                int x = ox + t * w / 24;
                g2.drawString(t + ":00", x - 10, oy + h + 15);
                g2.drawLine(x, oy + h, x, oy + h + 4);
            }
        }
    }
}
