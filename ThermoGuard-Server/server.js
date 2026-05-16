const express = require('express');
const cors = require('cors');
const initSqlJs = require('sql.js');

const app = express();
app.use(cors());
app.use(express.json());

let db;

// ---------- 数据库初始化 ----------
async function initDb() {
    const SQL = await initSqlJs();
    db = new SQL.Database();

    db.run(`CREATE TABLE IF NOT EXISTS sensor_config (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        sensor_name TEXT NOT NULL,
        location TEXT,
        high_threshold REAL DEFAULT 35.0,
        low_threshold REAL DEFAULT 5.0,
        is_active INTEGER DEFAULT 1
    )`);

    db.run(`CREATE TABLE IF NOT EXISTS temperature_log (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        sensor_id INTEGER NOT NULL,
        temperature REAL NOT NULL,
        humidity REAL,
        battery_level REAL,
        signal_strength INTEGER,
        recorded_at INTEGER NOT NULL
    )`);

    db.run(`CREATE TABLE IF NOT EXISTS alert_log (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        sensor_id INTEGER NOT NULL,
        alert_level TEXT NOT NULL,
        alert_type TEXT NOT NULL,
        current_temp REAL NOT NULL,
        threshold_temp REAL NOT NULL,
        is_handled INTEGER DEFAULT 0,
        created_at INTEGER NOT NULL
    )`);

    // Insert demo sensors if empty
    const cnt = db.exec("SELECT COUNT(*) as c FROM sensor_config");
    if (cnt.length === 0 || cnt[0].values[0][0] === 0) {
        const sensors = [
            ['客厅', '客厅', 35.0, 5.0],
            ['卧室', '卧室', 35.0, 5.0],
            ['厨房', '厨房', 35.0, 5.0],
            ['仓库', '仓库', 35.0, 5.0]
        ];
        for (const s of sensors) {
            db.run("INSERT INTO sensor_config (sensor_name, location, high_threshold, low_threshold) VALUES (?,?,?,?)", s);
        }
    }
    console.log('SQLite 数据库就绪');
}

// ---------- 查询辅助 ----------
function queryAll(sql, params = []) {
    const stmt = db.prepare(sql);
    if (params.length > 0) stmt.bind(params);
    const rows = [];
    while (stmt.step()) rows.push(stmt.getAsObject());
    stmt.free();
    return rows;
}

function queryOne(sql, params = []) {
    const rows = queryAll(sql, params);
    return rows.length > 0 ? rows[0] : null;
}

// ===================== REST API =====================

// 健康检查
app.get('/api/health', (req, res) => {
    res.json({ status: 'ok', time: new Date().toISOString() });
});

// ---------- 传感器 ----------
app.get('/api/sensors', (req, res) => {
    res.json(queryAll("SELECT * FROM sensor_config WHERE is_active = 1"));
});

app.put('/api/sensors/:id/threshold', (req, res) => {
    const { high, low } = req.body;
    db.run("UPDATE sensor_config SET high_threshold=?, low_threshold=? WHERE id=?",
        [high || 35, low || 5, req.params.id]);
    res.json({ success: true });
});

// ---------- 上传温度数据（手机 → 服务端）----------
app.post('/api/temperature/upload', (req, res) => {
    const { sensor_id, temperature, humidity, battery, signal, timestamp } = req.body;
    db.run(
        "INSERT INTO temperature_log (sensor_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?)",
        [sensor_id, temperature, humidity || null, battery || null, signal || null, timestamp || Date.now()]
    );
    res.json({ success: true });
});

// 批量上传
app.post('/api/temperature/batch', (req, res) => {
    const { readings } = req.body; // [{sensor_id, temperature, ...}, ...]
    if (!readings || !Array.isArray(readings)) return res.status(400).json({ error: 'invalid' });
    const stmt = db.prepare(
        "INSERT INTO temperature_log (sensor_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?)"
    );
    for (const r of readings) {
        stmt.run([r.sensor_id, r.temperature, r.humidity || null, r.battery || null, r.signal || null, r.timestamp || Date.now()]);
    }
    stmt.free();
    res.json({ success: true, count: readings.length });
});

// ---------- 拉取历史数据（手机从服务端同步）----------
app.get('/api/temperature/history', (req, res) => {
    const { sensor_id, from, to, limit } = req.query;
    let sql = "SELECT * FROM temperature_log WHERE 1=1";
    const params = [];
    if (sensor_id) { sql += " AND sensor_id=?"; params.push(sensor_id); }
    if (from) { sql += " AND recorded_at>=?"; params.push(parseInt(from)); }
    if (to) { sql += " AND recorded_at<=?"; params.push(parseInt(to)); }
    sql += " ORDER BY recorded_at DESC";
    if (limit) { sql += " LIMIT ?"; params.push(parseInt(limit)); }
    res.json(queryAll(sql, params));
});

// ---------- 告警 ----------
app.post('/api/alerts/upload', (req, res) => {
    const { sensor_id, level, type, current_temp, threshold_temp, timestamp } = req.body;
    db.run(
        "INSERT INTO alert_log (sensor_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?,?,?,?,?,?)",
        [sensor_id, level, type, current_temp, threshold_temp, timestamp || Date.now()]
    );
    res.json({ success: true });
});

app.get('/api/alerts', (req, res) => {
    const { handled } = req.query;
    let sql = "SELECT * FROM alert_log";
    if (handled === '0') sql += " WHERE is_handled=0";
    if (handled === '1') sql += " WHERE is_handled=1";
    sql += " ORDER BY created_at DESC LIMIT 100";
    res.json(queryAll(sql));
});

// ---------- 启动 ----------
const PORT = 3000;
initDb().then(() => {
    // 根路径首页
    app.get('/', (req, res) => {
        res.send(`<!DOCTYPE html><html><head><meta charset="utf-8"><title>ThermoGuard 服务端</title>
<style>body{font-family:sans-serif;display:flex;justify-content:center;align-items:center;min-height:100vh;
margin:0;background:#0D1117;color:#E6EDF3} h1{color:#00D4AA} a{color:#58A6FF} code{background:#161B22;padding:2px 8px;border-radius:4px}
</style></head><body><div><h1>ThermoGuard 服务端已运行</h1>
<p>API 端点:</p><ul>
<li><code>GET /api/health</code> — 健康检查</li>
<li><code>GET /api/sensors</code> — 传感器列表</li>
<li><code>POST /api/temperature/batch</code> — 批量上传温度</li>
<li><code>GET /api/temperature/history</code> — 拉取历史数据</li>
<li><code>POST /api/alerts/upload</code> — 上传告警</li>
<li><code>GET /api/alerts</code> — 查询告警</li></ul>
<p>访问 <a href="/api/sensors">/api/sensors</a> 测试</p></div></body></html>`);
    });

    app.listen(PORT, () => {
        console.log(`\nThermoGuard 服务端已启动: http://localhost:${PORT}`);
        console.log('API 端点:');
        console.log('  GET  /api/sensors           - 获取传感器列表');
        console.log('  POST /api/temperature/batch - 批量上传温度');
        console.log('  GET  /api/temperature/history - 拉取历史数据');
        console.log('  POST /api/alerts/upload     - 上传告警');
        console.log('  GET  /api/alerts            - 查询告警');
    });
});
