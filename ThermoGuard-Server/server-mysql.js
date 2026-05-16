const express = require('express');
const cors = require('cors');
const mysql = require('mysql2/promise');
const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');
const rateLimit = require('express-rate-limit');
const morgan = require('morgan');

const app = express();
const JWT_SECRET = process.env.JWT_SECRET || 'thermoguard_secret_key_2026';
const PORT = process.env.PORT || 3000;

app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use(morgan('short'));

// 速率限制: 每 IP 每分钟 60 次请求
const limiter = rateLimit({ windowMs: 60000, max: 60, message: { error: '请求过于频繁' } });
app.use('/api/', limiter);

let pool;

// ---------- 数据库 ----------
async function initDb() {
    pool = mysql.createPool({
        host: process.env.DB_HOST || 'localhost',
        port: parseInt(process.env.DB_PORT || '3306'),
        user: process.env.DB_USER || 'root',
        password: '123456',
        database: process.env.DB_NAME || 'thermoguard',
        waitForConnections: true,
        connectionLimit: 10,
        charset: 'utf8mb4'
    });

    const conn = await pool.getConnection();

    // 建表
    await conn.query(`CREATE TABLE IF NOT EXISTS users (
        id INT AUTO_INCREMENT PRIMARY KEY,
        username VARCHAR(50) UNIQUE NOT NULL,
        password_hash VARCHAR(255) NOT NULL,
        role VARCHAR(20) DEFAULT 'user',
        created_at BIGINT NOT NULL
    )`);

    await conn.query(`CREATE TABLE IF NOT EXISTS sensor_config (
        id INT AUTO_INCREMENT PRIMARY KEY,
        user_id INT NOT NULL DEFAULT 0,
        sensor_name VARCHAR(50) NOT NULL,
        location VARCHAR(50),
        device_mac VARCHAR(30),
        high_threshold DOUBLE DEFAULT 35.0,
        low_threshold DOUBLE DEFAULT 5.0,
        is_active TINYINT DEFAULT 1,
        created_at BIGINT NOT NULL DEFAULT 0,
        INDEX idx_sensor_user (user_id)
    )`);

    await conn.query(`CREATE TABLE IF NOT EXISTS temperature_log (
        id INT AUTO_INCREMENT PRIMARY KEY,
        sensor_id INT NOT NULL,
        user_id INT NOT NULL DEFAULT 0,
        temperature DOUBLE NOT NULL,
        humidity DOUBLE,
        battery_level DOUBLE,
        signal_strength INT,
        recorded_at BIGINT NOT NULL,
        INDEX idx_sensor_time (sensor_id, recorded_at),
        INDEX idx_user_time (user_id, recorded_at)
    )`);

    await conn.query(`CREATE TABLE IF NOT EXISTS alert_log (
        id INT AUTO_INCREMENT PRIMARY KEY,
        sensor_id INT NOT NULL,
        user_id INT NOT NULL DEFAULT 0,
        alert_level VARCHAR(20) NOT NULL,
        alert_type VARCHAR(20) NOT NULL,
        current_temp DOUBLE NOT NULL,
        threshold_temp DOUBLE NOT NULL,
        is_handled TINYINT DEFAULT 0,
        handled_at BIGINT,
        handled_by VARCHAR(50),
        created_at BIGINT NOT NULL,
        INDEX idx_alert_user (user_id, created_at)
    )`);

    await conn.query(`CREATE TABLE IF NOT EXISTS scenario_config (
        id INT AUTO_INCREMENT PRIMARY KEY,
        scenario_name VARCHAR(50) NOT NULL,
        display_name VARCHAR(50) NOT NULL,
        high_threshold DOUBLE DEFAULT 35.0,
        low_threshold DOUBLE DEFAULT 5.0,
        is_active TINYINT DEFAULT 1,
        created_at BIGINT NOT NULL
    )`);

    // 默认管理员 (密码 admin123)
    const [adminRows] = await conn.query("SELECT id FROM users WHERE username='admin'");
    if (adminRows.length === 0) {
        const hash = bcrypt.hashSync('admin123', 10);
        await conn.query("INSERT INTO users (username, password_hash, role, created_at) VALUES ('admin',?,'admin',?)", [hash, Date.now()]);
        console.log('默认管理员已创建: admin / admin123');
    }
    const [[adminUser]] = await conn.query("SELECT id FROM users WHERE username='admin'");

    // 为 admin 创建默认传感器
    const [cnt] = await conn.query('SELECT COUNT(*) as c FROM sensor_config WHERE user_id=?', [adminUser.id]);
    if (cnt[0].c === 0) {
        const sensors = [
            ['客厅', '客厅', 35.0, 5.0],
            ['卧室', '卧室', 35.0, 5.0],
            ['厨房', '厨房', 35.0, 5.0],
            ['仓库', '仓库', 35.0, 5.0]
        ];
        for (const s of sensors) {
            await conn.query(
                'INSERT INTO sensor_config (user_id, sensor_name, location, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?,?)',
                [adminUser.id, ...s, Date.now()]
            );
        }
        console.log('默认传感器已创建（admin 账号）');
    }

    // 默认场景（全局共享）
    const [scnt] = await conn.query('SELECT COUNT(*) as c FROM scenario_config');
    if (scnt[0].c === 0) {
        const scenarios = [
            ['home',  '回家', 35.0,   5.0],
            ['away',  '离家', 40.0, -10.0],
            ['sleep', '睡眠', 28.0,  10.0],
            ['eco',   '节能', 38.0,   2.0]
        ];
        for (const s of scenarios) {
            await conn.query(
                'INSERT INTO scenario_config (scenario_name, display_name, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?)',
                [...s, Date.now()]
            );
        }
    }

    conn.release();
    global.adminUserId = adminUser.id;
    console.log('MySQL 数据库就绪 (admin ID=' + adminUser.id + ')');
}

// ---------- 鉴权中间件 ----------
function authRequired(req, res, next) {
    const header = req.headers.authorization;
    if (!header || !header.startsWith('Bearer ')) {
        return res.status(401).json({ code: 4003, error: '请先登录' });
    }
    try {
        req.user = jwt.verify(header.split(' ')[1], JWT_SECRET);
        next();
    } catch (e) {
        return res.status(401).json({ code: 4003, error: 'Token 无效或已过期' });
    }
}

// ===================== 用户系统 =====================

app.post('/api/auth/register', async (req, res) => {
    const { username, password } = req.body;
    if (!username || !password || password.length < 4) {
        return res.status(400).json({ code: 4001, error: '用户名和密码（≥4位）为必填' });
    }
    try {
        const [existing] = await pool.query('SELECT id FROM users WHERE username=?', [username]);
        if (existing.length > 0) {
            return res.status(409).json({ code: 4009, error: '用户名已存在' });
        }
        const hash = bcrypt.hashSync(password, 10);
        await pool.query('INSERT INTO users (username, password_hash, created_at) VALUES (?,?,?)',
            [username, hash, Date.now()]);
        const [newUser] = await pool.query('SELECT id FROM users WHERE username=?', [username]);
        const token = jwt.sign({ id: newUser[0].id, username, role: 'user' }, JWT_SECRET, { expiresIn: '7d' });
        res.json({ code: 0, token, username, userId: newUser[0].id });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.post('/api/auth/login', async (req, res) => {
    const { username, password } = req.body;
    if (!username || !password) return res.status(400).json({ code: 4001, error: '用户名和密码为必填' });
    try {
        const [users] = await pool.query('SELECT * FROM users WHERE username=?', [username]);
        if (users.length === 0 || !bcrypt.compareSync(password, users[0].password_hash)) {
            return res.status(401).json({ code: 4003, error: '用户名或密码错误' });
        }
        const token = jwt.sign({ id: users[0].id, username, role: users[0].role }, JWT_SECRET, { expiresIn: '7d' });
        res.json({ code: 0, token, username, role: users[0].role, userId: users[0].id });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.put('/api/auth/password', authRequired, async (req, res) => {
    const { oldPassword, newPassword } = req.body;
    if (!newPassword || newPassword.length < 4) return res.status(400).json({ code: 4001, error: '新密码至少4位' });
    try {
        const [users] = await pool.query('SELECT * FROM users WHERE username=?', [req.user.username]);
        if (!bcrypt.compareSync(oldPassword, users[0].password_hash)) {
            return res.status(403).json({ code: 4003, error: '原密码错误' });
        }
        const hash = bcrypt.hashSync(newPassword, 10);
        await pool.query('UPDATE users SET password_hash=? WHERE username=?', [hash, req.user.username]);
        res.json({ code: 0, message: '密码已修改' });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.get('/api/auth/me', authRequired, (req, res) => {
    res.json({ username: req.user.username, role: req.user.role });
});

// ===================== 传感器管理 =====================

app.get('/api/sensors', authRequired, async (req, res) => {
    const [rows] = await pool.query('SELECT * FROM sensor_config WHERE user_id=? ORDER BY id', [req.user.id]);
    res.json({ code: 0, data: rows });
});

app.post('/api/sensors', authRequired, async (req, res) => {
    const { sensor_name, location, device_mac, high_threshold, low_threshold } = req.body;
    if (!sensor_name) return res.status(400).json({ code: 4001, error: '传感器名称为必填' });
    const [result] = await pool.query(
        'INSERT INTO sensor_config (user_id, sensor_name, location, device_mac, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?,?,?)',
        [req.user.id, sensor_name, location || null, device_mac || null, high_threshold || 35, low_threshold || 5, Date.now()]
    );
    res.json({ code: 0, id: result.insertId });
});

app.put('/api/sensors/:id', authRequired, async (req, res) => {
    const { sensor_name, location, high_threshold, low_threshold, is_active } = req.body;
    await pool.query(
        'UPDATE sensor_config SET sensor_name=COALESCE(?,sensor_name), location=COALESCE(?,location), high_threshold=COALESCE(?,high_threshold), low_threshold=COALESCE(?,low_threshold), is_active=COALESCE(?,is_active) WHERE id=? AND user_id=?',
        [sensor_name || null, location || null, high_threshold || null, low_threshold || null, is_active !== undefined ? is_active : null, req.params.id, req.user.id]
    );
    res.json({ code: 0 });
});

app.delete('/api/sensors/:id', authRequired, async (req, res) => {
    await pool.query('DELETE FROM sensor_config WHERE id=? AND user_id=?', [req.params.id, req.user.id]);
    res.json({ code: 0 });
});

// ===================== 温度数据 =====================

app.post('/api/temperature/upload', authRequired, async (req, res) => {
    const { sensor_id, temperature, humidity, battery, signal, timestamp } = req.body;
    if (!sensor_id || temperature === undefined) return res.status(400).json({ code: 4001, error: 'sensor_id 和 temperature 为必填' });
    await pool.query(
        'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
        [sensor_id, req.user.id, temperature, humidity || null, battery || null, signal || null, timestamp || Date.now()]
    );
    res.json({ code: 0 });
});

app.post('/api/temperature/batch', authRequired, async (req, res) => {
    const { readings, device_id } = req.body;
    if (!readings || !Array.isArray(readings) || readings.length === 0) {
        return res.status(400).json({ code: 4001, error: 'readings 数组为必填' });
    }
    const conn = await pool.getConnection();
    try {
        await conn.beginTransaction();
        for (const r of readings) {
            await conn.query(
                'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
                [r.sensor_id, req.user.id, r.temperature, r.humidity || null, r.battery || null, r.signal || null, r.timestamp || Date.now()]
            );
        }
        await conn.commit();
        res.json({ code: 0, count: readings.length, device_id });
    } catch (e) {
        await conn.rollback();
        res.status(500).json({ code: 5002, error: e.message });
    } finally {
        conn.release();
    }
});

app.get('/api/temperature/latest', authRequired, async (req, res) => {
    const [rows] = await pool.query(
        `SELECT t.*, s.sensor_name FROM temperature_log t
         JOIN sensor_config s ON t.sensor_id = s.id
         WHERE t.user_id = ? AND t.id IN (SELECT MAX(id) FROM temperature_log WHERE user_id = ? GROUP BY sensor_id)
         ORDER BY t.sensor_id`,
        [req.user.id, req.user.id]
    );
    res.json({ code: 0, data: rows });
});

app.get('/api/temperature/history', authRequired, async (req, res) => {
    const { sensor_id, from, to, limit, offset } = req.query;
    let sql = 'SELECT * FROM temperature_log WHERE user_id=?';
    const params = [req.user.id];
    if (sensor_id) { sql += ' AND sensor_id=?'; params.push(parseInt(sensor_id)); }
    if (from) { sql += ' AND recorded_at>=?'; params.push(parseInt(from)); }
    if (to) { sql += ' AND recorded_at<=?'; params.push(parseInt(to)); }
    sql += ' ORDER BY recorded_at DESC';
    if (limit) { sql += ' LIMIT ?'; params.push(parseInt(limit)); }
    if (offset) { sql += ' OFFSET ?'; params.push(parseInt(offset)); }

    const [rows] = await pool.query(sql, params);
    res.json({ code: 0, data: rows, count: rows.length });
});

// ===================== 场景 =====================

app.get('/api/scenarios', async (req, res) => {
    try {
        const [rows] = await pool.query('SELECT * FROM scenario_config ORDER BY id');
        res.json({ code: 0, data: rows });
    } catch (e) {
        res.status(500).json({ code: 5000, error: e.message });
    }
});

app.put('/api/scenarios/:id', async (req, res) => {
    const { high_threshold, low_threshold } = req.body;
    try {
        await pool.query(
            'UPDATE scenario_config SET high_threshold = COALESCE(?, high_threshold), low_threshold = COALESCE(?, low_threshold) WHERE id = ?',
            [high_threshold, low_threshold, req.params.id]
        );
        res.json({ code: 0 });
    } catch (e) {
        res.status(500).json({ code: 5000, error: e.message });
    }
});

// ===================== 统计 =====================

app.get('/api/statistics', authRequired, async (req, res) => {
    const { sensor_id, from, to } = req.query;
    let filter = ' AND user_id=?';
    let filterSensor = '';
    const params = [req.user.id];
    if (from) { filter += ' AND recorded_at>=?'; params.push(parseInt(from)); }
    if (to) { filter += ' AND recorded_at<=?'; params.push(parseInt(to)); }
    if (sensor_id) { filterSensor = ' AND sensor_id=?'; params.push(parseInt(sensor_id)); }

    const [[maxRow]] = await pool.query(`SELECT MAX(temperature) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[minRow]] = await pool.query(`SELECT MIN(temperature) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[avgRow]] = await pool.query(`SELECT AVG(temperature) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[countRow]] = await pool.query(`SELECT COUNT(*) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[sensorCount]] = await pool.query('SELECT COUNT(*) as v FROM sensor_config WHERE is_active=1 AND user_id=?', [req.user.id]);

    res.json({
        code: 0,
        data: {
            max: maxRow?.v,
            min: minRow?.v,
            avg: avgRow?.v ? Math.round(avgRow.v * 100) / 100 : null,
            totalRecords: countRow?.v,
            activeSensors: sensorCount?.v
        }
    });
});

app.get('/api/statistics/overview', authRequired, async (req, res) => {
    const [[alerts]] = await pool.query('SELECT COUNT(*) as c FROM alert_log WHERE is_handled=0 AND user_id=?', [req.user.id]);
    const [[todayMax]] = await pool.query(
        "SELECT MAX(temperature) as v FROM temperature_log WHERE recorded_at >= ? AND user_id=?",
        [Date.now() - 86400000, req.user.id]
    );
    const [sensors] = await pool.query('SELECT * FROM sensor_config WHERE is_active=1 AND user_id=?', [req.user.id]);
    res.json({
        code: 0,
        data: {
            activeAlerts: alerts.c,
            todayMaxTemp: todayMax?.v,
            sensorCount: sensors.length,
            sensors
        }
    });
});

// ===================== 告警 =====================

app.post('/api/alerts/upload', authRequired, async (req, res) => {
    const { sensor_id, level, type, current_temp, threshold_temp, timestamp } = req.body;
    if (!sensor_id || !level || !type) return res.status(400).json({ code: 4001, error: 'sensor_id/level/type 为必填' });
    await pool.query(
        'INSERT INTO alert_log (sensor_id, user_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?,?,?,?,?,?,?)',
        [sensor_id, req.user.id, level, type, current_temp || 0, threshold_temp || 35, timestamp || Date.now()]
    );
    res.json({ code: 0 });
});

app.get('/api/alerts', authRequired, async (req, res) => {
    const { handled, level, sensor_id, limit } = req.query;
    let sql = 'SELECT a.*, s.sensor_name FROM alert_log a LEFT JOIN sensor_config s ON a.sensor_id = s.id WHERE a.user_id=?';
    const params = [req.user.id];
    if (handled !== undefined) { sql += ' AND a.is_handled=?'; params.push(parseInt(handled)); }
    if (level) { sql += ' AND a.alert_level=?'; params.push(level); }
    if (sensor_id) { sql += ' AND a.sensor_id=?'; params.push(parseInt(sensor_id)); }
    sql += ' ORDER BY a.created_at DESC';
    if (limit) { sql += ' LIMIT ?'; params.push(parseInt(limit)); }
    else { sql += ' LIMIT 200'; }

    const [rows] = await pool.query(sql, params);
    res.json({ code: 0, data: rows, count: rows.length });
});

app.put('/api/alerts/:id/handle', authRequired, async (req, res) => {
    await pool.query('UPDATE alert_log SET is_handled=1, handled_at=?, handled_by=? WHERE id=?',
        [Date.now(), req.user.username, req.params.id]);
    res.json({ code: 0 });
});

app.put('/api/alerts/handle-all', authRequired, async (req, res) => {
    const [result] = await pool.query('UPDATE alert_log SET is_handled=1, handled_at=?, handled_by=? WHERE is_handled=0',
        [Date.now(), req.user.username]);
    res.json({ code: 0, affected: result.affectedRows });
});

// ===================== 数据清理 =====================

app.post('/api/maintenance/cleanup', authRequired, async (req, res) => {
    const { before } = req.body; // timestamp, delete records older than this
    const cutoff = before || (Date.now() - 90 * 86400000); // default: 90 days
    const [result] = await pool.query('DELETE FROM temperature_log WHERE recorded_at < ?', [cutoff]);
    await pool.query('DELETE FROM alert_log WHERE created_at < ? AND is_handled=1', [cutoff]);
    res.json({ code: 0, deletedRecords: result.affectedRows });
});

// ===================== AI 助手代理 =====================

app.post('/api/ai/chat', async (req, res) => {
    const { messages, apiKey } = req.body;
    if (!messages || !Array.isArray(messages)) {
        return res.status(400).json({ code: 4001, error: 'messages 数组为必填' });
    }
    const key = apiKey || process.env.DEEPSEEK_API_KEY;
    if (!key) {
        return res.status(400).json({ code: 4002, error: '请提供 DeepSeek API Key' });
    }
    try {
        const resp = await fetch('https://api.deepseek.com/v1/chat/completions', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': 'Bearer ' + key
            },
            body: JSON.stringify({
                model: 'deepseek-chat',
                messages: messages,
                temperature: 0.7,
                max_tokens: 1024
            })
        });
        const data = await resp.json();
        if (data.error) {
            return res.status(500).json({ code: 5003, error: 'AI API 错误: ' + (data.error.message || JSON.stringify(data.error)) });
        }
        if (data.choices && data.choices[0]) {
            res.json({ code: 0, reply: data.choices[0].message.content });
        } else {
            res.status(500).json({ code: 5002, error: 'AI 未返回有效响应' });
        }
    } catch (e) {
        res.status(500).json({ code: 5002, error: 'AI 服务请求失败: ' + e.message });
    }
});

// ===================== 天气代理 =====================

app.get('/api/weather', async (req, res) => {
    const city = req.query.city;
    if (!city) return res.status(400).json({ code: 4001, error: 'city 参数必填' });
    try {
        // 1. 地理编码：城市名 → 经纬度
        const geoUrl = 'https://geocoding-api.open-meteo.com/v1/search?name=' + encodeURIComponent(city) + '&count=1&language=zh&format=json';
        const geoResp = await fetch(geoUrl);
        const geoData = await geoResp.json();
        if (!geoData.results || geoData.results.length === 0) {
            return res.json({ code: 0, data: { city: city, temperature: null, condition: '未知', windSpeed: null, error: '未找到该城市，请检查城市名' } });
        }
        const loc = geoData.results[0];
        const cityName = loc.name || city;

        // 2. 获取天气
        const weatherUrl = 'https://api.open-meteo.com/v1/forecast?latitude=' + loc.latitude + '&longitude=' + loc.longitude + '&current_weather=true';
        const wResp = await fetch(weatherUrl);
        const wData = await wResp.json();
        const cw = wData.current_weather;
        if (!cw) {
            return res.json({ code: 0, data: { city: cityName, temperature: null, condition: '未知', windSpeed: null, error: '天气数据获取失败' } });
        }

        // 3. 天气码转中文
        const weatherCodes = { 0: '晴', 1: '少云', 2: '多云', 3: '阴', 45: '雾', 48: '霜雾', 51: '小毛毛雨', 53: '毛毛雨', 55: '大毛毛雨', 61: '小雨', 63: '中雨', 65: '大雨', 71: '小雪', 73: '中雪', 75: '大雪', 80: '阵雨', 81: '中阵雨', 82: '大阵雨', 95: '雷暴', 96: '冰雹雷暴', 99: '强冰雹雷暴' };
        const cond = weatherCodes[cw.weathercode] || '未知天气';

        res.json({ code: 0, data: { city: cityName, temperature: cw.temperature, condition: cond, windSpeed: cw.windspeed, windDirection: cw.winddirection } });
    } catch (e) {
        res.status(500).json({ code: 5002, error: '天气服务请求失败: ' + e.message });
    }
});

// ===================== Web 管理面板 =====================

app.get('/', (req, res) => {
    res.send(`<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>ThermoGuard - 智能温控监控系统</title>
<style>
*{margin:0;padding:0;box-sizing:border-box}
:root{--deep-dark:#0D1117;--dark-surface:#161B22;--cyber-teal:#00D4AA;--alert-orange:#FF6B35;--danger-red:#FF4444;--ice-blue:#58A6FF;--primary-text:#E6EDF3;--secondary-text:#8B949E;--border:#30363D}
body{font-family:'Segoe UI','Microsoft YaHei',sans-serif;background:var(--deep-dark);color:var(--primary-text);min-height:100vh}
.header{background:var(--dark-surface);padding:12px 20px;border-bottom:1px solid var(--border);display:flex;align-items:center;justify-content:space-between;position:sticky;top:0;z-index:100}
.header h1{color:var(--cyber-teal);font-size:18px;font-weight:500}
.header-left{display:flex;align-items:center;gap:12px}
.nav{display:flex;gap:8px}
.nav-btn{background:transparent;border:none;color:var(--secondary-text);padding:8px 16px;border-radius:6px;cursor:pointer;font-size:14px;transition:all .2s}
.nav-btn:hover{color:var(--primary-text);background:var(--border)}
.nav-btn.active{color:var(--cyber-teal);background:rgba(0,212,170,0.1)}
.main{max-width:1200px;margin:0 auto;padding:16px}
.card{background:var(--dark-surface);border:1px solid var(--border);border-radius:12px;padding:20px;margin-bottom:16px}
.card-header{display:flex;align-items:center;justify-content:space-between;margin-bottom:16px}
.card-title{color:var(--primary-text);font-size:16px;font-weight:500}
.card-subtitle{color:var(--secondary-text);font-size:12px;margin-top:4px}
/* 天气卡片 */
.weather-card{background:linear-gradient(135deg,#161B22 0%,#0D1117 100%);border:1px solid var(--border);border-radius:12px;padding:16px;margin-bottom:12px;display:flex;align-items:center;justify-content:space-between;cursor:pointer}.weather-card:hover{border-color:rgba(0,212,170,0.4)}
.weather-main{display:flex;align-items:center;gap:16px}
.weather-icon{font-size:40px;background:rgba(0,212,170,0.1);border-radius:50%;width:60px;height:60px;display:flex;align-items:center;justify-content:center}
.weather-temp{font-size:32px;font-weight:bold;color:var(--cyber-teal)}
.weather-city{color:var(--primary-text);font-size:15px;font-weight:500;margin-bottom:2px}
.weather-desc{margin-top:2px;color:var(--secondary-text);font-size:12px}
/* 温度计 */
.gauge-section{background:var(--dark-surface);border:1px solid var(--border);border-radius:12px;padding:20px;margin-bottom:12px}
.gauge-container{position:relative;width:260px;height:260px;margin:20px auto}
.gauge-canvas{width:100%;height:100%}
.current-temp{position:absolute;top:52%;left:50%;transform:translate(-50%,-50%);text-align:center}
.temp-value{font-size:48px;font-weight:bold;color:var(--primary-text);line-height:1}
.temp-unit{font-size:16px;color:var(--secondary-text);margin-left:2px}
.temp-label{font-size:13px;color:var(--secondary-text);margin-top:6px;font-weight:500}
.last-update{color:var(--secondary-text);font-size:11px;margin-top:12px;text-align:center}
/* 传感器卡片 */
.sensors-section{background:var(--dark-surface);border:1px solid var(--border);border-radius:12px;padding:20px;margin-bottom:12px}
.sensor-scroll{display:flex;gap:10px;padding:4px;scroll-behavior:smooth;justify-content:center;flex-wrap:wrap}
.sensor-scroll::-webkit-scrollbar{height:4px}
.sensor-scroll::-webkit-scrollbar-thumb{background:var(--border);border-radius:4px}
.sensor-scroll::-webkit-scrollbar-track{background:transparent}
.sensor-card{background:linear-gradient(135deg,#161B22 0%,#1a1f2e 100%);border:1px solid var(--border);border-radius:10px;padding:16px;min-width:160px;max-width:160px;flex-shrink:0;cursor:pointer;transition:all .2s}
.sensor-card:hover{border-color:rgba(0,212,170,0.4);transform:scale(1.02)}
.sensor-card.alert{border-color:var(--alert-orange)}
.sensor-card.critical{border-color:var(--danger-red);animation:pulse 2s infinite}
@keyframes pulse{0%,100%{box-shadow:0 0 0 0 rgba(255,68,68,0.4)}50%{box-shadow:0 0 0 8px rgba(255,68,68,0)}}
.sensor-header{display:flex;align-items:center;justify-content:space-between;margin-bottom:10px}
.sensor-name{color:var(--primary-text);font-size:13px;font-weight:500}
.sensor-status{display:flex;align-items:center;gap:5px}
.status-dot{width:6px;height:6px;border-radius:50%;background:var(--cyber-teal)}
.status-dot.offline{background:var(--secondary-text)}
.status-text{color:var(--secondary-text);font-size:10px}
.sensor-temp{font-size:28px;font-weight:bold;color:var(--primary-text);margin-bottom:6px}
.sensor-temp.alert{color:var(--alert-orange)}
.sensor-temp.critical{color:var(--danger-red)}
.sensor-stats{display:grid;grid-template-columns:1fr 1fr;gap:6px;font-size:10px}
.stat-item{color:var(--secondary-text)}
.stat-item span{color:var(--primary-text);font-weight:500}
.sparkline{height:30px;margin-top:8px;opacity:.5}
/* 场景按钮 */
.scene-buttons{display:flex;gap:8px}
.scene-btn{flex:1;padding:20px 12px;border:none;border-radius:10px;background:var(--dark-surface);border:1px solid var(--border);color:var(--primary-text);cursor:pointer;font-size:13px;font-weight:500;transition:all .2s;display:flex;flex-direction:column;align-items:center;gap:8px}
.scene-btn:hover{border-color:rgba(0,212,170,0.4)}
.scene-btn.active{border:2px solid var(--cyber-teal);background:rgba(0,212,170,0.05)}
.scene-btn svg{width:24px;height:24px}
/* 告警 */
.alert-item{display:flex;align-items:center;gap:12px;padding:12px;border-bottom:1px solid var(--border)}
.alert-item:hover{background:rgba(255,107,53,0.05)}
.alert-item:last-child{border-bottom:none}
.alert-icon{width:36px;height:36px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:bold}
.alert-icon.warning{background:rgba(255,107,53,0.2);color:var(--alert-orange)}
.alert-icon.critical{background:rgba(255,68,68,0.2);color:var(--danger-red)}
.alert-icon.emergency{background:rgba(255,68,68,0.3);color:var(--danger-red)}
.alert-content{flex:1}
.alert-title{color:var(--primary-text);font-size:14px;font-weight:500;margin-bottom:4px}
.alert-detail{color:var(--secondary-text);font-size:12px}
.alert-time{color:var(--secondary-text);font-size:11px}
.alert-badge{padding:4px 8px;border-radius:4px;font-size:11px;font-weight:500}
.badge-warning{background:rgba(255,107,53,0.15);color:var(--alert-orange)}
.badge-critical{background:rgba(255,68,68,0.15);color:var(--danger-red)}
.badge-handled{background:var(--border);color:var(--secondary-text)}
.handle-btn{background:var(--cyber-teal);color:#000;border:none;padding:6px 12px;border-radius:6px;font-size:12px;cursor:pointer;font-weight:500}
.handle-btn:hover{filter:brightness(1.1)}
/* 历史图表 */
.chart-container{height:300px;position:relative}
.chart-tabs{display:flex;gap:8px;margin-bottom:16px}
.chart-tab{padding:8px 16px;border:none;border-radius:6px;background:transparent;color:var(--secondary-text);cursor:pointer;font-size:13px;transition:all .2s}
.chart-tab:hover{color:var(--primary-text);background:var(--border)}
.chart-tab.active{color:var(--cyber-teal);background:rgba(0,212,170,0.1)}
.stats-summary{display:flex;gap:16px;margin-bottom:16px;padding:12px;background:var(--dark-surface);border:1px solid var(--border);border-radius:8px}
.stat-summary-item{flex:1;text-align:center}
.stat-summary-value{font-size:18px;font-weight:bold;color:var(--primary-text)}
.stat-summary-label{color:var(--secondary-text);font-size:11px;margin-top:4px}
.filters{display:flex;gap:12px;margin-bottom:16px;flex-wrap:wrap}
.filter-select{padding:8px 12px;border:1px solid var(--border);border-radius:6px;background:var(--dark-surface);color:var(--primary-text);font-size:13px;cursor:pointer}
.empty-state{text-align:center;padding:40px;color:var(--secondary-text)}
.loading{text-align:center;padding:40px;color:var(--secondary-text)}
.spinner{width:32px;height:32px;border:3px solid var(--border);border-top-color:var(--cyber-teal);border-radius:50%;animation:spin 1s linear infinite;margin:0 auto 12px}
@keyframes spin{to{transform:rotate(360deg)}}
.page{display:none}
.page.active{display:block}
.demo-tag{background:rgba(0,212,170,0.15);color:var(--cyber-teal);padding:2px 8px;border-radius:4px;font-size:10px;margin-left:8px}
.user-btn{background:rgba(0,212,170,0.1);color:var(--cyber-teal);border:1px solid var(--border);padding:6px 14px;border-radius:6px;cursor:pointer;font-size:13px;transition:all .2s}
.user-btn:hover{background:rgba(0,212,170,0.2)}
/* 登录页 */
.login-container{max-width:400px;margin:60px auto}
.login-card{background:var(--dark-surface);border:1px solid var(--border);border-radius:12px;padding:32px}
.login-card h2{color:var(--cyber-teal);font-size:22px;text-align:center;margin-bottom:24px}
.form-group{margin-bottom:16px}
.form-group label{display:block;color:var(--secondary-text);font-size:12px;margin-bottom:6px}
.form-group input{width:100%;padding:10px 14px;background:#0D1117;border:1px solid var(--border);border-radius:8px;color:var(--primary-text);font-size:14px;outline:none}
.form-group input:focus{border-color:var(--cyber-teal)}
.form-btn{width:100%;padding:12px;background:var(--cyber-teal);color:#000;border:none;border-radius:8px;font-size:15px;font-weight:600;cursor:pointer;margin-top:8px}
.form-btn:hover{filter:brightness(1.1)}
.form-switch{text-align:center;margin-top:16px;color:var(--secondary-text);font-size:13px;cursor:pointer}
.form-switch span{color:var(--ice-blue)}
.form-msg{text-align:center;margin-top:12px;font-size:13px}
.form-msg.error{color:var(--danger-red)}
.form-msg.ok{color:var(--cyber-teal)}
/* API 文档 */
.api-list{display:flex;flex-direction:column;gap:8px}
.api-item{display:flex;align-items:center;padding:12px;background:var(--dark-surface);border:1px solid var(--border);border-radius:8px}
.method{padding:4px 10px;border-radius:4px;font-size:11px;font-weight:bold;margin-right:12px}
.GET{background:#1a3a2a;color:#3fb950}
.POST{background:#1a2a3a;color:#58a6ff}
.PUT{background:#3a2a1a;color:#d29922}
.path{font-family:'Cascadia Code',Consolas,monospace;font-size:13px;flex:1}
.desc{color:var(--secondary-text);font-size:12px;margin-left:12px}
/* AI 悬浮球 */
.ai-bubble{position:fixed;right:16px;bottom:80px;width:52px;height:52px;border-radius:50%;background:linear-gradient(135deg,#00D4AA,#58A6FF);color:#000;display:flex;align-items:center;justify-content:center;font-size:22px;cursor:pointer;z-index:200;box-shadow:0 4px 20px rgba(0,212,170,0.4);transition:all .2s;user-select:none}
.ai-bubble:hover{transform:scale(1.1);box-shadow:0 6px 28px rgba(0,212,170,0.6)}
.ai-bubble:active{transform:scale(0.95)}
/* AI 聊天窗口 */
.chat-panel{position:fixed;right:16px;bottom:140px;width:360px;height:480px;background:var(--dark-surface);border:1px solid var(--border);border-radius:16px;display:flex;flex-direction:column;z-index:199;box-shadow:0 8px 40px rgba(0,0,0,0.5);overflow:hidden;transition:all .25s ease}
.chat-panel.hidden{opacity:0;pointer-events:none;transform:translateY(20px) scale(0.95)}
.chat-header{background:#1a1f2e;padding:12px 16px;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid var(--border)}
.chat-header span{color:var(--cyber-teal);font-size:15px;font-weight:500}
.chat-close{background:transparent;border:none;color:var(--secondary-text);font-size:20px;cursor:pointer;padding:4px 8px;border-radius:4px}
.chat-close:hover{color:var(--primary-text);background:var(--border)}
.chat-messages{flex:1;overflow-y:auto;padding:12px;display:flex;flex-direction:column;gap:10px}
.chat-msg{max-width:85%;padding:10px 14px;border-radius:12px;font-size:13px;line-height:1.5}
.chat-msg.user{align-self:flex-end;background:rgba(0,212,170,0.15);color:var(--primary-text);border-bottom-right-radius:4px}
.chat-msg.assistant{align-self:flex-start;background:var(--border);color:var(--primary-text);border-bottom-left-radius:4px}
.chat-msg .ts{font-size:10px;color:var(--secondary-text);margin-top:4px}
.chat-input-box{display:flex;gap:8px;padding:12px;border-top:1px solid var(--border);background:#1a1f2e}
.chat-input-box input{flex:1;padding:10px 14px;background:#0D1117;border:1px solid var(--border);border-radius:8px;color:var(--primary-text);font-size:13px;outline:none}
.chat-input-box input:focus{border-color:var(--cyber-teal)}
.chat-input-box button{background:var(--cyber-teal);color:#000;border:none;padding:10px 16px;border-radius:8px;font-weight:600;cursor:pointer;font-size:13px}
.chat-input-box button:disabled{opacity:.5;cursor:not-allowed}
@media(max-width:480px){.chat-panel{width:calc(100vw - 32px);right:16px;left:16px}}
</style>
</head>
<body>
<div class="header">
<div class="header-left">
<h1>ThermoGuard <span class="demo-tag">Demo 模式</span></h1>
<div class="nav">
<button class="nav-btn" data-page="dashboard">仪表盘</button>
<button class="nav-btn" data-page="alerts">告警</button>
<button class="nav-btn" data-page="history">历史</button>
<button class="nav-btn" data-page="api">API</button>
</div>
</div>
<button class="user-btn" id="user-btn" onclick="toggleAuth()">登录</button>
</div>

<div class="main">
<!-- 登录/注册页面 -->
<div class="page active" id="page-login">
<div class="login-container">
<div class="login-card">
<h2 id="login-title">登录 ThermoGuard</h2>
<div class="form-group"><label>用户名</label><input type="text" id="login-user" placeholder="请输入用户名"></div>
<div class="form-group"><label>密码</label><input type="password" id="login-pass" placeholder="请输入密码"></div>
<div id="login-msg" class="form-msg"></div>
<button class="form-btn" id="login-submit" onclick="doLogin()">登 录</button>
<div class="form-switch" onclick="switchAuthMode()">还没有账号？<span>立即注册</span></div>
</div>
</div>
</div>

<!-- 仪表盘页面 -->
<div class="page" id="page-dashboard">
<div class="weather-card" onclick="showCityDialog()" title="点击切换城市">
<div class="weather-main">
<div class="weather-icon">🌤</div>
<div><div class="weather-city" id="weather-city">北京</div><div class="weather-desc" id="weather-desc">多云 | 西北风 3级</div></div>
</div>
<div class="weather-temp" id="weather-temp">--°</div>
</div>
<div class="gauge-section">
<div class="gauge-container">
<canvas class="gauge-canvas" id="gaugeCanvas"></canvas>
<div class="current-temp"><div class="temp-value" id="gauge-temp">--</div><div class="temp-unit">°C</div><div class="temp-label" id="gauge-label">等待数据...</div></div>
</div>
<div class="last-update" id="last-update">最后更新: --:--:--</div>
</div>
<div class="sensors-section">
<div style="color:var(--primary-text);font-size:14px;font-weight:500;margin-bottom:12px;display:flex;align-items:center;justify-content:space-between">
<span>传感器列表</span><span style="color:var(--secondary-text);font-size:12px" id="sensor-count">0 个设备</span>
</div>
<div class="sensor-scroll" id="sensor-scroll"><div class="loading"><div class="spinner"></div>加载中...</div></div>
</div>
<div class="sensors-section">
<div style="color:var(--primary-text);font-size:14px;font-weight:500;margin-bottom:12px">场景模式</div>
<div class="scene-buttons">
<button class="scene-btn active" data-scene="home">
<svg viewBox="0 0 24 24" fill="currentColor"><path d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/></svg>回家</button>
<button class="scene-btn" data-scene="away">
<svg viewBox="0 0 24 24" fill="currentColor"><path d="M19 3H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-7 16l-5-5 1.41-1.41L12 16.17l7.59-7.59L21 10l-9 9z"/></svg>离家</button>
<button class="scene-btn" data-scene="sleep">
<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12.22 2L2 12.22l9.78 9.78L22 11.78 12.22 2zm-2 12l-4-4 4-4 4 4-4 4z"/></svg>睡眠</button>
<button class="scene-btn" data-scene="eco">
<svg viewBox="0 0 24 24" fill="currentColor"><path d="M16 6l2.29 2.29-4.88 4.88-4-4L2 16.59 3.41 18l6-6 4 4 6.3-6.29L22 12V6z"/></svg>节能</button>
</div>
</div>
</div>

<!-- 告警页面 -->
<div class="page" id="page-alerts">
<div class="card">
<div class="card-header"><div class="card-title">告警中心</div></div>
<div class="filters">
<select class="filter-select" id="filter-handled"><option value="">全部状态</option><option value="0">未处理</option><option value="1">已处理</option></select>
<select class="filter-select" id="filter-level"><option value="">全部等级</option><option value="WARNING">预警</option><option value="CRITICAL">严重</option><option value="EMERGENCY">紧急</option></select>
<button class="handle-btn" id="handle-all-btn">全部标记已处理</button>
</div>
<div id="alert-list"><div class="loading"><div class="spinner"></div>加载中...</div></div>
</div>
</div>

<!-- 历史页面 -->
<div class="page" id="page-history">
<div class="card">
<div class="card-header"><div><div class="card-title">历史数据</div><div class="card-subtitle">查看各传感器温度变化趋势</div></div></div>
<div class="filters"><select class="filter-select" id="filter-sensor"><option value="">全部传感器</option></select></div>
<div class="chart-tabs">
<button class="chart-tab active" data-range="today">今日</button>
<button class="chart-tab" data-range="week">本周</button>
<button class="chart-tab" data-range="month">本月</button>
</div>
<div class="stats-summary">
<div class="stat-summary-item"><div class="stat-summary-value" id="stat-h-max">--°C</div><div class="stat-summary-label">最高温度</div></div>
<div class="stat-summary-item"><div class="stat-summary-value" id="stat-h-min">--°C</div><div class="stat-summary-label">最低温度</div></div>
<div class="stat-summary-item"><div class="stat-summary-value" id="stat-h-avg">--°C</div><div class="stat-summary-label">平均温度</div></div>
<div class="stat-summary-item"><div class="stat-summary-value" id="stat-h-count">0</div><div class="stat-summary-label">数据点数</div></div>
</div>
<div class="chart-container"><canvas id="historyChart"></canvas></div>
</div>
</div>

<!-- API 页面 -->
<div class="page" id="page-api">
<div class="card">
<div class="card-header"><div><div class="card-title">API 文档</div><div class="card-subtitle">RESTful API 接口说明</div></div></div>
<div class="api-list">
<div class="api-item"><span class="method GET">GET</span><span class="path">/api/sensors</span><span class="desc">传感器列表</span></div>
<div class="api-item"><span class="method GET">GET</span><span class="path">/api/temperature/latest</span><span class="desc">最新读数</span></div>
<div class="api-item"><span class="method GET">GET</span><span class="path">/api/temperature/history</span><span class="desc">历史数据</span></div>
<div class="api-item"><span class="method GET">GET</span><span class="path">/api/alerts</span><span class="desc">告警列表</span></div>
<div class="api-item"><span class="method GET">GET</span><span class="path">/api/statistics</span><span class="desc">温度统计</span></div>
<div class="api-item"><span class="method GET">GET</span><span class="path">/api/statistics/overview</span><span class="desc">系统概览</span></div>
<div class="api-item"><span class="method POST">POST</span><span class="path">/api/auth/login</span><span class="desc">用户登录</span></div>
<div class="api-item"><span class="method POST">POST</span><span class="path">/api/temperature/batch</span><span class="desc">批量上传温度</span></div>
<div class="api-item"><span class="method POST">POST</span><span class="path">/api/alerts/upload</span><span class="desc">上传告警</span></div>
<div class="api-item"><span class="method POST">POST</span><span class="path">/api/ai/chat</span><span class="desc">AI 助手（需要 API Key）</span></div>
</div>
</div>
</div>
</div>

<!-- AI 悬浮球 -->
<div class="ai-bubble" id="ai-bubble" title="AI 温控助手">🤖</div>
<!-- AI 聊天面板 -->
<div class="chat-panel hidden" id="chat-panel">
<div class="chat-header"><span>AI 温控助手</span><button class="chat-close" onclick="toggleChat()">✕</button></div>
<div class="chat-messages" id="chat-messages">
<div class="chat-msg assistant">你好！我是 ThermoGuard 智能温控助手。<br><br>我可以帮你：<br>• 查看当前传感器温度<br>• 分析温度趋势<br>• 解释告警原因<br>• 提供温控建议<br><br>请先在设置中填入 DeepSeek API Key，然后开始对话。如需帮助，发送"帮助"。</div>
</div>
<div class="chat-input-box"><input type="text" id="chat-input" placeholder="输入消息..." onkeydown="if(event.key==='Enter')sendChat()"><button id="chat-send" onclick="sendChat()">发送</button></div>
</div>

<script>
// ===== 状态管理 =====
const state = { sensors: [], latestReadings: [], alerts: [], selectedSensor: null, currentScene: 'home' };
let authToken = localStorage.getItem('tg_token') || '';
let authUser = localStorage.getItem('tg_user') || '';
let isLoginMode = true;

// ===== 登录/注册 =====
function toggleAuth() {
    if (authToken) { localStorage.removeItem('tg_token'); localStorage.removeItem('tg_user'); authToken = ''; authUser = ''; updateUserBtn(); showToast('已退出登录'); return; }
    switchPage('login');
}
function switchAuthMode() { isLoginMode = !isLoginMode; document.getElementById('login-title').textContent = isLoginMode ? '登录 ThermoGuard' : '注册 ThermoGuard'; document.getElementById('login-submit').textContent = isLoginMode ? '登 录' : '注 册'; document.getElementById('login-msg').textContent = ''; }

async function doLogin() {
    const user = document.getElementById('login-user').value.trim();
    const pass = document.getElementById('login-pass').value.trim();
    const msgEl = document.getElementById('login-msg');
    if (!user || !pass) { msgEl.className = 'form-msg error'; msgEl.textContent = '请填写完整信息'; return; }
    msgEl.textContent = '处理中...';
    const endpoint = isLoginMode ? '/auth/login' : '/auth/register';
    const data = await apiFetch(endpoint, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: user, password: pass }) });
    if (data.code === 0 && data.token) {
        authToken = data.token; authUser = data.user?.username || user;
        localStorage.setItem('tg_token', authToken); localStorage.setItem('tg_user', authUser);
        msgEl.className = 'form-msg ok'; msgEl.textContent = (isLoginMode ? '登录成功' : '注册成功') + '，正在跳转...';
        setTimeout(async () => {
            switchPage('dashboard'); updateUserBtn();
            document.getElementById('weather-city').textContent = '北京'; document.getElementById('weather-desc').textContent = '多云 | 西北风 3级'; document.getElementById('weather-temp').textContent = '22°';
            await Promise.all([loadSensors(), loadLatestReadings(), loadAlerts()]);
            setInterval(() => { loadLatestReadings(); loadAlerts(); }, 5000);
            drawGauge(document.getElementById('gaugeCanvas'), null);
        }, 800);
    } else { msgEl.className = 'form-msg error'; msgEl.textContent = data.error || '操作失败'; }
}
function updateUserBtn() { document.getElementById('user-btn').textContent = authToken ? (authUser + ' | 退出') : '登录'; }

// ===== 页面导航 =====
function switchPage(name) {
    document.querySelectorAll('.nav-btn').forEach(b => { b.classList.remove('active'); if (b.dataset.page === name) b.classList.add('active'); });
    document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));
    const target = document.getElementById('page-' + name);
    if (target) target.classList.add('active');
    if (name === 'history') loadHistoryChart();
}
document.querySelectorAll('.nav-btn').forEach(btn => { btn.addEventListener('click', () => switchPage(btn.dataset.page)); });
document.querySelectorAll('.scene-btn').forEach(btn => { btn.addEventListener('click', () => { document.querySelectorAll('.scene-btn').forEach(b => b.classList.remove('active')); btn.classList.add('active'); state.currentScene = btn.dataset.scene; showToast('已切换到: ' + btn.textContent.trim()); }); });

// ===== API =====
async function apiFetch(endpoint, options = {}) {
    const headers = options.headers || {};
    if (authToken) headers['Authorization'] = 'Bearer ' + authToken;
    options.headers = headers;
    try { const res = await fetch('/api' + endpoint, options); return await res.json(); } catch (e) { return { code: -1, error: e.message }; }
}
function showToast(message) {
    const toast = document.createElement('div');
    toast.style.cssText = 'position:fixed;bottom:100px;right:20px;background:#00D4AA;color:#000;padding:12px 24px;border-radius:8px;font-weight:500;z-index:300;animation:fadeIn .3s';
    toast.textContent = message; document.body.appendChild(toast);
    setTimeout(() => { toast.style.transition = 'opacity .3s'; toast.style.opacity = '0'; setTimeout(() => toast.remove(), 300); }, 2000);
}
async function loadStats() {}

// ===== 传感器 =====
async function loadSensors() {
    const data = await apiFetch('/sensors');
    if (data.code === 0 && data.data) { state.sensors = data.data; if (!state.selectedSensor && state.sensors.length > 0) state.selectedSensor = state.sensors[0]; renderSensors(); updateSensorFilter(); }
}
async function loadLatestReadings() {
    const data = await apiFetch('/temperature/latest');
    if (data.code === 0 && data.data) { state.latestReadings = data.data; renderSensors(); updateGauge(); }
}
function renderSensors() {
    const scroll = document.getElementById('sensor-scroll'); const countEl = document.getElementById('sensor-count');
    if (state.sensors.length === 0) { scroll.innerHTML = '<div class="empty-state">暂无传感器</div>'; countEl.textContent = '0 个设备'; return; }
    countEl.textContent = state.sensors.length + ' 个设备';
    scroll.innerHTML = state.sensors.map(s => {
        const r = state.latestReadings.find(t => t.sensor_id === s.id);
        const temp = r ? r.temperature : '--'; const hum = r ? r.humidity : '--'; const bat = r ? Math.round(r.battery_level || 0) : '--';
        const isA = temp > s.high_threshold; const isC = temp > s.high_threshold + 5; const sc = r ? '' : 'offline';
        const tDisplay = typeof temp === 'number' ? temp.toFixed(1) : temp;
        const hDisplay = typeof hum === 'number' ? hum.toFixed(0) : hum;
        return '<div class="sensor-card ' + (isC ? 'critical' : isA ? 'alert' : '') + '" onclick="selectSensor(' + s.id + ')"><div class="sensor-header"><div class="sensor-name">' + s.sensor_name + '</div><div class="sensor-status"><div class="status-dot ' + sc + '"></div><span class="status-text">' + (r ? '在线' : '离线') + '</span></div></div><div class="sensor-temp ' + (isC ? 'critical' : isA ? 'alert' : '') + '">' + tDisplay + '°C</div><div class="sensor-stats"><div class="stat-item">湿度 <span>' + hDisplay + '%</span></div><div class="stat-item">电量 <span>' + bat + '%</span></div></div><canvas class="sparkline" id="sparkline-' + s.id + '"></canvas></div>';
    }).join('');
    state.sensors.forEach(s => { const c = document.getElementById('sparkline-' + s.id); if (c) drawSparkline(c); });
}
function selectSensor(id) { const s = state.sensors.find(x => x.id === id); if (s) { state.selectedSensor = s; updateGauge(); } }

// ===== 温度计 =====
function updateGauge() {
    const c = document.getElementById('gaugeCanvas'), te = document.getElementById('gauge-temp'), le = document.getElementById('gauge-label');
    if (!state.selectedSensor) return;
    const r = state.latestReadings.find(t => t.sensor_id === state.selectedSensor.id); const temp = r ? r.temperature : null;
    if (temp !== null) { te.textContent = temp.toFixed(1); le.textContent = state.selectedSensor.sensor_name; document.getElementById('last-update').textContent = '最后更新: ' + new Date(r.recorded_at).toLocaleTimeString(); }
    else { te.textContent = '--'; le.textContent = '无数据'; }
    drawGauge(c, temp);
}
function drawGauge(canvas, temp) {
    const ctx = canvas.getContext('2d'), dpr = window.devicePixelRatio || 1, rect = canvas.getBoundingClientRect();
    canvas.width = rect.width * dpr; canvas.height = rect.height * dpr; ctx.scale(dpr, dpr);
    const cx = rect.width / 2, cy = rect.height / 2, radius = Math.min(cx, cy) - 20;
    ctx.clearRect(0, 0, rect.width, rect.height);
    ctx.beginPath(); ctx.arc(cx, cy, radius, Math.PI * 0.8, Math.PI * 2.2); ctx.strokeStyle = '#1a1f2e'; ctx.lineWidth = 12; ctx.stroke();
    const gradient = ctx.createLinearGradient(0, cy + radius, 0, cy - radius);
    gradient.addColorStop(0, '#58A6FF'); gradient.addColorStop(0.5, '#00D4AA'); gradient.addColorStop(1, '#FF6B35');
    const sa = Math.PI * 0.8, ea = Math.PI * 2.2, ta = ea - sa;
    if (temp !== null && temp !== '--') { const nt = Math.max(-20, Math.min(80, temp)), p = (nt + 20) / 100, ca = sa + ta * p; ctx.beginPath(); ctx.arc(cx, cy, radius, sa, ca); ctx.strokeStyle = gradient; ctx.lineWidth = 12; ctx.lineCap = 'round'; ctx.stroke(); }
    for (let i = -20; i <= 80; i += 20) { const nt = (i + 20) / 100, a = sa + ta * nt; ctx.beginPath(); ctx.moveTo(cx + (radius - 18) * Math.cos(a), cy + (radius - 18) * Math.sin(a)); ctx.lineTo(cx + (radius - 10) * Math.cos(a), cy + (radius - 10) * Math.sin(a)); ctx.strokeStyle = '#30363D'; ctx.lineWidth = 2; ctx.stroke(); }
}
function drawSparkline(canvas) {
    const ctx = canvas.getContext('2d'), dpr = window.devicePixelRatio || 1, rect = canvas.getBoundingClientRect();
    canvas.width = rect.width * dpr; canvas.height = rect.height * dpr; ctx.scale(dpr, dpr);
    const data = Array(20).fill(0).map(() => 20 + Math.random() * 15), max = Math.max(...data), min = Math.min(...data), range = max - min || 1;
    ctx.clearRect(0, 0, rect.width, rect.height); ctx.beginPath();
    ctx.moveTo(0, rect.height - ((data[0] - min) / range) * rect.height * 0.8 - 5);
    for (let i = 1; i < data.length; i++) { const x = (i / (data.length - 1)) * rect.width, y = rect.height - ((data[i] - min) / range) * rect.height * 0.8 - 5; ctx.lineTo(x, y); }
    ctx.strokeStyle = '#00D4AA'; ctx.lineWidth = 1.5; ctx.stroke();
}

// ===== 告警 =====
async function loadAlerts(handled = '', level = '') {
    const p = new URLSearchParams(); if (handled !== '') p.append('handled', handled); if (level !== '') p.append('level', level);
    const data = await apiFetch('/alerts?' + p.toString());
    if (data.code === 0 && data.data) { state.alerts = data.data; renderAlerts('alert-list', data.data.slice(0, 20)); }
}
function renderAlerts(cid, alerts) {
    const c = document.getElementById(cid);
    if (!alerts || alerts.length === 0) { c.innerHTML = '<div class="empty-state">暂无告警</div>'; return; }
    c.innerHTML = alerts.map(a => {
        const lc = a.alert_level.toLowerCase(), lt = a.alert_level === 'WARNING' ? '预警' : a.alert_level === 'CRITICAL' ? '严重' : '紧急', ih = a.is_handled === 1;
        return '<div class="alert-item"><div class="alert-icon ' + lc + '">' + a.alert_level.charAt(0) + '</div><div class="alert-content"><div class="alert-title">' + (a.sensor_name || '未知传感器') + '</div><div class="alert-detail">当前温度: ' + (typeof a.current_temp === 'number' ? a.current_temp.toFixed(1) : a.current_temp) + '°C | 阈值: ' + a.threshold_temp + '°C | ' + a.alert_type + '</div></div><span class="alert-badge badge-' + (ih ? 'handled' : lc) + '">' + (ih ? '已处理' : lt) + '</span><div class="alert-time">' + new Date(a.created_at).toLocaleString() + '</div>' + (!ih ? '<button class="handle-btn" onclick="handleAlert(' + a.id + ')">处理</button>' : '') + '</div>';
    }).join('');
}
async function handleAlert(id) { await apiFetch('/alerts/' + id + '/handle', { method: 'PUT' }); loadAlerts(); }
async function handleAllAlerts() { await apiFetch('/alerts/handle-all', { method: 'PUT' }); loadAlerts(); }

// ===== 历史图表 =====
async function loadHistoryChart(range = 'today') {
    const sid = document.getElementById('filter-sensor').value, now = Date.now();
    let from; if (range === 'today') from = now - 86400000; else if (range === 'week') from = now - 604800000; else from = now - 2592000000;
    const p = new URLSearchParams(); p.append('from', from); p.append('to', now); if (sid) p.append('sensor_id', sid);
    const data = await apiFetch('/temperature/history?' + p.toString());
    if (data.code === 0 && data.data) { renderHistoryChart(data.data); updateHistoryStats(data.data); }
}
function updateHistoryStats(data) {
    if (!data || data.length === 0) return;
    const t = data.map(d => d.temperature), max = Math.max(...t), min = Math.min(...t), avg = t.reduce((a, b) => a + b, 0) / t.length;
    document.getElementById('stat-h-max').textContent = max.toFixed(1) + '°C'; document.getElementById('stat-h-min').textContent = min.toFixed(1) + '°C'; document.getElementById('stat-h-avg').textContent = avg.toFixed(1) + '°C'; document.getElementById('stat-h-count').textContent = data.length;
}
function renderHistoryChart(data) {
    const canvas = document.getElementById('historyChart'), ctx = canvas.getContext('2d'), dpr = window.devicePixelRatio || 1;
    const rect = canvas.parentElement.getBoundingClientRect(), w = rect.width, h = 300;
    canvas.width = w * dpr; canvas.height = h * dpr; ctx.scale(dpr, dpr); ctx.clearRect(0, 0, w, h);
    if (!data || data.length === 0) { ctx.fillStyle = '#8B949E'; ctx.font = '14px sans-serif'; ctx.textAlign = 'center'; ctx.fillText('暂无数据', w / 2, h / 2); return; }
    const sampled = [], step = Math.ceil(data.length / 300);
    for (let i = 0; i < data.length; i += step) sampled.push(data[i]);
    const temps = sampled.map(d => d.temperature), maxT = Math.max(...temps, 50), minT = Math.min(...temps, 0), rangeV = maxT - minT || 1;
    for (let i = 0; i <= 5; i++) { const y = 30 + (h - 60) * (i / 5); ctx.beginPath(); ctx.moveTo(50, y); ctx.lineTo(w - 20, y); ctx.strokeStyle = '#1a1f2e'; ctx.lineWidth = 1; ctx.stroke(); ctx.fillStyle = '#8B949E'; ctx.font = '11px sans-serif'; ctx.textAlign = 'right'; ctx.fillText((maxT - rangeV * i / 5).toFixed(0) + '°C', 40, y + 4); }
    ctx.beginPath(); ctx.moveTo(50, h - 30 - ((temps[0] - minT) / rangeV) * (h - 60));
    for (let i = 1; i < sampled.length; i++) ctx.lineTo(50 + ((w - 70) * i / (sampled.length - 1)), h - 30 - ((temps[i] - minT) / rangeV) * (h - 60));
    const grad = ctx.createLinearGradient(0, 0, 0, h); grad.addColorStop(0, 'rgba(0,212,170,0.3)'); grad.addColorStop(1, 'rgba(0,212,170,0)');
    ctx.lineTo(w - 20, h - 30); ctx.lineTo(50, h - 30); ctx.closePath(); ctx.fillStyle = grad; ctx.fill();
    ctx.beginPath(); ctx.moveTo(50, h - 30 - ((temps[0] - minT) / rangeV) * (h - 60));
    for (let i = 1; i < sampled.length; i++) ctx.lineTo(50 + ((w - 70) * i / (sampled.length - 1)), h - 30 - ((temps[i] - minT) / rangeV) * (h - 60));
    ctx.strokeStyle = '#00D4AA'; ctx.lineWidth = 2; ctx.stroke();
}
function updateSensorFilter() { const s = document.getElementById('filter-sensor'); s.innerHTML = '<option value="">全部传感器</option>' + state.sensors.map(x => '<option value="' + x.id + '">' + x.sensor_name + '</option>').join(''); }

// ===== AI 聊天 =====
let chatOpen = false;
function toggleChat() {
    chatOpen = !chatOpen;
    document.getElementById('chat-panel').classList.toggle('hidden', !chatOpen);
    document.getElementById('ai-bubble').style.transform = chatOpen ? 'rotate(360deg)' : '';
    if (chatOpen) document.getElementById('chat-input').focus();
}
document.getElementById('ai-bubble').addEventListener('click', toggleChat);

async function sendChat() {
    const input = document.getElementById('chat-input'), msg = input.value.trim();
    if (!msg) return;
    input.value = '';
    const msgsEl = document.getElementById('chat-messages');
    msgsEl.innerHTML += '<div class="chat-msg user">' + msg + '<div class="ts">' + new Date().toLocaleTimeString() + '</div></div>';
    msgsEl.scrollTop = msgsEl.scrollHeight;
    document.getElementById('chat-send').disabled = true;

    // 构建上下文：注入传感器数据
    let ctx = '你是 ThermoGuard 智能温控助手。当前传感器数据：';
    if (state.sensors.length > 0) {
        state.sensors.forEach(s => {
            const r = state.latestReadings.find(t => t.sensor_id === s.id);
            ctx += '\\n- ' + s.sensor_name + ': ' + (r ? r.temperature.toFixed(1) + '°C (湿度' + r.humidity.toFixed(0) + '%)' : '离线');
        });
    }
    ctx += '\\n活跃告警: ' + (state.alerts.filter(a => a.is_handled === 0).length || 0) + ' 条。';

    const msgs = [{ role: 'system', content: ctx + '\\n请用中文简洁回答，参考传感器数据给出温控建议。' }, { role: 'user', content: msg }];
    const apiKey = localStorage.getItem('tg_apikey') || '';

    const data = await apiFetch('/ai/chat', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ messages: msgs, apiKey: apiKey || undefined }) });
    document.getElementById('chat-send').disabled = false;

    let reply = '抱歉，AI 服务暂时不可用。';
    if (data.code === 0) { reply = data.reply; }
    else if (data.code === 4002) { reply = '请先设置 DeepSeek API Key。在浏览器控制台执行: localStorage.setItem("tg_apikey", "sk-xxx")'; }
    else if (data.error) { reply = '错误: ' + data.error; }

    msgsEl.innerHTML += '<div class="chat-msg assistant">' + reply.replace(/\\n/g, '<br>') + '<div class="ts">' + new Date().toLocaleTimeString() + '</div></div>';
    msgsEl.scrollTop = msgsEl.scrollHeight;
}

// ===== 事件绑定 =====
document.getElementById('filter-handled').addEventListener('change', () => loadAlerts(document.getElementById('filter-handled').value, document.getElementById('filter-level').value));
document.getElementById('filter-level').addEventListener('change', () => loadAlerts(document.getElementById('filter-handled').value, document.getElementById('filter-level').value));
document.getElementById('filter-sensor').addEventListener('change', () => { const t = document.querySelector('.chart-tab.active'); if (t) loadHistoryChart(t.dataset.range); });
document.querySelectorAll('.chart-tab').forEach(t => { t.addEventListener('click', () => { document.querySelectorAll('.chart-tab').forEach(x => x.classList.remove('active')); t.classList.add('active'); loadHistoryChart(t.dataset.range); }); });
document.getElementById('handle-all-btn').addEventListener('click', handleAllAlerts);

// ===== 天气城市切换 =====
const cityList = ['北京','上海','广州','深圳','成都','杭州','武汉','南京','重庆','西安','天津','苏州','拉萨','乌鲁木齐','哈尔滨','昆明','厦门','青岛','大连','长沙'];
const weatherConditions = ['晴','多云','阴','小雨','阵雨','西北风','东南风','东北风','西南风'];
async function applyCity(city) {
    document.getElementById('weather-city').textContent = city;
    document.getElementById('weather-temp').textContent = '--°';
    document.getElementById('weather-desc').textContent = '查询中...';
    try {
        const resp = await fetch('/api/weather?city=' + encodeURIComponent(city));
        const data = await resp.json();
        if (data.code === 0 && data.data) {
            const w = data.data;
            if (w.error) {
                document.getElementById('weather-temp').textContent = '--°';
                document.getElementById('weather-desc').textContent = w.error;
                showToast(w.error);
            } else {
                document.getElementById('weather-city').textContent = w.city;
                document.getElementById('weather-temp').textContent = (w.temperature != null ? w.temperature : '--') + '°';
                var desc = w.condition;
                if (w.windSpeed != null) desc += ' | ' + w.windSpeed + ' km/h';
                document.getElementById('weather-desc').textContent = desc;
                showToast('已切换到: ' + w.city);
            }
        }
    } catch (e) {
        document.getElementById('weather-desc').textContent = '网络错误';
    }
}
function showCityDialog() {
    const overlay = document.createElement('div');
    overlay.style.cssText = 'position:fixed;inset:0;background:rgba(0,0,0,0.6);z-index:400;display:flex;align-items:center;justify-content:center';
    overlay.onclick = function(e) { if (e.target === overlay) overlay.remove(); };

    let chips = '';
    cityList.forEach(c => { chips += '<span class="city-chip" data-city="' + c + '" style="display:inline-block;padding:8px 14px;margin:4px;background:' + (document.getElementById('weather-city').textContent === c ? 'rgba(0,212,170,0.2)' : 'var(--dark-surface)') + ';border:1px solid var(--border);border-radius:6px;cursor:pointer;font-size:14px;color:var(--primary-text);transition:all .2s">' + c + '</span>'; });

    const box = document.createElement('div');
    box.style.cssText = 'background:var(--dark-surface);border:1px solid var(--border);border-radius:16px;padding:24px;max-width:420px;width:90%';
    box.innerHTML = '<div style="color:var(--cyber-teal);font-size:18px;font-weight:500;margin-bottom:16px">查询城市天气</div><div style="margin-bottom:12px;display:flex;gap:8px"><input id="city-search-input" type="text" placeholder="输入任意城市名，如：北京、拉萨、纽约..." style="flex:1;padding:10px 14px;background:#0D1117;border:1px solid var(--border);border-radius:8px;color:var(--primary-text);font-size:14px;outline:none"><button style="background:var(--cyber-teal);color:#000;border:none;padding:10px 16px;border-radius:8px;font-weight:600;cursor:pointer;font-size:13px" id="city-search-btn">查询</button></div><div style="color:var(--secondary-text);font-size:11px;margin-bottom:12px">支持全球任意城市，输入城市名后按回车或点击查询</div><div style="color:var(--secondary-text);font-size:12px;margin-bottom:8px">热门城市（点击快速选择）:</div><div style="margin-bottom:12px;line-height:2">' + chips + '</div><div style="text-align:right"><button style="background:var(--border);color:var(--primary-text);border:none;padding:8px 20px;border-radius:6px;cursor:pointer;font-size:13px" id="city-cancel-btn">取消</button></div>';
    // 事件委托：城市芯片点击、查询按钮、取消按钮
    box.addEventListener('click', function(e) {
        const chip = e.target.closest('.city-chip');
        if (chip) { applyCity(chip.dataset.city); overlay.remove(); return; }
        if (e.target.id === 'city-search-btn') { var v = document.getElementById('city-search-input').value.trim(); if (v) { applyCity(v); overlay.remove(); } return; }
        if (e.target.id === 'city-cancel-btn') { overlay.remove(); return; }
    });
    // 回车键搜索
    box.addEventListener('keydown', function(e) {
        if (e.key === 'Enter' && e.target.id === 'city-search-input') { e.preventDefault(); var v = e.target.value.trim(); if (v) { applyCity(v); overlay.remove(); } }
    });
    overlay.appendChild(box);
    document.body.appendChild(overlay);
    setTimeout(function() { var inp = document.getElementById('city-search-input'); if (inp) inp.focus(); }, 100);
}

// ===== 初始化 =====
async function init() {
    updateUserBtn();
    if (authToken) {
        // 已登录，直接进入仪表盘
        switchPage('dashboard');
        document.getElementById('weather-city').textContent = '北京'; document.getElementById('weather-desc').textContent = '多云 | 西北风 3级'; document.getElementById('weather-temp').textContent = '22°';
        await Promise.all([loadSensors(), loadLatestReadings(), loadAlerts()]);
        setInterval(() => { loadLatestReadings(); loadAlerts(); }, 5000);
        drawGauge(document.getElementById('gaugeCanvas'), null);
    }
    // 未登录则停留在登录页
}
init();
</script>
</body>
</html>`);
});

// ===================== 启动 =====================

initDb().then(() => {
    app.listen(PORT, () => {
        console.log(`\n╔══════════════════════════════════════════╗`);
        console.log(`║  ThermoGuard 服务端 v2.0 已启动           ║`);
        console.log(`║  URL:  http://localhost:${PORT}              ║`);
        console.log(`║  API:  http://localhost:${PORT}/api/         ║`);
        console.log(`║  Web:  http://localhost:${PORT}              ║`);
        console.log(`╚══════════════════════════════════════════╝`);
        console.log(`\n端点清单:`);
        console.log(`  用户: POST /api/auth/register | POST /api/auth/login`);
        console.log(`  传感器: GET/POST /api/sensors | PUT/DELETE /api/sensors/:id`);
        console.log(`  温度: POST /api/temperature/batch | GET /api/temperature/history`);
        console.log(`  告警: GET/PUT /api/alerts | GET /api/statistics`);
        console.log(`  天气: GET /api/weather?city=Xxx`);
        startDataGenerator();
    });
});

// ===================== 服务端模拟数据生成器 =====================
// 持续生成传感器数据，使 Web 控制台总有实时数据展示
// 当 Android 端 SyncManager 运行时，其上传的数据会与服务端数据共存

function startDataGenerator() {
    // 延迟 2 秒等 global.adminUserId 就绪
    setTimeout(() => {
        const uid = global.adminUserId || 1;
        runDataGenerator(uid);
    }, 2000);
}

function runDataGenerator(uid) {
    const sensorBases = [
        { name: '客厅', base: 26, amp: 3.0, period: 180 },
        { name: '卧室', base: 24, amp: 2.0, period: 240 },
        { name: '厨房', base: 30, amp: 6.0, period: 120 },
        { name: '仓库', base: 20, amp: 1.5, period: 300 }
    ];

    const walks = {};
    let timeSec = 0;

    setInterval(async () => {
        timeSec += 5;
        try {
            const [sensors] = await pool.query('SELECT * FROM sensor_config WHERE is_active = 1 AND user_id = ?', [uid]);

            for (const s of sensors) {
                const cfg = sensorBases.find(b => b.name === s.sensor_name) || { base: 25, amp: 2, period: 200 };
                if (!walks[s.id]) walks[s.id] = 0;

                const cycle = cfg.amp * Math.sin(timeSec * 2 * Math.PI / cfg.period);
                walks[s.id] += (Math.random() - 0.5) * Math.min(0.2, walks[s.id] > 2 ? 0.1 : 1);
                walks[s.id] = Math.max(-2, Math.min(2, walks[s.id]));
                const noise = (Math.random() - 0.5) * 0.3;

                let temp = cfg.base + cycle + walks[s.id] + noise;

                // 厨房偶尔高温
                if (s.sensor_name === '厨房' && Math.random() < 0.05) {
                    temp += 3 + Math.random() * 8;
                }
                temp = Math.round(Math.max(-20, Math.min(80, temp)) * 10) / 10;

                const humidity = Math.round(Math.max(10, Math.min(90, 45 + (Math.random() - 0.5) * 10)));
                const battery = Math.round(Math.max(5, 100 - Math.random() * 0.5));
                const signal = -45 + Math.floor(Math.random() * 20);

                const now = Date.now();
                await pool.query(
                    'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
                    [s.id, uid, temp, humidity, battery, signal, now]
                );

                // 告警检测
                if (temp > s.high_threshold) {
                    // 5 分钟内去重
                    const [recent] = await pool.query(
                        'SELECT id FROM alert_log WHERE sensor_id = ? AND user_id = ? AND created_at > ? AND is_handled = 0',
                        [s.id, uid, now - 5 * 60 * 1000]
                    );
                    if (recent.length === 0) {
                        const level = temp > s.high_threshold + 10 ? 'EMERGENCY' :
                                     temp > s.high_threshold + 5 ? 'CRITICAL' : 'WARNING';
                        const type = temp > s.high_threshold + 10 ? '严重超温' :
                                    temp > s.high_threshold + 5 ? '高温告警' : '温度预警';
                        await pool.query(
                            'INSERT INTO alert_log (sensor_id, user_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?,?,?,?,?,?,?)',
                            [s.id, uid, level, type, temp, s.high_threshold, now]
                        );
                    }
                }

                // 每 10 分钟清理旧数据，保留最近 24 小时
                if (Math.random() < 0.01) {
                    const cutoff = now - 24 * 60 * 60 * 1000;
                    await pool.query('DELETE FROM temperature_log WHERE recorded_at < ?', [cutoff]);
                }
            }
        } catch (e) {
            // 静默处理错误，避免刷屏
        }
    }, 5000);

    console.log('  模拟数据生成器已启动 (每 5 秒)');
}
