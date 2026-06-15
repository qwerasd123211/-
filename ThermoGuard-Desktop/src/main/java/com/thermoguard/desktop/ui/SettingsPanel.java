package com.thermoguard.desktop.ui;

import com.thermoguard.desktop.data.DatabaseHelper;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

public class SettingsPanel extends JPanel {

    private static final Color BG = new Color(0x0D1117);
    private static final Color CARD = new Color(0x161B22);
    private static final Color TEXT = new Color(0xE6EDF3);
    private static final Color SUB = new Color(0x8B949E);
    private static final Color CYAN = new Color(0x00D4AA);

    private final DatabaseHelper db;

    public SettingsPanel(DatabaseHelper db) {
        this.db = db;
        setBackground(BG);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        JLabel title = new JLabel("设置");
        title.setForeground(CYAN); title.setFont(new Font("Microsoft YaHei", Font.BOLD, 22));
        title.setAlignmentX(LEFT_ALIGNMENT);
        add(title);
        add(Box.createVerticalStrut(16));

        // Thresholds
        addSection("全局阈值");
        JSlider highSlider = addSlider("高温阈值", 20, 60, 35);
        JSlider lowSlider = addSlider("低温阈值", -10, 20, 5);

        JButton saveBtn = new JButton("保存阈值");
        saveBtn.setBackground(CARD); saveBtn.setForeground(TEXT);
        saveBtn.setAlignmentX(LEFT_ALIGNMENT);
        saveBtn.addActionListener(e -> {
            db.execute("UPDATE sensor_config SET high_threshold=" + highSlider.getValue() + ", low_threshold=" + lowSlider.getValue());
            JOptionPane.showMessageDialog(this, "阈值已保存");
        });
        add(saveBtn);
        add(Box.createVerticalStrut(16));

        // Sensor list
        addSection("传感器列表");
        List<Map<String, Object>> sensors = db.query("SELECT * FROM sensor_config");
        for (Map<String, Object> s : sensors) {
            JLabel sl = new JLabel("[" + s.get("sensor_name") + "] 高: " + s.get("high_threshold") + "°C  低: " + s.get("low_threshold") + "°C");
            sl.setForeground(SUB); sl.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
            sl.setAlignmentX(LEFT_ALIGNMENT);
            add(sl);
        }

        add(Box.createVerticalStrut(16));
        addSection("关于");
        JLabel about = new JLabel("ThermoGuard 温控卫士 v1.0.0 - Windows 桌面版");
        about.setForeground(SUB); about.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        about.setAlignmentX(LEFT_ALIGNMENT);
        add(about);
    }

    private void addSection(String txt) {
        JLabel l = new JLabel(txt);
        l.setForeground(TEXT); l.setFont(new Font("Microsoft YaHei", Font.BOLD, 15));
        l.setAlignmentX(LEFT_ALIGNMENT);
        add(l);
        add(Box.createVerticalStrut(8));
    }

    private JSlider addSlider(String label, int min, int max, int val) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setBackground(BG);
        row.setAlignmentX(LEFT_ALIGNMENT);
        JLabel l = new JLabel(label);
        l.setForeground(SUB); l.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        l.setPreferredSize(new Dimension(80, 20));
        row.add(l, BorderLayout.WEST);

        JSlider slider = new JSlider(min, max, val);
        slider.setBackground(BG);
        JLabel v = new JLabel(val + "°C");
        v.setForeground(TEXT); v.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        v.setPreferredSize(new Dimension(50, 20));
        slider.addChangeListener(e -> v.setText(slider.getValue() + "°C"));
        row.add(slider, BorderLayout.CENTER);
        row.add(v, BorderLayout.EAST);
        add(row);
        return slider;
    }
}
