package com.thermoguard.desktop.ui;

import com.thermoguard.desktop.data.MockDataGenerator;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DashboardPanel extends JPanel {

    private final MockDataGenerator generator;
    private final GaugePanel gauge = new GaugePanel();
    private final JPanel sensorCards = new JPanel(new GridLayout(1, 4, 10, 0));
    private final JLabel timeLabel = new JLabel("最后更新: --:--:--");
    private final JPanel sceneBar = new JPanel(new GridLayout(1, 4, 8, 0));

    private static final Color BG = new Color(0x0D1117);
    private static final Color CARD = new Color(0x161B22);
    private static final Color TEAL = new Color(0x00D4AA);
    private static final Color ORANGE = new Color(0xFF6B35);
    private static final Color RED = new Color(0xFF4444);
    private static final Color TEXT = new Color(0xE6EDF3);
    private static final Color SUB = new Color(0x8B949E);

    public DashboardPanel(MockDataGenerator generator) {
        this.generator = generator;
        setBackground(BG);
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        // Top: Demo label
        JLabel demoLabel = new JLabel("Demo 模式 · 模拟数据", SwingConstants.RIGHT);
        demoLabel.setForeground(SUB); demoLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 10));
        add(demoLabel, BorderLayout.NORTH);

        // Center: Gauge + Sensor cards + Scenes
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(BG);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(5, 0, 5, 0);
        g.gridx = 0; g.weightx = 1;

        g.gridy = 0;
        gauge.setPreferredSize(new Dimension(300, 300));
        center.add(gauge, g);

        g.gridy = 1;
        sensorCards.setBackground(BG);
        for (MockDataGenerator.SensorState s : generator.getSensors()) {
            sensorCards.add(createSensorCard(s));
        }
        center.add(sensorCards, g);

        g.gridy = 2;
        timeLabel.setForeground(SUB); timeLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        timeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        center.add(timeLabel, g);

        g.gridy = 3;
        sceneBar.setBackground(BG);
        String[][] scenes = {{"回家", "35°C/5°C"}, {"离家", "40°C/-10°C"}, {"睡眠", "28°C/10°C"}, {"节能", "38°C/2°C"}};
        for (String[] sc : scenes) {
            JButton btn = new JButton("<html><center>" + sc[0] + "<br><small>" + sc[1] + "</small></center></html>");
            btn.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
            btn.setBackground(CARD); btn.setForeground(TEXT);
            btn.setBorder(BorderFactory.createLineBorder(new Color(0x30363D)));
            btn.addActionListener(e -> JOptionPane.showMessageDialog(this, "已切换到: " + sc[0]));
            sceneBar.add(btn);
        }
        center.add(sceneBar, g);

        add(center, BorderLayout.CENTER);

        // Live update
        generator.onTick(() -> SwingUtilities.invokeLater(() -> {
            for (MockDataGenerator.SensorState s : generator.getSensors()) {
                if ("客厅".equals(s.name)) gauge.setTemperature(s.currentTemp);
            }
            timeLabel.setText("最后更新: " + new SimpleDateFormat("HH:mm:ss").format(new Date()));
            repaint();
        }));
    }

    private JPanel createSensorCard(MockDataGenerator.SensorState s) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JLabel name = new JLabel(s.name);
        name.setForeground(TEXT); name.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        card.add(name, BorderLayout.NORTH);

        JLabel status = new JLabel("在线");
        status.setForeground(TEAL); status.setFont(new Font("Microsoft YaHei", Font.PLAIN, 10));
        card.add(status, BorderLayout.SOUTH);

        return card;
    }

    // Custom gauge drawing
    private static class GaugePanel extends JPanel {
        private double temp = 25.0, animTemp = 25.0;
        private static final double MIN = -20, MAX = 80;

        GaugePanel() { setBackground(BG); }

        void setTemperature(double t) {
            new Thread(() -> {
                double from = animTemp;
                for (int i = 1; i <= 20; i++) {
                    animTemp = from + (t - from) * i / 20;
                    repaint();
                    try { Thread.sleep(20); } catch (InterruptedException e) {}
                }
            }).start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int r = Math.min(w, h) / 2 - 30;
            int cx = w / 2, cy = h / 2 + 10;

            // Background arc
            g2.setColor(new Color(0x30363D));
            g2.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 140, 260, Arc2D.OPEN));

            // Color zones
            double[][] zones = {{MIN, 18, 0x58A6FF}, {18, 28, 0x00D4AA}, {28, 35, 0xFF6B35}, {35, MAX, 0xFF4444}};
            for (double[] z : zones) {
                double s = (z[0] - MIN) / (MAX - MIN) * 260 + 140;
                double e = (z[1] - MIN) / (MAX - MIN) * 260 + 140;
                g2.setColor(new Color((int) z[2]));
                g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, s, e - s, Arc2D.OPEN));
            }

            // Pointer
            double angle = Math.toRadians((animTemp - MIN) / (MAX - MIN) * 260 + 140);
            int px = (int) (cx + (r - 10) * Math.cos(angle));
            int py = (int) (cy + (r - 10) * Math.sin(angle));
            g2.setColor(TEAL);
            g2.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(cx, cy, px, py);
            g2.fillOval(cx - 8, cy - 8, 16, 16);

            // Temperature text
            g2.setFont(new Font("Microsoft YaHei", Font.BOLD, 52));
            g2.setColor(TEXT);
            String txt = String.format("%.1f°", animTemp);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt, cx - fm.stringWidth(txt) / 2, cy + fm.getHeight() / 2);

            // Sensor name
            g2.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
            g2.setColor(SUB);
            String name = "客厅";
            fm = g2.getFontMetrics();
            g2.drawString(name, cx - fm.stringWidth(name) / 2, cy + 70);
        }
    }
}
