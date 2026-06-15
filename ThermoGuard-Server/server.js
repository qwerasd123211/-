const express = require('express');
const cors = require('cors');
const initSqlJs = require('sql.js');
const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');
const rateLimit = require('express-rate-limit');
const morgan = require('morgan');

require('dotenv').config();

const app = express();
const JWT_SECRET = process.env.JWT_SECRET || 'thermoguard_secret_key_2026';
const PORT = process.env.PORT || 3000;

app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use(morgan('short'));

const limiter = rateLimit({ windowMs: 60000, max: 60, message: { error: '请求过于频繁' } });
app.use('/api/', limiter);

let db;

// ---------- 数据库初始化 ----------
async function initDb() {
    const SQL = await initSqlJs();
    db = new SQL.Database();

    // 用户表
    db.run(`CREATE TABLE IF NOT EXISTS users (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        username TEXT UNIQUE NOT NULL,
        password_hash TEXT NOT NULL,
        role TEXT DEFAULT 'user',
        created_at INTEGER NOT NULL
    )`);

    // 传感器配置表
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

    // 温度记录表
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

    // 告警记录表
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

    // 场景配置表
    db.run(`CREATE TABLE IF NOT EXISTS scenario_config (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        scenario_name TEXT NOT NULL,
        display_name TEXT NOT NULL,
        high_threshold REAL DEFAULT 35.0,
        low_threshold REAL DEFAULT 5.0,
        is_active INTEGER DEFAULT 1,
        created_at INTEGER NOT NULL
    )`);

    // 共享用户组表
    db.run(`CREATE TABLE IF NOT EXISTS shared_group (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        group_name TEXT NOT NULL,
        invite_code TEXT NOT NULL UNIQUE,
        created_by INTEGER NOT NULL,
        created_at INTEGER NOT NULL
    )`);

    // 用户组成员表
    db.run(`CREATE TABLE IF NOT EXISTS group_member (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        group_id INTEGER NOT NULL,
        user_id INTEGER NOT NULL,
        role TEXT DEFAULT 'member',
        joined_at INTEGER NOT NULL,
        UNIQUE (group_id, user_id)
    )`);

    // 同步记录表
    db.run(`CREATE TABLE IF NOT EXISTS sync_record (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        user_id INTEGER NOT NULL,
        device_id TEXT NOT NULL DEFAULT 'default',
        last_sync_at INTEGER NOT NULL DEFAULT 0,
        last_push_at INTEGER NOT NULL DEFAULT 0,
        UNIQUE (user_id, device_id)
    )`);

    // 创建默认管理员
    const adminRows = queryAll("SELECT id FROM users WHERE username='admin'");
    if (adminRows.length === 0) {
        const hash = bcrypt.hashSync('admin123', 10);
        db.run("INSERT INTO users (username, password_hash, role, created_at) VALUES (?,?,?,?)", ['admin', hash, 'admin', Date.now()]);
        console.log('默认管理员已创建: admin / admin123');
    }

    const adminUser = queryOne("SELECT id FROM users WHERE username='admin'");

    // 为 admin 创建默认传感器
    const sensorCnt = queryOne('SELECT COUNT(*) as c FROM sensor_config WHERE user_id=?', [adminUser.id]);
    if (!sensorCnt || sensorCnt.c === 0) {
        const sensors = [
            ['客厅', '客厅', 35.0, 5.0],
            ['卧室', '卧室', 35.0, 5.0],
            ['厨房', '厨房', 35.0, 5.0],
            ['仓库', '仓库', 35.0, 5.0]
        ];
        for (const s of sensors) {
            db.run("INSERT INTO sensor_config (user_id, sensor_name, location, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?,?)",
                [adminUser.id, ...s, Date.now()]);
        }
    }

    // 默认场景
    const sceneCnt = queryOne('SELECT COUNT(*) as c FROM scenario_config');
    if (!sceneCnt || sceneCnt.c === 0) {
        const scenarios = [
            ['home', '回家', 35.0, 5.0],
            ['away', '离家', 40.0, -10.0],
            ['sleep', '睡眠', 28.0, 10.0],
            ['eco', '节能', 38.0, 2.0]
        ];
        for (const s of scenarios) {
            db.run("INSERT INTO scenario_config (scenario_name, display_name, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?)",
                [...s, Date.now()]);
        }
    }

    global.adminUserId = adminUser.id;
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

app.post('/api/auth/register', (req, res) => {
    const { username, password } = req.body;
    if (!username || !password || password.length < 4) {
        return res.status(400).json({ code: 4001, error: '用户名和密码（≥4位）为必填' });
    }
    try {
        const existing = queryOne('SELECT id FROM users WHERE username=?', [username]);
        if (existing) {
            return res.status(409).json({ code: 4009, error: '用户名已存在' });
        }
        const hash = bcrypt.hashSync(password, 10);
        db.run('INSERT INTO users (username, password_hash, created_at) VALUES (?,?,?)',
            [username, hash, Date.now()]);
        const newUser = queryOne('SELECT id FROM users WHERE username=?', [username]);
        const token = jwt.sign({ id: newUser.id, username, role: 'user' }, JWT_SECRET, { expiresIn: '7d' });
        res.json({ code: 0, token, username, userId: newUser.id });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.post('/api/auth/login', (req, res) => {
    const { username, password } = req.body;
    if (!username || !password) return res.status(400).json({ code: 4001, error: '用户名和密码为必填' });
    try {
        const user = queryOne('SELECT * FROM users WHERE username=?', [username]);
        if (!user || !bcrypt.compareSync(password, user.password_hash)) {
            return res.status(401).json({ code: 4003, error: '用户名或密码错误' });
        }
        const token = jwt.sign({ id: user.id, username, role: user.role }, JWT_SECRET, { expiresIn: '7d' });
        res.json({ code: 0, token, username, role: user.role, userId: user.id });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.get('/api/auth/me', authRequired, (req, res) => {
    res.json({ username: req.user.username, role: req.user.role });
});

// ===================== 传感器管理 =====================

app.get('/api/sensors', authRequired, (req, res) => {
    const rows = queryAll('SELECT * FROM sensor_config WHERE user_id=? ORDER BY id', [req.user.id]);
    res.json({ code: 0, data: rows });
});

app.post('/api/sensors', authRequired, (req, res) => {
    const { sensor_name, location, device_mac, high_threshold, low_threshold } = req.body;
    if (!sensor_name) return res.status(400).json({ code: 4001, error: '传感器名称为必填' });
    db.run(
        'INSERT INTO sensor_config (user_id, sensor_name, location, device_mac, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?,?,?)',
        [req.user.id, sensor_name, location || null, device_mac || null, high_threshold || 35, low_threshold || 5, Date.now()]
    );
    const newSensor = queryOne('SELECT id FROM sensor_config WHERE user_id=? ORDER BY id DESC LIMIT 1', [req.user.id]);
    res.json({ code: 0, id: newSensor.id });
});

app.put('/api/sensors/:id', authRequired, (req, res) => {
    const { sensor_name, location, high_threshold, low_threshold, is_active } = req.body;
    db.run(
        'UPDATE sensor_config SET sensor_name=COALESCE(?,sensor_name), location=COALESCE(?,location), high_threshold=COALESCE(?,high_threshold), low_threshold=COALESCE(?,low_threshold), is_active=COALESCE(?,is_active) WHERE id=? AND user_id=?',
        [sensor_name || null, location || null, high_threshold || null, low_threshold || null, is_active !== undefined ? is_active : null, req.params.id, req.user.id]
    );
    res.json({ code: 0 });
});

app.delete('/api/sensors/:id', authRequired, (req, res) => {
    db.run('DELETE FROM sensor_config WHERE id=? AND user_id=?', [req.params.id, req.user.id]);
    res.json({ code: 0 });
});

// ===================== 温度数据 =====================

app.post('/api/temperature/upload', authRequired, (req, res) => {
    const { sensor_id, temperature, humidity, battery, signal, timestamp } = req.body;
    if (!sensor_id || temperature === undefined) return res.status(400).json({ code: 4001, error: 'sensor_id 和 temperature 为必填' });
    db.run(
        'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
        [sensor_id, req.user.id, temperature, humidity || null, battery || null, signal || null, timestamp || Date.now()]
    );
    res.json({ code: 0 });
});

app.post('/api/temperature/batch', authRequired, (req, res) => {
    const { readings } = req.body;
    if (!readings || !Array.isArray(readings) || readings.length === 0) {
        return res.status(400).json({ code: 4001, error: 'readings 数组为必填' });
    }
    for (const r of readings) {
        db.run(
            'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
            [r.sensor_id, req.user.id, r.temperature, r.humidity || null, r.battery || null, r.signal || null, r.timestamp || Date.now()]
        );
    }
    res.json({ code: 0, count: readings.length });
});

app.get('/api/temperature/latest', authRequired, (req, res) => {
    const rows = queryAll(`SELECT t.*, s.sensor_name FROM temperature_log t
        JOIN sensor_config s ON t.sensor_id = s.id
        WHERE t.user_id = ?
        ORDER BY t.id DESC`, [req.user.id]);
    const latestBySensor = {};
    for (const row of rows) {
        if (!latestBySensor[row.sensor_id]) {
            latestBySensor[row.sensor_id] = row;
        }
    }
    res.json({ code: 0, data: Object.values(latestBySensor) });
});

app.get('/api/temperature/history', authRequired, (req, res) => {
    const { sensor_id, from, to, limit, offset } = req.query;
    let sql = 'SELECT * FROM temperature_log WHERE user_id=?';
    const params = [req.user.id];
    if (sensor_id) { sql += ' AND sensor_id=?'; params.push(parseInt(sensor_id)); }
    if (from) { sql += ' AND recorded_at>=?'; params.push(parseInt(from)); }
    if (to) { sql += ' AND recorded_at<=?'; params.push(parseInt(to)); }
    sql += ' ORDER BY recorded_at DESC';
    if (limit) { sql += ' LIMIT ?'; params.push(parseInt(limit)); }
    if (offset) { sql += ' OFFSET ?'; params.push(parseInt(offset)); }

    const rows = queryAll(sql, params);
    res.json({ code: 0, data: rows, count: rows.length });
});

// ===================== 场景 =====================

app.get('/api/scenarios', (req, res) => {
    try {
        const rows = queryAll('SELECT * FROM scenario_config ORDER BY id');
        res.json({ code: 0, data: rows });
    } catch (e) {
        res.status(500).json({ code: 5000, error: e.message });
    }
});

// ===================== 告警 =====================

app.post('/api/alerts/upload', authRequired, (req, res) => {
    const { sensor_id, level, type, current_temp, threshold_temp, timestamp } = req.body;
    if (!sensor_id || !level || !type) return res.status(400).json({ code: 4001, error: 'sensor_id/level/type 为必填' });
    db.run(
        'INSERT INTO alert_log (sensor_id, user_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?,?,?,?,?,?,?)',
        [sensor_id, req.user.id, level, type, current_temp || 0, threshold_temp || 35, timestamp || Date.now()]
    );
    res.json({ code: 0 });
});

app.get('/api/alerts', authRequired, (req, res) => {
    const { handled, level, sensor_id, limit } = req.query;
    let sql = 'SELECT a.*, s.sensor_name FROM alert_log a LEFT JOIN sensor_config s ON a.sensor_id = s.id WHERE a.user_id=?';
    const params = [req.user.id];
    if (handled !== undefined) { sql += ' AND a.is_handled=?'; params.push(parseInt(handled)); }
    if (level) { sql += ' AND a.alert_level=?'; params.push(level); }
    if (sensor_id) { sql += ' AND a.sensor_id=?'; params.push(parseInt(sensor_id)); }
    sql += ' ORDER BY a.created_at DESC';
    if (limit) { sql += ' LIMIT ?'; params.push(parseInt(limit)); }
    else { sql += ' LIMIT 200'; }

    const rows = queryAll(sql, params);
    res.json({ code: 0, data: rows, count: rows.length });
});

app.put('/api/alerts/:id/handle', authRequired, (req, res) => {
    db.run('UPDATE alert_log SET is_handled=1, handled_at=?, handled_by=? WHERE id=?',
        [Date.now(), req.user.username, req.params.id]);
    res.json({ code: 0 });
});

app.put('/api/alerts/handle-all', authRequired, (req, res) => {
    db.run('UPDATE alert_log SET is_handled=1, handled_at=?, handled_by=? WHERE is_handled=0',
        [Date.now(), req.user.username]);
    res.json({ code: 0 });
});

// ===================== 共享用户组 =====================

function generateInviteCode() {
    const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    let code = '';
    for (let i = 0; i < 6; i++) code += chars[Math.floor(Math.random() * chars.length)];
    return code;
}

async function getGroupMemberIds(userId) {
    const groups = queryAll('SELECT group_id FROM group_member WHERE user_id=?', [userId]);
    if (groups.length === 0) return [userId];
    const groupIds = groups.map(g => g.group_id);
    const members = queryAll('SELECT DISTINCT user_id FROM group_member WHERE group_id IN (' + groupIds.map(() => '?').join(',') + ')', groupIds);
    return members.map(m => m.user_id);
}

app.post('/api/groups', authRequired, (req, res) => {
    const { group_name } = req.body;
    if (!group_name) return res.status(400).json({ code: 4001, error: '组名为必填' });
    try {
        const inviteCode = generateInviteCode();
        db.run(
            'INSERT INTO shared_group (group_name, invite_code, created_by, created_at) VALUES (?,?,?,?)',
            [group_name, inviteCode, req.user.id, Date.now()]
        );
        const group = queryOne('SELECT id FROM shared_group WHERE invite_code=?', [inviteCode]);
        db.run(
            'INSERT INTO group_member (group_id, user_id, role, joined_at) VALUES (?,?,?,?)',
            [group.id, req.user.id, 'owner', Date.now()]
        );
        res.json({ code: 0, data: { id: group.id, group_name, invite_code: inviteCode, role: 'owner' } });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.post('/api/groups/join', authRequired, (req, res) => {
    const { invite_code } = req.body;
    if (!invite_code) return res.status(400).json({ code: 4001, error: '邀请码为必填' });
    try {
        const group = queryOne('SELECT * FROM shared_group WHERE invite_code=?', [invite_code]);
        if (!group) return res.status(404).json({ code: 4004, error: '邀请码无效' });
        const existing = queryOne('SELECT id FROM group_member WHERE group_id=? AND user_id=?', [group.id, req.user.id]);
        if (existing) return res.status(409).json({ code: 4009, error: '你已在该组中' });
        db.run(
            'INSERT INTO group_member (group_id, user_id, role, joined_at) VALUES (?,?,?,?)',
            [group.id, req.user.id, 'member', Date.now()]
        );
        res.json({ code: 0, data: { id: group.id, group_name: group.group_name, role: 'member' } });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.get('/api/groups', authRequired, (req, res) => {
    try {
        const rows = queryAll(`SELECT g.*, gm.role, gm.joined_at,
            (SELECT COUNT(*) FROM group_member WHERE group_id=g.id) AS member_count
            FROM shared_group g
            JOIN group_member gm ON g.id = gm.group_id
            WHERE gm.user_id=?
            ORDER BY g.created_at DESC`, [req.user.id]);
        res.json({ code: 0, data: rows });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.post('/api/groups/:id/leave', authRequired, (req, res) => {
    try {
        const membership = queryOne('SELECT role FROM group_member WHERE group_id=? AND user_id=?', [req.params.id, req.user.id]);
        if (!membership) return res.status(400).json({ code: 4001, error: '你不在该组中' });
        db.run('DELETE FROM group_member WHERE group_id=? AND user_id=?', [req.params.id, req.user.id]);
        const remaining = queryOne('SELECT user_id FROM group_member WHERE group_id=? ORDER BY joined_at LIMIT 1', [req.params.id]);
        if (!remaining) {
            db.run('DELETE FROM shared_group WHERE id=?', [req.params.id]);
        } else if (membership.role === 'owner') {
            db.run('UPDATE group_member SET role=? WHERE group_id=? AND user_id=?', ['owner', req.params.id, remaining.user_id]);
        }
        res.json({ code: 0 });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

// ===================== 跨用户共享数据 =====================

app.get('/api/shared/sensors', authRequired, async (req, res) => {
    try {
        const memberIds = await getGroupMemberIds(req.user.id);
        const rows = queryAll(`SELECT s.*, u.username AS owner_name
            FROM sensor_config s
            JOIN users u ON s.user_id = u.id
            WHERE s.user_id IN (` + memberIds.map(() => '?').join(',') + `) AND s.is_active = 1
            ORDER BY s.user_id, s.id`, memberIds);
        res.json({ code: 0, data: rows });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.get('/api/shared/temperature/history', authRequired, async (req, res) => {
    const { sensor_id, from, to, limit } = req.query;
    try {
        const memberIds = await getGroupMemberIds(req.user.id);
        let sql = `SELECT t.*, s.sensor_name, u.username AS owner_name
            FROM temperature_log t
            JOIN sensor_config s ON t.sensor_id = s.id
            JOIN users u ON t.user_id = u.id
            WHERE t.user_id IN (` + memberIds.map(() => '?').join(',') + `)`;
        const params = [...memberIds];
        if (sensor_id) { sql += ' AND t.sensor_id=?'; params.push(parseInt(sensor_id)); }
        if (from) { sql += ' AND t.recorded_at>=?'; params.push(parseInt(from)); }
        if (to) { sql += ' AND t.recorded_at<=?'; params.push(parseInt(to)); }
        sql += ' ORDER BY t.recorded_at DESC';
        if (limit) { sql += ' LIMIT ?'; params.push(parseInt(limit)); }
        else { sql += ' LIMIT 500'; }
        const rows = queryAll(sql, params);
        res.json({ code: 0, data: rows, count: rows.length });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.get('/api/shared/alerts', authRequired, async (req, res) => {
    const { handled, level, limit } = req.query;
    try {
        const memberIds = await getGroupMemberIds(req.user.id);
        let sql = `SELECT a.*, s.sensor_name, u.username AS owner_name
            FROM alert_log a
            LEFT JOIN sensor_config s ON a.sensor_id = s.id
            JOIN users u ON a.user_id = u.id
            WHERE a.user_id IN (` + memberIds.map(() => '?').join(',') + `)`;
        const params = [...memberIds];
        if (handled !== undefined) { sql += ' AND a.is_handled=?'; params.push(parseInt(handled)); }
        if (level) { sql += ' AND a.alert_level=?'; params.push(level); }
        sql += ' ORDER BY a.created_at DESC';
        if (limit) { sql += ' LIMIT ?'; params.push(parseInt(limit)); }
        else { sql += ' LIMIT 200'; }
        const rows = queryAll(sql, params);
        res.json({ code: 0, data: rows, count: rows.length });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

// ===================== 数据同步 API =====================

app.get('/api/sync/pull', authRequired, async (req, res) => {
    const { last_sync_at, device_id, include_shared } = req.query;
    const since = last_sync_at ? parseInt(last_sync_at) : 0;
    try {
        let userIds;
        if (include_shared === '1') {
            userIds = await getGroupMemberIds(req.user.id);
        } else {
            userIds = [req.user.id];
        }

        const sensors = queryAll('SELECT * FROM sensor_config WHERE user_id IN (' + userIds.map(() => '?').join(',') + ') AND created_at > ?', [...userIds, since]);
        const temperatures = queryAll('SELECT * FROM temperature_log WHERE user_id IN (' + userIds.map(() => '?').join(',') + ') AND recorded_at > ? ORDER BY recorded_at ASC LIMIT 5000', [...userIds, since]);
        const alerts = queryAll('SELECT * FROM alert_log WHERE user_id IN (' + userIds.map(() => '?').join(',') + ') AND created_at > ? ORDER BY created_at ASC LIMIT 1000', [...userIds, since]);
        const scenarios = queryAll('SELECT * FROM scenario_config ORDER BY id');

        const now = Date.now();
        const existing = queryOne('SELECT id FROM sync_record WHERE user_id=? AND device_id=?', [req.user.id, device_id || 'default']);
        if (existing) {
            db.run('UPDATE sync_record SET last_sync_at=? WHERE user_id=? AND device_id=?', [now, req.user.id, device_id || 'default']);
        } else {
            db.run('INSERT INTO sync_record (user_id, device_id, last_sync_at) VALUES (?,?,?)', [req.user.id, device_id || 'default', now]);
        }

        res.json({
            code: 0,
            data: { sensors, temperatures, alerts, scenarios, server_time: now, user_ids: userIds }
        });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

app.post('/api/sync/push', authRequired, (req, res) => {
    const { sensors, temperatures, alerts, device_id } = req.body;
    let syncCount = 0;

    try {
        if (sensors && Array.isArray(sensors)) {
            for (const s of sensors) {
                if (s.id) {
                    const existing = queryOne('SELECT id FROM sensor_config WHERE id=? AND user_id=?', [s.id, req.user.id]);
                    if (existing) {
                        db.run(
                            'UPDATE sensor_config SET sensor_name=COALESCE(?,sensor_name), high_threshold=COALESCE(?,high_threshold), low_threshold=COALESCE(?,low_threshold), is_active=COALESCE(?,is_active) WHERE id=? AND user_id=?',
                            [s.sensor_name || null, s.high_threshold || null, s.low_threshold || null, s.is_active !== undefined ? s.is_active : null, s.id, req.user.id]
                        );
                        syncCount++;
                    }
                } else {
                    db.run(
                        'INSERT INTO sensor_config (user_id, sensor_name, location, high_threshold, low_threshold, created_at) VALUES (?,?,?,?,?,?)',
                        [req.user.id, s.sensor_name, s.location || null, s.high_threshold || 35, s.low_threshold || 5, Date.now()]
                    );
                    syncCount++;
                }
            }
        }

        if (temperatures && Array.isArray(temperatures)) {
            for (const t of temperatures) {
                db.run(
                    'INSERT INTO temperature_log (sensor_id, user_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?,?,?,?,?,?,?)',
                    [t.sensor_id, req.user.id, t.temperature, t.humidity || null, t.battery || null, t.signal || null, t.timestamp || Date.now()]
                );
                syncCount++;
            }
        }

        if (alerts && Array.isArray(alerts)) {
            for (const a of alerts) {
                db.run(
                    'INSERT INTO alert_log (sensor_id, user_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?,?,?,?,?,?,?)',
                    [a.sensor_id, req.user.id, a.level, a.type, a.current_temp || 0, a.threshold_temp || 35, a.timestamp || Date.now()]
                );
                syncCount++;
            }
        }

        const now = Date.now();
        const existing = queryOne('SELECT id FROM sync_record WHERE user_id=? AND device_id=?', [req.user.id, device_id || 'default']);
        if (existing) {
            db.run('UPDATE sync_record SET last_push_at=? WHERE user_id=? AND device_id=?', [now, req.user.id, device_id || 'default']);
        } else {
            db.run('INSERT INTO sync_record (user_id, device_id, last_push_at) VALUES (?,?,?)', [req.user.id, device_id || 'default', now]);
        }

        res.json({ code: 0, synced: syncCount, server_time: now });
    } catch (e) {
        res.status(500).json({ code: 5002, error: e.message });
    }
});

// ===================== 主页 =====================

app.get('/', (req, res) => {
    const html = `
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>ThermoGuard 服务端</title>
    <style>
        body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; padding: 40px; background: linear-gradient(135deg, #0d1117 0%, #161b22 100%); color: #c9d1d9; min-height: 100vh; }
        .container { max-width: 800px; margin: 0 auto; }
        h1 { color: #00d4aa; font-size: 2.5em; margin-bottom: 10px; }
        .subtitle { color: #8b949e; font-size: 1.1em; margin-bottom: 30px; }
        .endpoint { background: #161b22; border: 1px solid #30363d; border-radius: 8px; padding: 20px; margin-bottom: 15px; }
        .endpoint:hover { border-color: #00d4aa; }
        .method { display: inline-block; padding: 4px 12px; border-radius: 4px; font-size: 12px; font-weight: 600; margin-right: 10px; }
        .GET { background: #238636; color: white; }
        .POST { background: #9e6a03; color: white; }
        .PUT { background: #0969da; color: white; }
        .DELETE { background: #da3633; color: white; }
        .path { color: #58a6ff; font-family: 'Fira Code', monospace; }
        .desc { color: #8b949e; margin-left: 10px; }
        .section { margin-bottom: 30px; }
        .section-title { color: #f0883e; font-size: 1.2em; margin-bottom: 15px; padding-bottom: 5px; border-bottom: 1px solid #30363d; }
        a { color: #58a6ff; text-decoration: none; }
        a:hover { text-decoration: underline; }
        .status { display: inline-block; width: 12px; height: 12px; background: #238636; border-radius: 50%; margin-right: 8px; animation: pulse 2s infinite; }
        @keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.5; } }
    </style>
</head>
<body>
    <div class="container">
        <h1>ThermoGuard 服务端</h1>
        <p class="subtitle"><span class="status"></span>服务已运行在 http://localhost:${PORT}</p>
        
        <div class="section">
            <div class="section-title">用户认证</div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/auth/register</span><span class="desc">注册新用户</span></div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/auth/login</span><span class="desc">用户登录</span></div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/auth/me</span><span class="desc">获取当前用户信息</span></div>
        </div>

        <div class="section">
            <div class="section-title">传感器管理</div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/sensors</span><span class="desc">获取传感器列表</span></div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/sensors</span><span class="desc">创建传感器</span></div>
            <div class="endpoint"><span class="method PUT">PUT</span><span class="path">/api/sensors/:id</span><span class="desc">更新传感器</span></div>
            <div class="endpoint"><span class="method DELETE">DELETE</span><span class="path">/api/sensors/:id</span><span class="desc">删除传感器</span></div>
        </div>

        <div class="section">
            <div class="section-title">温度数据</div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/temperature/upload</span><span class="desc">上传单条温度数据</span></div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/temperature/batch</span><span class="desc">批量上传温度数据</span></div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/temperature/latest</span><span class="desc">获取最新温度</span></div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/temperature/history</span><span class="desc">获取历史温度数据</span></div>
        </div>

        <div class="section">
            <div class="section-title">告警管理</div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/alerts/upload</span><span class="desc">上传告警</span></div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/alerts</span><span class="desc">查询告警列表</span></div>
            <div class="endpoint"><span class="method PUT">PUT</span><span class="path">/api/alerts/:id/handle</span><span class="desc">处理单个告警</span></div>
            <div class="endpoint"><span class="method PUT">PUT</span><span class="path">/api/alerts/handle-all</span><span class="desc">处理所有告警</span></div>
        </div>

        <div class="section">
            <div class="section-title">共享用户组 (数据关联)</div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/groups</span><span class="desc">创建共享组</span></div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/groups/join</span><span class="desc">通过邀请码加入组</span></div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/groups</span><span class="desc">查看我的组列表</span></div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/groups/:id/leave</span><span class="desc">退出组</span></div>
        </div>

        <div class="section">
            <div class="section-title">跨用户共享数据</div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/shared/sensors</span><span class="desc">查看组内所有人的传感器</span></div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/shared/temperature/history</span><span class="desc">查看组内共享温度数据</span></div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/shared/alerts</span><span class="desc">查看组内共享告警</span></div>
        </div>

        <div class="section">
            <div class="section-title">数据同步</div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/sync/pull</span><span class="desc">拉取云端数据 (支持 include_shared=1)</span></div>
            <div class="endpoint"><span class="method POST">POST</span><span class="path">/api/sync/push</span><span class="desc">推送本地数据到云端</span></div>
        </div>

        <div class="section">
            <div class="section-title">场景配置</div>
            <div class="endpoint"><span class="method GET">GET</span><span class="path">/api/scenarios</span><span class="desc">获取场景列表</span></div>
        </div>

        <div style="margin-top: 40px; padding-top: 20px; border-top: 1px solid #30363d; color: #8b949e; font-size: 0.9em;">
            <p>默认管理员账号: <code style="background: #161b22; padding: 2px 8px; border-radius: 4px;">admin</code> / <code style="background: #161b22; padding: 2px 8px; border-radius: 4px;">admin123</code></p>
            <p>测试 API: <a href="/api/scenarios">访问 /api/scenarios</a></p>
        </div>
    </div>
</body>
</html>`;
    res.send(html);
});

// ===================== 启动 =====================

const server = app.listen(PORT, () => {
    console.log(`\n╔══════════════════════════════════════════╗`);
    console.log(`║  ThermoGuard 服务端 (SQLite) 已启动       ║`);
    console.log(`║  URL:  http://localhost:${PORT}              ║`);
    console.log(`║  API:  http://localhost:${PORT}/api/         ║`);
    console.log(`╚══════════════════════════════════════════╝`);
    console.log(`\n端点清单:`);
    console.log(`  用户: POST /api/auth/register | POST /api/auth/login`);
    console.log(`  传感器: GET/POST /api/sensors | PUT/DELETE /api/sensors/:id`);
    console.log(`  温度: POST /api/temperature/batch | GET /api/temperature/history`);
    console.log(`  告警: GET/PUT /api/alerts`);
    console.log(`  组:   POST /api/groups | POST /api/groups/join | GET /api/groups`);
    console.log(`  共享: GET /api/shared/sensors | GET /api/shared/temperature/history`);
    console.log(`  同步: GET /api/sync/pull | POST /api/sync/push`);
});

initDb();