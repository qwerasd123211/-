// ThermoGuard 服务端 — SQLite 版本（零配置，无需安装 MySQL）
const express = require('express');
const cors = require('cors');
const initSqlJs = require('sql.js');
const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');
const rateLimit = require('express-rate-limit');
const morgan = require('morgan');
const fs = require('fs');
const path = require('path');
require('dotenv').config();

const app = express();
const JWT_SECRET = process.env.JWT_SECRET || 'thermoguard_secret_key_2026';
const PORT = process.env.PORT || 3000;
const DB_FILE = process.env.DB_FILE || './thermoguard.db';

app.set('trust proxy', 1);
app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use(morgan('short'));
app.use(express.static(path.join(__dirname, 'public')));

const limiter = rateLimit({ windowMs: 60000, max: 60, message: { error: '请求过于频繁' } });
app.use('/api/', limiter);

// ========== SQLite 数据库封装（模仿 mysql2 的 pool.query 接口） ==========
let db;

function saveDb() {
    const data = db.export();
    fs.writeFileSync(DB_FILE, Buffer.from(data));
}

function query(sql, params = []) {
    try {
        const upper = sql.trim().toUpperCase();
        if (upper.startsWith('SELECT') || upper.startsWith('WITH')) {
            const stmt = db.prepare(sql);
            if (params.length > 0) stmt.bind(params);
            const rows = [];
            while (stmt.step()) rows.push(stmt.getAsObject());
            stmt.free();
            return [rows];
        }
        db.run(sql, params);
        saveDb();
        const idResult = db.exec("SELECT last_insert_rowid() as id");
        const insertId = idResult.length > 0 ? idResult[0].values[0][0] : 0;
        const affectedRows = db.getRowsModified();
        return [{ insertId, affectedRows }];
    } catch (e) {
        console.error('SQL错误:', e.message, 'SQL:', sql.substring(0, 80));
        throw e;
    }
}

const pool = {
    query,
    getConnection: async () => ({
        query,
        beginTransaction: async () => {},
        commit: async () => {},
        rollback: async () => {},
        release: () => {}
    })
};

// ========== 鉴权中间件 ==========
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

// ========== 数据库初始化 ==========
async function initDb() {
    const SQL = await initSqlJs();
    if (fs.existsSync(DB_FILE)) {
        const buffer = fs.readFileSync(DB_FILE);
        db = new SQL.Database(buffer);
    } else {
        db = new SQL.Database();
    }

    // SQLite 建表（语法适配）
    db.run(`CREATE TABLE IF NOT EXISTS users (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        username TEXT UNIQUE NOT NULL,
        password_hash TEXT NOT NULL,
        role TEXT DEFAULT 'user',
        created_at INTEGER NOT NULL
    )`);

    db.run(`CREATE TABLE IF NOT EXISTS sensor_config (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        user_id INTEGER NOT NULL DEFAULT 0,
        sensor_name TEXT NOT NULL,
        location TEXT,
        device_mac TEXT,
        high_threshold REAL DEFAULT 35.0,
        low_threshold REAL DEFAULT 5.0,
        is_active INTEGER DEFAULT 1,
        created_at INTEGER NOT NULL DEFAULT 0
    )`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_sensor_user ON sensor_config (user_id)`);

    db.run(`CREATE TABLE IF NOT EXISTS temperature_log (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        sensor_id INTEGER NOT NULL,
        user_id INTEGER NOT NULL DEFAULT 0,
        temperature REAL NOT NULL,
        humidity REAL,
        battery_level REAL,
        signal_strength INTEGER,
        recorded_at INTEGER NOT NULL
    )`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_temp_sensor ON temperature_log (sensor_id, recorded_at)`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_temp_user ON temperature_log (user_id, recorded_at)`);

    db.run(`CREATE TABLE IF NOT EXISTS alert_log (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        sensor_id INTEGER NOT NULL,
        user_id INTEGER NOT NULL DEFAULT 0,
        alert_level TEXT NOT NULL,
        alert_type TEXT NOT NULL,
        current_temp REAL NOT NULL,
        threshold_temp REAL NOT NULL,
        is_handled INTEGER DEFAULT 0,
        handled_at INTEGER,
        handled_by TEXT,
        created_at INTEGER NOT NULL
    )`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_alert_user ON alert_log (user_id, created_at)`);

    db.run(`CREATE TABLE IF NOT EXISTS scenario_config (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        scenario_name TEXT NOT NULL,
        display_name TEXT NOT NULL,
        high_threshold REAL DEFAULT 35.0,
        low_threshold REAL DEFAULT 5.0,
        is_active INTEGER DEFAULT 1,
        created_at INTEGER NOT NULL
    )`);

    db.run(`CREATE TABLE IF NOT EXISTS shared_group (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        group_name TEXT NOT NULL,
        invite_code TEXT NOT NULL UNIQUE,
        created_by INTEGER NOT NULL,
        created_at INTEGER NOT NULL
    )`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_invite ON shared_group (invite_code)`);

    db.run(`CREATE TABLE IF NOT EXISTS group_member (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        group_id INTEGER NOT NULL,
        user_id INTEGER NOT NULL,
        role TEXT DEFAULT 'member',
        joined_at INTEGER NOT NULL,
        UNIQUE(group_id, user_id)
    )`);
    db.run(`CREATE INDEX IF NOT EXISTS idx_user_group ON group_member (user_id)`);

    db.run(`CREATE TABLE IF NOT EXISTS sync_record (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        user_id INTEGER NOT NULL,
        device_id TEXT NOT NULL DEFAULT 'default',
        last_sync_at INTEGER NOT NULL DEFAULT 0,
        last_push_at INTEGER NOT NULL DEFAULT 0,
        UNIQUE(user_id, device_id)
    )`);

    saveDb();

    // 默认管理员
    const [adminRows] = query("SELECT id FROM users WHERE username='admin'");
    if (adminRows.length === 0) {
        const hash = bcrypt.hashSync('admin123', 10);
        query("INSERT INTO users (username, password_hash, role, created_at) VALUES (?,?,?,?)",
            ['admin', hash, 'admin', Date.now()]);
        console.log('默认管理员已创建: admin / admin123');
    }
    const [[adminUser]] = query("SELECT id FROM users WHERE username='admin'");

    // admin 默认传感器
    const [cnt] = query('SELECT COUNT(*) as c FROM sensor_config WHERE user_id=?', [adminUser.id]);
    if (cnt[0].c === 0) {
        const sensors = [
            ['客厅', '客厅', 35.0, 5.0],
            ['卧室', '卧室', 35.0, 5.0],
            ['厨房', '厨房', 35.0, 5.0],
            ['仓库', '仓库', 35.0, 5.0]
        ];
        for (const s of sensors) {
            query('INSERT INTO sensor_config (user_id, sensor_name, location, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?,?)',
                [adminUser.id, ...s, Date.now()]);
        }
        console.log('默认传感器已创建（admin 账号）');
    }

    // 默认场景
    const [scnt] = query('SELECT COUNT(*) as c FROM scenario_config');
    if (scnt[0].c === 0) {
        const scenarios = [
            ['home',  '回家', 35.0,   5.0],
            ['away',  '离家', 40.0, -10.0],
            ['sleep', '睡眠', 28.0,  10.0],
            ['eco',   '节能', 38.0,   2.0]
        ];
        for (const s of scenarios) {
            query('INSERT INTO scenario_config (scenario_name, display_name, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?)',
                [...s, Date.now()]);
        }
    }

    saveDb();
    global.adminUserId = adminUser.id;
    console.log('SQLite 数据库就绪 (文件: ' + DB_FILE + ')');
}

// 健康检查（无需认证，用于测试连通性）
app.get('/api/ping', (req, res) => {
    res.json({ code: 0, message: 'pong', time: Date.now() });
});

// ========== 用户系统 ==========
app.post('/api/auth/register', async (req, res) => {
    const { username, password } = req.body;
    if (!username || !password || password.length < 4) {
        return res.status(400).json({ code: 4001, error: '用户名和密码（≥4位）为必填' });
    }
    try {
        const [existing] = query('SELECT id FROM users WHERE username=?', [username]);
        if (existing.length > 0) {
            return res.status(409).json({ code: 4009, error: '用户名已存在' });
        }
        const hash = bcrypt.hashSync(password, 10);
        query('INSERT INTO users (username, password_hash, created_at) VALUES (?,?,?)',
            [username, hash, Date.now()]);
        const [newUser] = query('SELECT id FROM users WHERE username=?', [username]);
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
        const [users] = query('SELECT * FROM users WHERE username=?', [username]);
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
        const [users] = query('SELECT * FROM users WHERE username=?', [req.user.username]);
        if (!bcrypt.compareSync(oldPassword, users[0].password_hash)) {
            return res.status(403).json({ code: 4003, error: '原密码错误' });
        }
        const hash = bcrypt.hashSync(newPassword, 10);
        query('UPDATE users SET password_hash=? WHERE username=?', [hash, req.user.username]);
        res.json({ code: 0, message: '密码已修改' });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.get('/api/auth/me', authRequired, (req, res) => {
    res.json({ username: req.user.username, role: req.user.role });
});

// ========== 传感器管理 ==========
app.get('/api/sensors', authRequired, async (req, res) => {
    const [rows] = query('SELECT * FROM sensor_config WHERE user_id=? ORDER BY id', [req.user.id]);
    // SQLite stores booleans as 0/1, ensure isActive is set
    rows.forEach(r => { r.is_active = r.is_active || 0; });
    res.json({ code: 0, data: rows });
});

app.post('/api/sensors', authRequired, async (req, res) => {
    const { sensor_name, location, device_mac, high_threshold, low_threshold } = req.body;
    if (!sensor_name) return res.status(400).json({ code: 4001, error: '传感器名称为必填' });
    const [result] = query(
        'INSERT INTO sensor_config (user_id, sensor_name, location, device_mac, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?,?,?)',
        [req.user.id, sensor_name, location || null, device_mac || null, high_threshold || 35, low_threshold || 5, Date.now()]
    );
    res.json({ code: 0, id: result.insertId });
});

app.put('/api/sensors/:id', authRequired, async (req, res) => {
    const { sensor_name, location, high_threshold, low_threshold, is_active } = req.body;
    const [existing] = query('SELECT * FROM sensor_config WHERE id=? AND user_id=?', [req.params.id, req.user.id]);
    if (existing.length === 0) return res.status(404).json({ code: 4004, error: '传感器不存在' });
    query(
        'UPDATE sensor_config SET sensor_name=COALESCE(?,sensor_name), location=COALESCE(?,location), high_threshold=COALESCE(?,high_threshold), low_threshold=COALESCE(?,low_threshold), is_active=COALESCE(?,is_active) WHERE id=? AND user_id=?',
        [sensor_name || null, location || null, high_threshold || null, low_threshold || null, is_active !== undefined ? (is_active ? 1 : 0) : null, req.params.id, req.user.id]
    );
    res.json({ code: 0 });
});

app.delete('/api/sensors/:id', authRequired, async (req, res) => {
    query('DELETE FROM sensor_config WHERE id=? AND user_id=?', [req.params.id, req.user.id]);
    res.json({ code: 0 });
});

// ========== 温度数据 ==========
app.post('/api/temperature/upload', authRequired, async (req, res) => {
    const { sensor_id, temperature, humidity, battery, signal, timestamp } = req.body;
    if (!sensor_id || temperature === undefined) return res.status(400).json({ code: 4001, error: 'sensor_id 和 temperature 为必填' });
    query(
        'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
        [sensor_id, req.user.id, temperature, humidity || null, battery || null, signal || null, timestamp || Date.now()]
    );
    res.json({ code: 0 });
});

app.post('/api/temperature/batch', authRequired, async (req, res) => {
    const { readings } = req.body;
    if (!readings || !Array.isArray(readings) || readings.length === 0) {
        return res.status(400).json({ code: 4001, error: 'readings 数组为必填' });
    }
    try {
        for (const r of readings) {
            query(
                'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
                [r.sensor_id, req.user.id, r.temperature, r.humidity || null, r.battery || null, r.signal || null, r.timestamp || Date.now()]
            );
        }
        res.json({ code: 0, count: readings.length });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.get('/api/temperature/latest', authRequired, async (req, res) => {
    const [rows] = query(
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
    const [rows] = query(sql, params);
    res.json({ code: 0, data: rows, count: rows.length });
});

// ========== 场景 ==========
app.get('/api/scenarios', authRequired, async (req, res) => {
    try {
        const [rows] = query('SELECT * FROM scenario_config ORDER BY id');
        res.json({ code: 0, data: rows });
    } catch (e) {
        res.status(500).json({ code: 5000, error: e.message });
    }
});

app.put('/api/scenarios/:id', authRequired, async (req, res) => {
    const { high_threshold, low_threshold } = req.body;
    try {
        query(
            'UPDATE scenario_config SET high_threshold = COALESCE(?, high_threshold), low_threshold = COALESCE(?, low_threshold) WHERE id = ?',
            [high_threshold, low_threshold, req.params.id]
        );
        res.json({ code: 0 });
    } catch (e) {
        res.status(500).json({ code: 5000, error: e.message });
    }
});

// ========== 统计 ==========
app.get('/api/statistics', authRequired, async (req, res) => {
    const { sensor_id, from, to } = req.query;
    let filter = ' AND user_id=?';
    let filterSensor = '';
    const params = [req.user.id];
    if (from) { filter += ' AND recorded_at>=?'; params.push(parseInt(from)); }
    if (to) { filter += ' AND recorded_at<=?'; params.push(parseInt(to)); }
    if (sensor_id) { filterSensor = ' AND sensor_id=?'; params.push(parseInt(sensor_id)); }

    const [[maxRow]] = query(`SELECT MAX(temperature) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[minRow]] = query(`SELECT MIN(temperature) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[avgRow]] = query(`SELECT AVG(temperature) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[countRow]] = query(`SELECT COUNT(*) as v FROM temperature_log WHERE 1=1${filterSensor}${filter}`, params);
    const [[sensorCount]] = query('SELECT COUNT(*) as v FROM sensor_config WHERE is_active=1 AND user_id=?', [req.user.id]);

    res.json({
        code: 0,
        data: {
            max: maxRow?.v, min: minRow?.v,
            avg: avgRow?.v ? Math.round(avgRow.v * 100) / 100 : null,
            totalRecords: countRow?.v, activeSensors: sensorCount?.v
        }
    });
});

app.get('/api/statistics/overview', authRequired, async (req, res) => {
    const [[alerts]] = query('SELECT COUNT(*) as c FROM alert_log WHERE is_handled=0 AND user_id=?', [req.user.id]);
    const [[todayMax]] = query(
        "SELECT MAX(temperature) as v FROM temperature_log WHERE recorded_at >= ? AND user_id=?",
        [Date.now() - 86400000, req.user.id]
    );
    const [sensors] = query('SELECT * FROM sensor_config WHERE is_active=1 AND user_id=?', [req.user.id]);
    res.json({ code: 0, data: { activeAlerts: alerts.c, todayMaxTemp: todayMax?.v, sensorCount: sensors.length, sensors } });
});

// ========== 告警 ==========
app.post('/api/alerts/upload', authRequired, async (req, res) => {
    const { sensor_id, level, type, current_temp, threshold_temp, timestamp } = req.body;
    if (!sensor_id || !level || !type) return res.status(400).json({ code: 4001, error: 'sensor_id/level/type 为必填' });
    query(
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
    const [rows] = query(sql, params);
    res.json({ code: 0, data: rows, count: rows.length });
});

app.put('/api/alerts/:id/handle', authRequired, async (req, res) => {
    query('UPDATE alert_log SET is_handled=1, handled_at=?, handled_by=? WHERE id=?',
        [Date.now(), req.user.username, req.params.id]);
    res.json({ code: 0 });
});

app.put('/api/alerts/handle-all', authRequired, async (req, res) => {
    const [result] = query('UPDATE alert_log SET is_handled=1, handled_at=?, handled_by=? WHERE is_handled=0',
        [Date.now(), req.user.username]);
    res.json({ code: 0, affected: result.affectedRows });
});

// ========== 共享用户组 ==========
function generateInviteCode() {
    const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    let code = '';
    for (let i = 0; i < 6; i++) code += chars.charAt(Math.floor(Math.random() * chars.length));
    return code;
}

function getGroupMemberIds(userId) {
    const [rows] = query(
        `SELECT DISTINCT gm2.user_id FROM group_member gm1
         JOIN group_member gm2 ON gm1.group_id = gm2.group_id
         WHERE gm1.user_id = ?`, [userId]
    );
    return rows.map(r => r.user_id);
}

app.post('/api/groups', authRequired, async (req, res) => {
    try {
        const { group_name } = req.body;
        if (!group_name) return res.status(400).json({ code: 4001, error: '组名称为必填' });
        const inviteCode = generateInviteCode();
        const [result] = query(
            'INSERT INTO shared_group (group_name, invite_code, created_by, created_at) VALUES (?,?,?,?)',
            [group_name, inviteCode, req.user.id, Date.now()]
        );
        query('INSERT INTO group_member (group_id, user_id, role, joined_at) VALUES (?,?,?,?)',
            [result.insertId, req.user.id, 'owner', Date.now()]);
        res.json({ code: 0, group_id: result.insertId, invite_code: inviteCode });
    } catch (e) {
        if (e.message.includes('UNIQUE')) {
            res.status(409).json({ code: 4009, error: '创建失败，请重试' });
        } else {
            res.status(500).json({ code: 5002, error: e.message });
        }
    }
});

app.post('/api/groups/join', authRequired, async (req, res) => {
    const { invite_code } = req.body;
    if (!invite_code) return res.status(400).json({ code: 4001, error: '邀请码为必填' });
    const [groups] = query('SELECT * FROM shared_group WHERE invite_code=?', [invite_code]);
    if (groups.length === 0) return res.status(404).json({ code: 4004, error: '无效的邀请码' });
    const group = groups[0];
    const [existing] = query('SELECT * FROM group_member WHERE group_id=? AND user_id=?', [group.id, req.user.id]);
    if (existing.length > 0) return res.status(409).json({ code: 4009, error: '你已在此组中' });
    query('INSERT INTO group_member (group_id, user_id, role, joined_at) VALUES (?,?,?,?)',
        [group.id, req.user.id, 'member', Date.now()]);
    res.json({ code: 0, group_name: group.group_name });
});

app.get('/api/groups', authRequired, async (req, res) => {
    const [rows] = query(
        `SELECT sg.*, gm.role FROM shared_group sg
         JOIN group_member gm ON sg.id = gm.group_id
         WHERE gm.user_id = ?`, [req.user.id]
    );
    res.json({ code: 0, data: rows });
});

app.get('/api/groups/:id/members', authRequired, async (req, res) => {
    const [rows] = query(
        'SELECT u.id, u.username, gm.role, gm.joined_at FROM group_member gm JOIN users u ON gm.user_id = u.id WHERE gm.group_id = ?',
        [req.params.id]
    );
    res.json({ code: 0, data: rows });
});

app.post('/api/groups/:id/leave', authRequired, async (req, res) => {
    query('DELETE FROM group_member WHERE group_id=? AND user_id=?', [req.params.id, req.user.id]);
    res.json({ code: 0 });
});

// ========== 共享数据查询 ==========
app.get('/api/shared/sensors', authRequired, async (req, res) => {
    const memberIds = getGroupMemberIds(req.user.id);
    if (memberIds.length <= 1) {
        const [rows] = query('SELECT * FROM sensor_config WHERE user_id=? ORDER BY id', [req.user.id]);
        return res.json({ code: 0, data: rows });
    }
    const placeholders = memberIds.map(() => '?').join(',');
    const [rows] = query(`SELECT sc.*, u.username as owner_name FROM sensor_config sc JOIN users u ON sc.user_id = u.id WHERE sc.user_id IN (${placeholders}) ORDER BY sc.user_id, sc.id`, memberIds);
    res.json({ code: 0, data: rows });
});

app.get('/api/shared/temperature/history', authRequired, async (req, res) => {
    const memberIds = getGroupMemberIds(req.user.id);
    const { sensor_id, from, to, limit } = req.query;
    const placeholders = memberIds.map(() => '?').join(',');
    let sql = `SELECT tl.*, sc.sensor_name, u.username as owner_name FROM temperature_log tl JOIN sensor_config sc ON tl.sensor_id = sc.id JOIN users u ON tl.user_id = u.id WHERE tl.user_id IN (${placeholders})`;
    const params = [...memberIds];
    if (sensor_id) { sql += ' AND tl.sensor_id=?'; params.push(parseInt(sensor_id)); }
    if (from) { sql += ' AND tl.recorded_at>=?'; params.push(parseInt(from)); }
    if (to) { sql += ' AND tl.recorded_at<=?'; params.push(parseInt(to)); }
    sql += ' ORDER BY tl.recorded_at DESC';
    if (limit) { sql += ' LIMIT ?'; params.push(parseInt(limit)); }
    const [rows] = query(sql, params);
    res.json({ code: 0, data: rows });
});

app.get('/api/shared/alerts', authRequired, async (req, res) => {
    const memberIds = getGroupMemberIds(req.user.id);
    const placeholders = memberIds.map(() => '?').join(',');
    const [rows] = query(
        `SELECT a.*, sc.sensor_name, u.username as owner_name FROM alert_log a LEFT JOIN sensor_config sc ON a.sensor_id = sc.id JOIN users u ON a.user_id = u.id WHERE a.user_id IN (${placeholders}) ORDER BY a.created_at DESC LIMIT 200`,
        memberIds
    );
    res.json({ code: 0, data: rows });
});

app.get('/api/shared/statistics', authRequired, async (req, res) => {
    const memberIds = getGroupMemberIds(req.user.id);
    const placeholders = memberIds.map(() => '?').join(',');
    const [[maxRow]] = query(`SELECT MAX(temperature) as v FROM temperature_log WHERE user_id IN (${placeholders})`, memberIds);
    const [[minRow]] = query(`SELECT MIN(temperature) as v FROM temperature_log WHERE user_id IN (${placeholders})`, memberIds);
    const [[avgRow]] = query(`SELECT AVG(temperature) as v FROM temperature_log WHERE user_id IN (${placeholders})`, memberIds);
    const [[activeAlerts]] = query(`SELECT COUNT(*) as v FROM alert_log WHERE is_handled=0 AND user_id IN (${placeholders})`, memberIds);
    res.json({ code: 0, data: { max: maxRow?.v, min: minRow?.v, avg: avgRow?.v, activeAlerts: activeAlerts?.v, memberCount: memberIds.length } });
});

// ========== AI 助手代理 ==========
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
            headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + key },
            body: JSON.stringify({ model: 'deepseek-chat', messages, temperature: 0.7, max_tokens: 1024 })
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

// ========== 天气代理 ==========
app.get('/api/weather', async (req, res) => {
    const city = req.query.city;
    if (!city) return res.status(400).json({ code: 4001, error: 'city 参数必填' });
    try {
        const geoUrl = 'https://geocoding-api.open-meteo.com/v1/search?name=' + encodeURIComponent(city) + '&count=1&language=zh&format=json';
        const geoResp = await fetch(geoUrl);
        const geoData = await geoResp.json();
        if (!geoData.results || geoData.results.length === 0) {
            return res.json({ code: 0, data: { city, temperature: null, condition: '未知', windSpeed: null, error: '未找到该城市' } });
        }
        const loc = geoData.results[0];
        const weatherUrl = 'https://api.open-meteo.com/v1/forecast?latitude=' + loc.latitude + '&longitude=' + loc.longitude + '&current_weather=true';
        const wResp = await fetch(weatherUrl);
        const wData = await wResp.json();
        const cw = wData.current_weather;
        if (!cw) return res.json({ code: 0, data: { city: loc.name, temperature: null, condition: '未知', windSpeed: null, error: '天气获取失败' } });
        const weatherCodes = { 0: '晴', 1: '少云', 2: '多云', 3: '阴', 45: '雾', 48: '霜雾', 51: '小毛毛雨', 53: '毛毛雨', 55: '大毛毛雨', 61: '小雨', 63: '中雨', 65: '大雨', 71: '小雪', 73: '中雪', 75: '大雪', 80: '阵雨', 81: '中阵雨', 82: '大阵雨', 95: '雷暴', 96: '冰雹雷暴', 99: '强冰雹雷暴' };
        res.json({ code: 0, data: { city: loc.name, temperature: cw.temperature, condition: weatherCodes[cw.weathercode] || '未知', windSpeed: cw.windspeed } });
    } catch (e) {
        res.status(500).json({ code: 5002, error: '天气服务请求失败: ' + e.message });
    }
});

// ========== 数据清理 ==========
app.post('/api/maintenance/cleanup', authRequired, async (req, res) => {
    const { before } = req.body;
    const cutoff = before || (Date.now() - 90 * 86400000);
    const [result] = query('DELETE FROM temperature_log WHERE recorded_at < ? AND user_id = ?', [cutoff, req.user.id]);
    query('DELETE FROM alert_log WHERE created_at < ? AND is_handled=1 AND user_id = ?', [cutoff, req.user.id]);
    res.json({ code: 0, deletedRecords: result.affectedRows });
});

// ========== 数据同步 ==========
app.get('/api/sync/pull', authRequired, async (req, res) => {
    const { last_sync_at, include_shared } = req.query;
    const since = parseInt(last_sync_at) || 0;
    let userIds = [req.user.id];
    if (include_shared === '1') {
        userIds = getGroupMemberIds(req.user.id);
    }
    const placeholders = userIds.map(() => '?').join(',');
    const [temperatures] = query(`SELECT * FROM temperature_log WHERE user_id IN (${placeholders}) AND recorded_at > ? ORDER BY recorded_at ASC LIMIT 500`, [...userIds, since]);
    const [alerts] = query(`SELECT * FROM alert_log WHERE user_id IN (${placeholders}) AND created_at > ? ORDER BY created_at ASC LIMIT 100`, [...userIds, since]);
    res.json({ code: 0, temperatures, alerts, synced_at: Date.now() });
});

app.post('/api/sync/push', authRequired, async (req, res) => {
    const { sensors, temperatures, alerts, device_id } = req.body;
    let count = 0;
    if (temperatures && Array.isArray(temperatures)) {
        for (const t of temperatures) {
            query('INSERT OR IGNORE INTO temperature_log (id, sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?,?)',
                [t.id, t.sensor_id, req.user.id, t.temperature, t.humidity || null, t.battery_level || null, t.signal_strength || null, t.recorded_at || Date.now()]);
            count++;
        }
    }
    if (alerts && Array.isArray(alerts)) {
        for (const a of alerts) {
            query('INSERT OR IGNORE INTO alert_log (id, sensor_id, user_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?,?,?,?,?,?,?,?)',
                [a.id, a.sensor_id, req.user.id, a.alert_level, a.alert_type, a.current_temp, a.threshold_temp, a.created_at || Date.now()]);
            count++;
        }
    }
    const [existing] = query('SELECT * FROM sync_record WHERE user_id=? AND device_id=?', [req.user.id, device_id || 'default']);
    if (existing.length > 0) {
        query('UPDATE sync_record SET last_push_at=? WHERE user_id=? AND device_id=?', [Date.now(), req.user.id, device_id || 'default']);
    } else {
        query('INSERT INTO sync_record (user_id, device_id, last_push_at) VALUES (?,?,?)', [req.user.id, device_id || 'default', Date.now()]);
    }
    res.json({ code: 0, count });
});

app.get('/api/sync/status', authRequired, async (req, res) => {
    const [rows] = query('SELECT * FROM sync_record WHERE user_id=?', [req.user.id]);
    res.json({ code: 0, data: rows });
});

// ========== 启动 ==========
initDb().then(() => {
    app.listen(PORT, () => {
        console.log(`\n  ThermoGuard SQLite 服务器已启动`);
        console.log(`  地址: http://localhost:${PORT}`);
        console.log(`  数据库: ${DB_FILE}`);
        console.log(`  零配置，无需 MySQL！\n`);
    });
});
