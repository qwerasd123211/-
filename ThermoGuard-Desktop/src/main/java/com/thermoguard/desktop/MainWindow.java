package com.thermoguard.desktop;

import com.formdev.flatlaf.FlatDarkLaf;
import com.thermoguard.desktop.ui.DashboardPanel;
import com.thermoguard.desktop.ui.AlertPanel;
import com.thermoguard.desktop.ui.HistoryPanel;
import com.thermoguard.desktop.ui.SettingsPanel;
import com.thermoguard.desktop.data.DatabaseHelper;
import com.thermoguard.desktop.data.MockDataGenerator;

import javax.swing.*;
import java.awt.*;

public class MainWindow extends JFrame {

    private final JTabbedPane tabs = new JTabbedPane();
    private final MockDataGenerator generator;
    private final DatabaseHelper db;
    private DashboardPanel dashboard;
    private AlertPanel alertPanel;
    private HistoryPanel historyPanel;

    public MainWindow() {
        FlatDarkLaf.setup(); // modern dark theme

        setTitle("ThermoGuard 温控卫士 - Windows 桌面版");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 750);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 600));

        db = new DatabaseHelper();
        db.initialize();

        generator = new MockDataGenerator(db);
        generator.start();

        dashboard = new DashboardPanel(generator);
        alertPanel = new AlertPanel(db);
        historyPanel = new HistoryPanel(db);
        SettingsPanel settings = new SettingsPanel(db);

        tabs.addTab("仪表盘", dashboard);
        tabs.addTab("告警中心", alertPanel);
        tabs.addTab("历史数据", historyPanel);
        tabs.addTab("设置", settings);

        tabs.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));

        add(tabs);
        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MainWindow::new);
    }
}
