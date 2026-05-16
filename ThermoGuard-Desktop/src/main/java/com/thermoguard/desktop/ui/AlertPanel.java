package com.thermoguard.desktop.ui;

import com.thermoguard.desktop.data.DatabaseHelper;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class AlertPanel extends JPanel {

    private static final Color BG = new Color(0x0D1117);
    private static final Color CARD = new Color(0x161B22);
    private static final Color TEXT = new Color(0xE6EDF3);
    private static final Color RED = new Color(0xFF4444);
    private static final Color ORANGE = new Color(0xFF6B35);
    private static final Color CYAN = new Color(0x00D4AA);

    private final DatabaseHelper db;
    private final DefaultTableModel tableModel;

    public AlertPanel(DatabaseHelper db) {
        this.db = db;
        setBackground(BG);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("告警中心");
        title.setForeground(CYAN); title.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        String[] cols = {"等级", "传感器", "当前温度", "阈值", "时间", "类型", "状态"};
        tableModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(tableModel);
        table.setBackground(CARD);
        table.setForeground(TEXT);
        table.setGridColor(new Color(0x30363D));
        table.setRowHeight(28);
        table.getTableHeader().setBackground(CARD);
        table.getTableHeader().setForeground(TEXT);

        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton refreshBtn = new JButton("刷新");
        refreshBtn.setBackground(CARD); refreshBtn.setForeground(TEXT);
        refreshBtn.addActionListener(e -> loadAlerts());
        add(refreshBtn, BorderLayout.SOUTH);

        loadAlerts();
    }

    void loadAlerts() {
        tableModel.setRowCount(0);
        List<Map<String, Object>> alerts = db.query(
            "SELECT * FROM alert_log ORDER BY created_at DESC LIMIT 100");
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm");
        for (Map<String, Object> a : alerts) {
            String level = String.valueOf(a.get("alert_level"));
            String levelLabel = level.contains("emergency") ? "紧急" : level.contains("critical") ? "严重" : "预警";
            tableModel.addRow(new Object[]{
                levelLabel,
                "传感器 #" + a.get("sensor_id"),
                String.format("%.1f°C", ((Number)a.get("current_temp")).doubleValue()),
                String.format("%.1f°C", ((Number)a.get("threshold_temp")).doubleValue()),
                sdf.format(new Date(((Number)a.get("created_at")).longValue())),
                "high_temp".equals(a.get("alert_type")) ? "高温" : "低温",
                "1".equals(String.valueOf(a.get("is_handled"))) ? "已处理" : "活跃"
            });
        }
    }
}
