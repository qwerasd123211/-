const mysql = require('mysql2/promise');

async function populateData() {
    const pool = mysql.createPool({
        host: 'localhost',
        port: 3306,
        user: 'root',
        password: '123456',
        database: 'thermoguard'
    });

    console.log('开始填充测试数据...');

    // 获取传感器列表
    const [sensors] = await pool.query('SELECT * FROM sensor_config');
    console.log('找到传感器:', sensors.length, '个');

    const now = Date.now();
    const oneDayAgo = now - 24 * 60 * 60 * 1000;

    // 为每个传感器生成7天的历史数据
    for (const sensor of sensors) {
        console.log(`为传感器 ${sensor.sensor_name} 生成数据...`);

        let baseTemp = 24;
        let humidity = 45;
        let battery = 100;

        // 每30分钟生成一个数据点
        for (let t = oneDayAgo; t <= now; t += 30 * 60 * 1000) {
            // 模拟温度波动（正弦波 + 随机游走）
            const hourOfDay = (t % 86400000) / 3600000;
            const dayProgress = (t - oneDayAgo) / (24 * 60 * 60 * 1000);

            const cycle = 3 * Math.sin((hourOfDay - 6) * Math.PI / 12);
            const dailyTrend = 2 * Math.sin(dayProgress * Math.PI * 2);
            const noise = (Math.random() - 0.5) * 1.5;

            let temp = baseTemp + cycle + dailyTrend + noise;

            // 厨房偶尔出现高温
            if (sensor.location === '厨房' && Math.random() < 0.05) {
                temp += 5 + Math.random() * 8;
            }

            temp = Math.max(-15, Math.min(75, temp));

            // 湿度波动
            humidity = 40 + Math.random() * 20;

            // 电量消耗
            battery = Math.max(10, battery - 0.01);

            // 信号强度
            const signal = -45 + Math.floor(Math.random() * 30);

            await pool.query(
                'INSERT INTO temperature_log (sensor_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?, ?, ?, ?, ?, ?)',
                [sensor.id, temp, humidity, battery, signal, t]
            );

            // 生成告警
            if (temp > sensor.high_threshold) {
                const alertLevel = temp > sensor.high_threshold + 10 ? 'EMERGENCY' :
                                  temp > sensor.high_threshold + 5 ? 'CRITICAL' : 'WARNING';
                const alertType = temp > sensor.high_threshold + 10 ? '严重超温' :
                                  temp > sensor.high_threshold + 5 ? '高温告警' : '温度预警';

                // 检查是否已有相近时间的告警（避免重复）
                const [existing] = await pool.query(
                    'SELECT * FROM alert_log WHERE sensor_id = ? AND created_at >= ? AND created_at < ?',
                    [sensor.id, t - 5 * 60 * 1000, t + 5 * 60 * 1000]
                );

                if (existing.length === 0) {
                    await pool.query(
                        'INSERT INTO alert_log (sensor_id, alert_level, alert_type, current_temp, threshold_temp, created_at) VALUES (?, ?, ?, ?, ?, ?)',
                        [sensor.id, alertLevel, alertType, temp, sensor.high_threshold, t]
                    );
                }
            }
        }

        // 插入最新的几个实时数据点
        for (let i = 0; i < 5; i++) {
            const t = now + i * 60000;
            const temp = baseTemp + (Math.random() - 0.5) * 4;
            await pool.query(
                'INSERT INTO temperature_log (sensor_id, temperature, humidity, battery_level, signal_strength, recorded_at) VALUES (?, ?, ?, ?, ?, ?)',
                [sensor.id, temp, humidity, battery, -40 + Math.floor(Math.random() * 20), t]
            );
        }
    }

    // 统计插入的数据
    const [tempCount] = await pool.query('SELECT COUNT(*) as c FROM temperature_log');
    const [alertCount] = await pool.query('SELECT COUNT(*) as c FROM alert_log');

    console.log('数据填充完成！');
    console.log(`温度记录: ${tempCount[0].c} 条`);
    console.log(`告警记录: ${alertCount[0].c} 条`);

    // 获取最新数据
    const [latest] = await pool.query(
        'SELECT t.*, s.sensor_name FROM temperature_log t JOIN sensor_config s ON t.sensor_id = s.id WHERE t.id IN (SELECT MAX(id) FROM temperature_log GROUP BY sensor_id) ORDER BY t.sensor_id'
    );
    console.log('\n最新温度读数:');
    latest.forEach(r => {
        console.log(`  ${r.sensor_name}: ${r.temperature.toFixed(1)}°C (湿度: ${r.humidity}%, 电量: ${r.battery_level}%)`);
    });

    // 获取未处理告警
    const [unhandledAlerts] = await pool.query('SELECT a.*, s.sensor_name FROM alert_log a LEFT JOIN sensor_config s ON a.sensor_id = s.id WHERE a.is_handled = 0 ORDER BY a.created_at DESC LIMIT 10');
    console.log('\n未处理告警:');
    unhandledAlerts.forEach(a => {
        console.log(`  [${a.alert_level}] ${a.sensor_name || '未知'}: ${a.current_temp}°C > ${a.threshold_temp}°C (${a.alert_type})`);
    });

    await pool.end();
    process.exit(0);
}

populateData().catch(err => {
    console.error('错误:', err);
    process.exit(1);
});