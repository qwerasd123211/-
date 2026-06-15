package com.thermoguard.desktop.data;

import java.sql.*;
import java.util.*;

public class DatabaseHelper {
    private Connection conn;

    public void initialize() {
        try {
            Class.forName("org.sqlite.JDBC");
            conn = DriverManager.getConnection("jdbc:sqlite:thermoguard_desktop.db");
            conn.setAutoCommit(true);

            Statement stmt = conn.createStatement();
            stmt.execute("CREATE TABLE IF NOT EXISTS sensor_config (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, sensor_name TEXT, location TEXT, " +
                "high_threshold REAL DEFAULT 35.0, low_threshold REAL DEFAULT 5.0, is_active INTEGER DEFAULT 1)");
            stmt.execute("CREATE TABLE IF NOT EXISTS temperature_log (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, sensor_id INTEGER, temperature REAL, " +
                "humidity REAL, battery_level REAL, signal_strength INTEGER, recorded_at INTEGER)");
            stmt.execute("CREATE TABLE IF NOT EXISTS alert_log (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, sensor_id INTEGER, alert_level TEXT, " +
                "alert_type TEXT, current_temp REAL, threshold_temp REAL, is_handled INTEGER DEFAULT 0, created_at INTEGER)");

            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM sensor_config");
            if (rs.next() && rs.getInt(1) == 0) {
                String[][] sensors = {{"客厅","客厅"},{"卧室","卧室"},{"厨房","厨房"},{"仓库","仓库"}};
                PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO sensor_config (sensor_name, location, high_threshold, low_threshold) VALUES (?,?,35,5)");
                for (String[] s : sensors) { ps.setString(1, s[0]); ps.setString(2, s[1]); ps.executeUpdate(); }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void insertReading(long sensorId, double temp, Double humidity, Double battery, Integer signal) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO temperature_log (sensor_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?)");
            ps.setLong(1, sensorId); ps.setDouble(2, temp);
            if (humidity != null) ps.setDouble(3, humidity); else ps.setNull(3, Types.DOUBLE);
            if (battery != null) ps.setDouble(4, battery); else ps.setNull(4, Types.DOUBLE);
            if (signal != null) ps.setInt(5, signal); else ps.setNull(5, Types.INTEGER);
            ps.setLong(6, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void insertAlert(long sensorId, String level, String type, double temp, double threshold) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO alert_log (sensor_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?,?,?,?,?,?)");
            ps.setLong(1, sensorId); ps.setString(2, level); ps.setString(3, type);
            ps.setDouble(4, temp); ps.setDouble(5, threshold); ps.setLong(6, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<Map<String, Object>> query(String sql) {
        List<Map<String, Object>> rows = new ArrayList<>();
        try {
            ResultSet rs = conn.createStatement().executeQuery(sql);
            ResultSetMetaData md = rs.getMetaData();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    row.put(md.getColumnName(i), rs.getObject(i));
                }
                rows.add(row);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return rows;
    }

    public void execute(String sql) {
        try { conn.createStatement().execute(sql); } catch (SQLException e) { e.printStackTrace(); }
    }

    public Connection getConnection() { return conn; }
}
