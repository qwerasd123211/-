# ThermoGuard 智能温控监控系统 — 产品需求文档 (PRD)

> **版本**: 2.0 | **日期**: 2026-05-13 | **作者**: 开发团队  
> **技术栈**: Android (Java 11) + SQLite/Room + MPAndroidChart + DeepSeek API + Open-Meteo + MQTT

---

## 目录

1. [项目背景与目标](#1-项目背景与目标)
2. [现状分析与竞品对比](#2-现状分析与竞品对比)
3. [功能设计](#3-功能设计)
4. [技术架构](#4-技术架构)
5. [创新亮点](#5-创新亮点)
6. [开发里程碑](#6-开发里程碑)
7. [风险与对策](#7-风险与对策)
8. [验收标准](#8-验收标准)
9. [附录 A. API 接口规范](#a-api-接口规范)
10. [附录 B. 数据结构设计](#b-数据结构设计)
11. [附录 C. 参考资料](#c-参考资料)

---

## 1. 项目背景与目标

### 1.1 项目背景

在工业生产和实验室环境中，温度监控是保障设备安全的关键环节。现有方案存在以下问题：

- **监控盲区**: 人工巡检间隔长，异常发现滞后
- **告警单一**: 大多依赖本地声光报警，无法远程通知
- **数据沉睡**: 历史数据仅做简单记录，缺乏趋势分析
- **操作门槛高**: 工业温控系统界面复杂，非专业人员上手困难
- **缺乏智能辅助**: 异常处理依赖人工经验，缺少 AI 辅助决策

### 1.2 核心痛点

| 痛点 | 现状 | 影响 |
|------|------|------|
| 监控盲区 | 人工巡检，间隔长 | 温度异常发现延迟 |
| 告警单一 | 仅本地声光报警 | 无人值守时告警失效 |
| 数据沉睡 | 历史数据不分析 | 无法发现趋势 |
| 智能不足 | 缺乏AI辅助 | 异常处理靠经验 |

### 1.3 项目目标

```
+----------------------------------------------------------+
| FIG 1.3  PROJECT GOALS                                    |
| sensor data / user actions / environmental data           |
|       |              |              |                     |
|       v              v              v                     |
| [Real-time]    [Smart Alert]   [AI Assistant]             |
|       |              |              |                     |
|       +--------------+--------------+                     |
|                      |                                    |
|                      v                                    |
|            [Unified Dashboard]                            |
+----------------------------------------------------------+
```

### 1.4 核心价值

| 价值点 | 描述 | 目标 |
|--------|------|------|
| **实时性** | 仪表盘刷新率 ≤ 500ms | 延迟 < 1s |
| **智能化** | DeepSeek 大模型驱动 AI 温控助手 | 上下文感知回复 |
| **可靠性** | 三级告警 + 多渠道推送 | 告警不遗漏 |
| **可视化** | 仪表盘 + 实时曲线 + 历史趋势 | 4 路传感器叠加 |
| **易用性** | Material Design 3 深色工业风 | 零学习成本 |

---

## 2. 现状分析与竞品对比

### 2.1 方案对比

| 功能 | 传统温控器 | 竞品APP | **ThermoGuard** |
|------|-----------|---------|-----------------|
| 实时监控 | LED显示 | 基础显示 | **自定义圆弧温度计 + SparkLine** |
| 多路传感器 | 单路 | 4路 | **4路横向滑动卡片** |
| 智能告警 | 无 | 单级 | **三级分级 + 去重 + 免打扰** |
| 历史分析 | 无 | 简单折线 | **采样聚合 + 超阈值标记** |
| AI 助手 | 无 | 无 | **DeepSeek + 传感器上下文注入** |
| 天气集成 | 无 | 部分 | **Open-Meteo 免费 API** |
| 场景联动 | 无 | 无 | **回家/离家/睡眠/节能 四模式** |
| 数据导出 | 无 | 部分 | **CSV + PDF 双格式** |
| 离线运行 | 有 | 部分 | **本地 SQLite + 模拟数据源** |

### 2.2 差异化优势

```
+----------------------------------------------------------+
| FIG 2.2  COMPETITIVE ADVANTAGE                           |
| [AI Chat] + [Weather] + [Scenes] + [Multi-Channel Push]  |
|      \           |          |              /              |
|       +----------+----------+-------------+               |
|                      |                                    |
|          [Dark Industrial Theme Dashboard]                |
+----------------------------------------------------------+
```

---

## 3. 功能设计

### 3.1 核心功能矩阵

```
+----------------------------------------------------------+
| FIG 3.1  CORE FEATURES                                   |
| [Monitor] [Alert] [History] [AI] [Weather] [Scene]       |
|     |        |        |      |      |        |           |
|     +--------+--------+------+------+--------+           |
|                         |                                |
|                [MVVM Architecture]                       |
|                         |                                |
|               [Room DB + Remote APIs]                    |
+----------------------------------------------------------+
```

### 3.2 实时温度监控（P0）

- **自定义圆弧温度计**: Canvas 绘制 -20°C ~ 80°C，四段渐变色（蓝→青→橙→红），500ms 动画指针
- **多路传感器卡片**: RecyclerView 横向滑动，显示传感器名称/温度/状态/SparkLine 迷你图
- **视图刷新**: SwipeRefreshLayout 手动刷新 + 500ms 定时自动刷新
- **设计系统**: Dark Industrial Tech — #0D1117 背景, #00D4AA CyberTeal 主色, #FF6B35 AlertOrange 强调

### 3.3 智能告警系统（P0）

```
+----------------------------------------------------------+
| FIG 3.3  ALERT FLOW                                      |
| Sensor Reading -> Level Calc -> Dedup Check              |
|     |               |            |                        |
|     v               v            v                        |
|  WARNING        CRITICAL    EMERGENCY                    |
|     |               |            |                        |
|     +-------+-------+------------+                        |
|             |                                             |
|      [DND Check] -> [Push Channels]                       |
|             |               |                             |
|      quiet hours     APP / SMS / WeChat                   |
+----------------------------------------------------------+
```

- **三级告警**: 预警(90%阈值) / 严重(触及阈值) / 紧急(超阈值>10%)
- **告警去重**: 同传感器 5 分钟内重复告警自动合并
- **免打扰**: 可配置静默时段（默认 22:00-07:00）
- **多渠道推送**: APP 通知 + 短信(模拟) + 微信(模拟)
- **告警管理**: 未处理/已处理标签页，按等级筛选，一键全部处理

### 3.4 历史数据分析（P0）

- **多传感器折线图**: MPAndroidChart + 时间桶采样（≤300点/线），杜绝卡顿
- **超阈值标记**: >35°C 数据点自动标红
- **统计指标**: 最高/最低/平均温度实时显示
- **数据导出**: CSV + PDF（含报告标题/时间/统计摘要）
- **Tooltip 悬浮**: 点击显示设备名/时间/温度

### 3.5 AI 温控助手（P1 亮点）

```
+----------------------------------------------------------+
| FIG 3.5  AI ASSISTANT CONTEXT ENGINE                     |
| [System Prompt] + [Live Sensor Data] + [Trend History]   |
|         |               |                |               |
|         +-------+-------+----------------+               |
|                 |                                        |
|         [Assembled Context]                              |
|                 |                                        |
|         [DeepSeek API Call]                              |
|                 |                                        |
|         [Natural Language Reply]                         |
+----------------------------------------------------------+
```

- **上下文注入**: 每次对话携 4 路传感器实时数据、活跃告警、温度趋势
- **联网大模型**: DeepSeek API
- **全局悬浮球**: 可拖动 AI 圆形按钮，吸附屏幕右边缘

### 3.6 场景联动模式（P1）

| 场景 | 高温阈值 | 低温阈值 | 效果 |
|------|---------|---------|------|
| 回家 | 35°C (可调) | 5°C (可调) | 标准监控 |
| 离家 | 40°C (可调) | -10°C (可调) | 放宽范围，节能 |
| 睡眠 | 28°C (可调) | 10°C (可调) | 收紧阈值，静音 |
| 节能 | 38°C (可调) | 2°C (可调) | 宽范围，减少制冷/制热 |

### 3.7 天气集成（P1）

- **API**: Open-Meteo（免费、无需 Key）
- **城市**: 20 个热门城市预置 + 地理编码 API 自动查询
- **错误降级**: API 失败时友好提示

---

## 4. 技术架构

### 4.1 整体架构

```
+----------------------------------------------------------+
| FIG 4.1  OVERALL ARCHITECTURE                            |
|                                                           |
|  [Dashboard] [Alert] [History] [Settings] [Chat] [Login]  |
|       |         |        |         |         |       |    |
|       +----+----+--------+---------+---------+-------+    |
|            |                                               |
|    [ViewModel Layer]  (LiveData + MVVM + Hilt DI)        |
|            |                                               |
|    [Repository Layer] (Sensor/Temp/Alert/User)            |
|            |                                               |
|    +-------+-------+                                       |
|    |               |                                       |
| [Room DB]    [Remote APIs]                                |
| (SQLite)     (DeepSeek + Open-Meteo + MQTT)              |
+----------------------------------------------------------+
```

### 4.2 技术选型

| 层级 | 技术方案 | 说明 |
|------|----------|------|
| **架构** | MVVM + LiveData + Repository | 生命周期感知 |
| **数据库** | Room (SQLite) | LiveData 自动更新 |
| **DI** | Hilt (Dagger) | 构造函数注入 |
| **图表** | MPAndroidChart | 多曲线叠加 + 采样 |
| **MQTT** | Eclipse Paho | QoS 0/1/2 支持 |
| **网络** | Retrofit2 + OkHttp3 | REST API |
| **AI** | DeepSeek API | 国产大模型 |
| **天气** | Open-Meteo API | 免费无 Key |
| **UI** | Material Design 3 | 深色工业风 |
| **加密** | EncryptedSharedPreferences | AES-256 |

### 4.3 数据流

```
+----------------------------------------------------------+
| FIG 4.3  DATA FLOW                                       |
|                                                           |
| [Mock Data] ---> [Room DB] ---> [LiveData] ---> [UI]     |
|      |                      ^                |           |
|      |                      |                |           |
| Generator              AlertCalc      Dashboard/Alert     |
|                                                           |
| [DeepSeek]  <--- ChatAssistantEngine                     |
| [Open-Meteo] <--- WeatherManager                         |
| [MQTT] <--- MqttClientManager (stub -> hardware)         |
+----------------------------------------------------------+
```

---

## 5. 创新亮点

### 5.1 六大亮点

```
+----------------------------------------------------------+
| FIG 5.1  INNOVATION HIGHLIGHTS                           |
| 1.AI Chat  2.Context Engine  3.Multi-Channel Alerts     |
| 4.Scene Auto  5.Weather Card  6.Dark Industrial UI       |
|           \          |          /                        |
|            +---------+---------+                         |
|                      |                                    |
|           [Unified Smart ThermoGuard]                     |
+----------------------------------------------------------+
```

### 5.2 对比分析

| 创新点 | 传统方式 | 本项目 | 提升 |
|--------|----------|--------|------|
| AI 辅助 | 无 | DeepSeek + 上下文注入 | 自然语言交互 |
| 告警体系 | 单级阈值 | 三级 + 去重 + 免打扰 + 多渠道 | 精准触达 |
| 可视化 | 简单列表 | 圆弧温度计 + SparkLine + 多曲线 | 专业感强 |
| 场景联动 | 手动逐一调 | 四模式一键切换 | 4x 效率 |
| 天气感知 | 无 | 免费 API + 全国城市 | 辅助决策 |
| 设计 | 传统工业 | Dark Industrial Tech | OLED友好 |

---

## 6. 开发里程碑

| 阶段 | 周期 | 目标 | 状态 |
|------|------|------|------|
| **M1** | 1-2周 | MVVM 架构、Room、Hilt | ✅ |
| **M2** | 3-5周 | 仪表盘、告警、通知 | ✅ |
| **M3** | 6-7周 | 历史图表、CSV/PDF | ✅ |
| **M4** | 8-9周 | DeepSeek AI、天气 API | ✅ |
| **M5** | 10-11周 | 场景联动、阈值配置 | ✅ |
| **M6** | 12-13周 | Windows 桌面版、服务端 | ✅ |
| **M7** | 14-15周 | 签名、README、GitHub 发布 | 🔲 |
| **M8** | 16周 | MQTT + ESP32 硬件 | 🔲 |

---

## 7. 风险与对策

| 风险 | 等级 | 对策 |
|------|------|------|
| MQTT 断连 | 高 | 本地缓冲 + 恢复补发 |
| AI API 失败 | 中 | 错误提示 + 离线引导 |
| 图表性能 | 中 | 时间桶采样 + 同步查询 |
| 权限变更 | 低 | 关注 Android 更新 |

---

## 8. 验收标准

| 指标 | 目标 |
|------|------|
| 仪表盘刷新 | < 500ms |
| 图表渲染 | < 300ms |
| 内存占用 | < 150MB |
| APK 体积 | < 25MB |
| 最低兼容 | API 24 |
| AI 响应 | < 5s |
| 密码加密 | AES-256-GCM |

---

## 附录 A. API 接口规范

### DeepSeek AI

```
POST https://api.deepseek.com/v1/chat/completions
Authorization: Bearer {KEY}
Body: { "model": "deepseek-chat", "messages": [...], "temperature": 0.7 }
```

### Open-Meteo 天气

```
GET https://api.open-meteo.com/v1/forecast?latitude=39.9&longitude=116.4&current_weather=true
```

### 数据同步

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/sensors` | 传感器列表 |
| POST | `/api/temperature/batch` | 批量上传温度 |
| GET | `/api/temperature/history` | 拉取历史数据 |
| POST | `/api/alerts/upload` | 上传告警 |

---

## 附录 B. 数据结构

```sql
CREATE TABLE sensor_config (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sensor_name TEXT NOT NULL,
    high_threshold REAL DEFAULT 35.0,
    low_threshold REAL DEFAULT 5.0,
    is_active INTEGER DEFAULT 1
);

CREATE TABLE temperature_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sensor_id INTEGER NOT NULL,
    temperature REAL NOT NULL,
    recorded_at INTEGER NOT NULL
);

CREATE TABLE alert_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sensor_id INTEGER NOT NULL,
    alert_level TEXT NOT NULL,
    alert_type TEXT NOT NULL,
    current_temp REAL NOT NULL,
    is_handled INTEGER DEFAULT 0,
    created_at INTEGER NOT NULL
);
```

## 附录 C. 参考资料

- Material Design 3: https://m3.material.io/
- MPAndroidChart: https://github.com/PhilJay/MPAndroidChart
- DeepSeek API: https://platform.deepseek.com/api-docs
- Open-Meteo: https://open-meteo.com/en/docs
- Eclipse Paho: https://www.eclipse.org/paho/

---

**版本变更记录**

| 版本 | 日期 | 变更 |
|------|------|------|
| v1.0 | 2026-05-11 | 初始版本 |
| v2.0 | 2026-05-13 | 参照专业 PRD 格式重构：ASCII 架构图、竞品对比、创新亮点矩阵、验收标准、API 契约 |
