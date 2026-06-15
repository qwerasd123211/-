# ThermoGuard 智能温控监控系统

<p align="center">
  <img src="https://img.shields.io/badge/version-2.0-00D4AA?style=for-the-badge" alt="Version 2.0">
  <img src="https://img.shields.io/badge/platform-Android%20%7C%20Windows%20%7C%20Web-FF6B35?style=for-the-badge" alt="Platform">
  <img src="https://img.shields.io/badge/license-MIT-blue?style=for-the-badge" alt="License MIT">
</p>

<p align="center">
  <b>🌡️ 实时监控 · 🚨 智能告警 · 🤖 AI 助手 · 📊 数据分析 · 🌤️ 天气感知 · 🎬 场景联动</b>
</p>

---

## 📖 项目简介

**ThermoGuard** 是一套多端智能温控监控系统，覆盖 Android 移动端、Node.js 服务端和 Java 桌面端三大平台。系统以 **实时温度采集** 为核心，集成 **三级智能告警**、**DeepSeek AI 温控助手**、**多传感器历史数据分析**、**场景联动模式** 和 **天气感知** 等能力，为工业实验室、仓储环境和个人用户提供一站式的温度监控解决方案。

### 核心痛点解决

| 痛点 | 传统方案 | ThermoGuard |
|------|----------|-------------|
| 监控盲区 | 人工巡检，间隔长 | 500ms 实时刷新，4 路传感器并行 |
| 告警单一 | 仅本地声光报警 | 三级分级 + 去重 + 免打扰 + 多渠道推送 |
| 数据沉睡 | 历史数据不分析 | 时间桶采样 + 趋势图 + CSV/PDF 导出 |
| 缺乏智能 | 依赖人工经验 | DeepSeek AI 上下文注入，自然语言交互 |
| 操作门槛高 | 界面复杂 | Material Design 3 深色工业风，零学习成本 |

---

## 🏗️ 项目结构

```
温控大作业/
├── ThermoGuard/                  # 📱 Android 客户端 (Java + MVVM)
│   ├── app/
│   │   ├── build.gradle          # 编译配置 (SDK 34, Hilt, Room, Retrofit)
│   │   └── src/main/java/com/thermoguard/app/
│   │       ├── ai/               # 🤖 DeepSeek AI 对话引擎
│   │       ├── data/
│   │       │   ├── local/        # Room 数据库 (DAO + Entity + Converter)
│   │       │   └── remote/       # Retrofit API + MQTT 客户端
│   │       ├── di/               # Hilt 依赖注入模块
│   │       ├── repository/       # 数据仓库层
│   │       ├── service/          # 后台服务 (监控/通知/语音/悬浮球)
│   │       ├── ui/               # 界面层 (仪表盘/告警/历史/聊天/场景/登录/语音/AR)
│   │       ├── viewmodel/        # MVVM ViewModel 层
│   │       ├── util/             # 工具类 (告警计算/温度转换/CSV导出/能耗统计)
│   │       └── widget/           # 自定义控件 (SparkLine/滚动计数器/脉冲边框)
│   └── build.gradle              # 项目级 Gradle (Hilt 2.51.1)
│
├── ThermoGuard-Server/           # 🖥️ Node.js 服务端
│   ├── server-mysql.js           # 主服务入口 (Express + MySQL + JWT)
│   ├── server-sqlite.js          # SQLite 轻量版
│   ├── setup-db.sql              # MySQL 建表脚本 (8 张核心表)
│   ├── populate-data.js          # 模拟数据填充脚本
│   ├── package.json              # 依赖配置
│   ├── Dockerfile                # Docker 镜像
│   └── docker-compose.yml        # Docker 编排 (MySQL 8.0 + Node)
│
├── ThermoGuard-Desktop/          # 🖧 Java 桌面客户端
│   └── src/main/java/com/thermoguard/desktop/
│       ├── MainWindow.java       # 主窗口 (JFrame + JTabbedPane)
│       ├── data/
│       │   ├── DatabaseHelper.java    # SQLite 本地数据库
│       │   └── MockDataGenerator.java # 模拟数据生成
│       └── ui/
│           ├── DashboardPanel.java    # 仪表盘面板
│           ├── AlertPanel.java        # 告警中心面板
│           ├── HistoryPanel.java      # 历史数据面板
│           └── SettingsPanel.java     # 设置面板
│
├── ThermoGuard_PRD.md            # 📋 产品需求文档 (v2.0)
├── ER图-ThermoGuard.md            # 🗃️ 数据库 ER 图 (Mermaid)
└── README.md                     # 本文件
```

---

## ✨ 功能特性

### 📱 Android 客户端

#### 🔴 实时温度监控
- **自定义圆弧温度计** — Canvas 绘制 -20°C ~ 80°C 量程，蓝→青→橙→红四段渐变色，500ms 平滑动画指针
- **多路传感器卡片** — RecyclerView 横向滑动，每张卡片展示传感器名称、当前温度、在线状态、SparkLine 迷你趋势图
- **自动刷新** — SwipeRefreshLayout 手动刷新 + 500ms 定时自动轮询
- **模拟数据源** — `MockDataGenerator` 生成 4 路传感器（客厅 / 卧室 / 厨房 / 仓库）的逼真温度波动

#### 🚨 智能告警系统
- **三级分级告警** — 🟡 预警（90% 阈值）→ 🟠 严重（触及阈值）→ 🔴 紧急（超阈值 >10%）
- **告警去重** — 同一传感器 5 分钟内重复告警自动合并，避免告警风暴
- **免打扰模式** — 可配置静默时段（默认 22:00-07:00），安静时间不打扰
- **多渠道推送** — App 本地通知 + 短信模拟 + 微信模拟，告警不遗漏
- **告警管理** — 未处理 / 已处理标签页，按等级筛选，一键全部处理

#### 📊 历史数据分析
- **多曲线叠加** — MPAndroidChart 折线图，展示 4 路传感器历史温度
- **时间桶采样** — 智能降采样至 ≤300 点/线，海量数据不卡顿
- **超阈值标记** — 超过 35°C 的数据点自动红色高亮
- **统计指标** — 最高 / 最低 / 平均温度实时计算展示
- **数据导出** — CSV 格式（原始数据）+ PDF 格式（含报告标题、时间、统计摘要）
- **Tooltip 悬浮** — 点击数据点显示传感器名 / 时间 / 精确温度

#### 🤖 AI 温控助手
- **DeepSeek 大模型驱动** — 国产大模型，自然语言交互
- **上下文注入引擎** — 每次对话自动携带 4 路传感器实时数据 + 活跃告警列表 + 温度趋势摘要
- **全局悬浮球** — 可拖动的 AI 圆形按钮，吸附屏幕右边缘，随时随地唤起对话
- **温控专家知识** — 预设系统提示词，角色定位为专业温控顾问

#### 🎬 场景联动模式

| 场景 | 高温阈值 | 低温阈值 | 适用场景 |
|------|---------|---------|----------|
| 🏠 回家 | 35°C (可调) | 5°C (可调) | 日常标准监控 |
| 🚗 离家 | 40°C (可调) | -10°C (可调) | 放宽范围，节能模式 |
| 😴 睡眠 | 28°C (可调) | 10°C (可调) | 收紧阈值，自动静音 |
| ⚡ 节能 | 38°C (可调) | 2°C (可调) | 宽范围，减少制冷/制热 |

#### 🌤️ 天气集成
- **Open-Meteo API** — 免费、无需 API Key 的天气预报服务
- **多城市支持** — 20+ 热门城市预置 + 地理编码自动查询
- **错误降级** — API 失败时优雅降级，友好提示用户

#### 🎤 语音控制
- **语音识别** — `VoiceRecognitionService` 支持语音指令导航
- **语音导航** — `VoiceNavigator` 语音跳转各功能页面
- **悬浮球服务** — `VoiceFloatService` 保持后台语音监听

#### 🎨 设计系统
- **Dark Industrial Tech** 深色工业风主题
- 背景色 `#0D1117` | 主色调 CyberTeal `#00D4AA` | 强调色 AlertOrange `#FF6B35`
- 自定义控件：`SparkLineView` 迷你趋势图、`ScrollCounterView` 数字滚动、`AlertPulseBorder` 告警脉冲动画
- Material Design 3 组件体系

---

### 🖥️ Node.js 服务端

#### 核心能力
- **RESTful API** — Express 4.21 构建，完整的传感器、温度、告警、场景、共享组 CRUD
- **JWT 认证** — 注册 / 登录颁发 Token，中间件拦截鉴权
- **双数据库支持** — MySQL（生产环境）+ SQLite（开发/轻量部署）
- **速率限制** — 每 IP 每分钟 60 次请求，防滥用
- **请求日志** — Morgan 中间件记录所有 API 调用
- **跨域支持** — CORS 开放，支持多端接入

#### 数据库表结构 (8 张核心表)

| 表名 | 说明 | 核心字段 |
|------|------|---------|
| `users` | 用户表 | id, username, password_hash, role |
| `sensor_config` | 传感器配置 | id, user_id, sensor_name, location, high/low_threshold |
| `temperature_log` | 温度记录 | id, sensor_id, temperature, humidity, battery_level, signal_strength |
| `alert_log` | 告警记录 | id, sensor_id, alert_level, alert_type, current_temp, is_handled |
| `scenario_config` | 场景配置 | id, scenario_name, high/low_threshold |
| `shared_group` | 共享组 | id, group_name, invite_code, created_by |
| `group_member` | 组成员 | id, group_id, user_id, role |
| `sync_record` | 同步记录 | id, user_id, device_id, last_sync_at, last_push_at |

#### Docker 部署
- `Dockerfile` — Node.js 应用镜像
- `docker-compose.yml` — MySQL 8.0 + Node 一键编排启动

---

### 🖧 Java 桌面客户端

- **FlatLaf Dark** 现代深色主题，专业工业感
- **JTabbedPane** 四标签页：仪表盘 / 告警中心 / 历史数据 / 设置
- 内置 SQLite 本地存储 + 模拟数据生成器
- 窗口 1100×750，最低 900×600，居中显示
- 字体：Microsoft YaHei（微软雅黑）

---

## 🧱 技术架构

```
┌──────────────────────────────────────────────────────────────┐
│                     ThermoGuard 整体架构                       │
├──────────────────────────────────────────────────────────────┤
│                                                              │
│   ┌──────────┐   ┌──────────────┐   ┌──────────────────┐    │
│   │ Android  │   │  Desktop     │   │   第三方 API      │    │
│   │ 客户端   │   │  客户端      │   │  DeepSeek · 天气  │    │
│   └────┬─────┘   └──────┬───────┘   └────────┬─────────┘    │
│        │                │                     │              │
│        └────────────────┼─────────────────────┘              │
│                         │                                    │
│                    ┌────┴─────┐                              │
│                    │  RESTful │                              │
│                    │   API    │                              │
│                    └────┬─────┘                              │
│                         │                                    │
│              ┌──────────┴──────────┐                         │
│              │   Node.js 服务端     │                         │
│              │  Express + JWT      │                         │
│              └──────────┬──────────┘                         │
│                         │                                    │
│              ┌──────────┴──────────┐                         │
│              │    MySQL / SQLite   │                         │
│              │    数据持久层       │                         │
│              └─────────────────────┘                         │
│                                                              │
└──────────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────────┐
│                  Android MVVM 分层架构                        │
├──────────────────────────────────────────────────────────────┤
│                                                              │
│  ┌────────────┐  ┌────────────┐  ┌────────────┐             │
│  │ Dashboard  │  │   Alert    │  │  History   │   ...       │
│  │   Fragment │  │  Fragment  │  │  Fragment  │             │
│  └─────┬──────┘  └──────┬─────┘  └──────┬─────┘             │
│        │                │               │                    │
│  ┌─────┴──────┐  ┌──────┴─────┐  ┌──────┴─────┐             │
│  │ Dashboard  │  │   Alert    │  │  History   │             │
│  │ ViewModel  │  │ ViewModel  │  │ ViewModel  │             │
│  └─────┬──────┘  └──────┬─────┘  └──────┬─────┘             │
│        │                │               │                    │
│  ┌─────┴────────────────┴───────────────┴─────┐             │
│  │           Repository Layer                  │             │
│  │    (Sensor / Temp / Alert / User / Chat)    │             │
│  └────────────────┬────────────────────────────┘             │
│                   │                                          │
│  ┌────────────────┴────────────────────────────┐             │
│  │    Room DB (本地)  │  Remote APIs (网络)     │             │
│  │    SQLite + LiveData │  Retrofit + MQTT      │             │
│  └──────────────────────────────────────────────┘             │
│                                                              │
└──────────────────────────────────────────────────────────────┘
```

### 技术选型一览

| 层级 | Android 端 | 服务端 | 桌面端 |
|------|-----------|--------|--------|
| **语言** | Java 11 | JavaScript (Node.js) | Java 11 |
| **架构** | MVVM + LiveData | MVC (Express) | MVC (Swing) |
| **数据库** | Room (SQLite) | MySQL / SQLite | SQLite (JDBC) |
| **DI** | Hilt (Dagger) | — | — |
| **网络** | Retrofit2 + OkHttp3 | Express 4.21 | — |
| **图表** | MPAndroidChart | — | JFreeChart (可选) |
| **AI** | DeepSeek API | — | — |
| **MQTT** | Eclipse Paho | — | — |
| **加密** | EncryptedSharedPreferences | bcryptjs | — |
| **UI** | Material Design 3 | — | FlatLaf Dark |

---

## 🚀 快速开始

### 前置要求

| 组件 | 版本要求 |
|------|---------|
| JDK | 11+ |
| Android Studio | Hedgehog (2023.1.1) 或更高 |
| Node.js | 18+ |
| MySQL | 8.0+ (生产环境) 或使用内置 SQLite |
| Docker | 可选（容器化部署） |

### 1. Android 客户端构建

```bash
# 克隆仓库
git clone https://github.com/qwerasd123211/-.git
cd ThermoGuard

# 用 Android Studio 打开 ThermoGuard/ 目录
# 或命令行构建：
./gradlew assembleDebug        # Debug 版本
./gradlew assembleRelease      # Release 版本 (需配置签名)
```

**编译配置：**
- `compileSdk`: 34
- `minSdk`: 24 (Android 7.0)
- `targetSdk`: 34
- `versionName`: 1.0.0

**注意事项：**
- DeepSeek API Key 需在应用设置中配置
- 模拟数据在首次启动时由 `MockDataGenerator` 自动生成
- Release 构建需设置环境变量 `KEYSTORE_PASSWORD` 和 `KEY_PASSWORD`

### 2. 服务端部署

#### 方式一：直接运行 (开发环境，使用 SQLite)

```bash
cd ThermoGuard-Server
npm install
npm start              # 启动 SQLite 版本，端口 3000
```

#### 方式二：MySQL 模式 (生产环境)

```bash
cd ThermoGuard-Server

# 1. 创建 MySQL 数据库
mysql -u root -p < setup-db.sql

# 2. 配置环境变量 (.env)
cat > .env << EOF
DB_HOST=localhost
DB_PORT=3306
DB_USER=root
DB_PASSWORD=你的密码
DB_NAME=thermoguard
JWT_SECRET=你的密钥
PORT=3000
EOF

# 3. 启动
npm run start-mysql

# 4. (可选) 填充模拟数据
npm run populate
```

#### 方式三：Docker 一键部署

```bash
cd ThermoGuard-Server
docker-compose up -d
# 启动 MySQL 8.0 + Node.js 服务，访问 http://localhost:3000
```

**服务健康检查：**
```bash
curl http://localhost:3000/api/health
# 返回: {"status":"ok"}
```

### 3. 桌面客户端运行

```bash
cd ThermoGuard-Desktop

# 使用 Maven 或 Gradle 构建并运行
# (推荐在 IntelliJ IDEA 中直接运行 MainWindow.main())
```

桌面端启动后自动初始化本地 SQLite 数据库，并启动模拟数据生成器。

---

## 📡 API 接口概览

### 认证模块

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/api/auth/register` | 用户注册 | 否 |
| POST | `/api/auth/login` | 用户登录，返回 JWT | 否 |

### 传感器管理

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/api/sensors` | 获取传感器列表 | JWT |
| POST | `/api/sensors` | 添加传感器 | JWT |

### 温度数据

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/api/temperature/batch` | 批量上传温度记录 | JWT |
| GET | `/api/temperature/history` | 查询历史温度（支持时间范围） | JWT |

### 告警管理

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/api/alerts/upload` | 上传告警记录 | JWT |
| GET | `/api/alerts` | 查询告警列表 | JWT |
| PUT | `/api/alerts/:id/handle` | 处理指定告警 | JWT |

### 场景配置

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/api/scenarios` | 获取场景列表 | JWT |
| POST | `/api/scenarios` | 创建/更新场景 | JWT |

### 共享组

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/api/groups` | 获取共享组列表 | JWT |
| POST | `/api/groups` | 创建共享组 | JWT |
| POST | `/api/groups/join` | 通过邀请码加入组 | JWT |
| GET | `/api/shared/temperature` | 查看组内共享温度 | JWT |

### 认证方式

所有需认证的接口在请求头中携带：
```
Authorization: Bearer <JWT_TOKEN>
```

### 速率限制

- 每 IP 每分钟最多 60 次请求
- 超出限制返回 `429 Too Many Requests`

---

## 🗃️ 数据库 ER 关系

```
┌──────────┐     ┌─────────────────┐     ┌──────────────────┐
│  users   │────→│ sensor_config   │────→│ temperature_log  │
│          │     │                 │     │                  │
│  id (PK) │     │ id (PK)        │     │ id (PK)          │
│  username│     │ user_id (FK)   │     │ sensor_id (FK)   │
│  password│     │ sensor_name    │     │ temperature      │
│  role    │     │ location       │     │ humidity         │
└──────────┘     │ high_threshold │     │ battery_level    │
     │           │ low_threshold  │     │ signal_strength  │
     │           └─────────────────┘     └──────────────────┘
     │                    │
     │           ┌────────┴────────┐
     │           │  alert_log      │
     │           │                 │
     │           │ id (PK)        │
     │           │ sensor_id (FK) │
     │           │ alert_level    │
     │           │ alert_type     │
     │           │ current_temp   │
     └──────────→│ is_handled     │
                 └─────────────────┘

┌──────────────────┐     ┌─────────────────┐
│  shared_group    │────→│ group_member    │
│  id (PK)         │     │ id (PK)         │
│  group_name      │     │ group_id (FK)   │
│  invite_code     │     │ user_id (FK)    │
│  created_by (FK) │     │ role            │
└──────────────────┘     └─────────────────┘

┌──────────────────┐     ┌──────────────────┐
│ scenario_config  │     │  sync_record     │
│  id (PK)         │     │  id (PK)         │
│  scenario_name   │     │  user_id (FK)    │
│  high_threshold  │     │  device_id       │
│  low_threshold   │     │  last_sync_at    │
└──────────────────┘     └──────────────────┘
```

> 详细 ER 图（Mermaid 格式）见 [ER图-ThermoGuard.md](ER图-ThermoGuard.md)

---

## 📸 项目截图

<div align="center">

> 📱 截图位置 — 请替换为实际截图

| 仪表盘 | 告警中心 | 历史数据 |
|:------:|:--------:|:--------:|
| ![仪表盘](screenshots/dashboard.png) | ![告警](screenshots/alert.png) | ![历史](screenshots/history.png) |

| AI 助手 | 场景联动 | 桌面客户端 |
|:------:|:--------:|:----------:|
| ![AI](screenshots/chat.png) | ![场景](screenshots/scenario.png) | ![桌面](screenshots/desktop.png) |

</div>

---

## 📚 项目文档

| 文档 | 说明 |
|------|------|
| [ThermoGuard_PRD.md](ThermoGuard_PRD.md) | 产品需求文档 v2.0 — 含架构图、竞品对比、功能矩阵、API 契约 |
| [ER图-ThermoGuard.md](ER图-ThermoGuard.md) | 数据库 ER 图（Mermaid 格式，10 张表详细关系） |
| [考核报告1-答辩报告.md](考核报告1-答辩报告.md) | 项目答辩报告 |
| [考核报告2-个人报告_张顺.md](考核报告2-个人报告_张顺.md) | 个人开发报告 |
| [考核报告3-小组报告.md](考核报告3-小组报告.md) | 小组协作报告 |
| [考核报告4-项目报告.md](考核报告4-项目报告.md) | 完整项目报告 |

---

## 🗺️ 开发里程碑

| 阶段 | 目标 | 状态 |
|------|------|:----:|
| M1 | MVVM 架构 + Room + Hilt 基础设施搭建 | ✅ |
| M2 | 仪表盘 + 告警系统 + 通知推送 | ✅ |
| M3 | MPAndroidChart 历史图表 + CSV/PDF 导出 | ✅ |
| M4 | DeepSeek AI 助手 + Open-Meteo 天气集成 | ✅ |
| M5 | 场景联动 + 阈值配置 + 语音控制 | ✅ |
| M6 | Windows 桌面版 + Node.js 服务端 + Docker | ✅ |
| M7 | 签名打包 + README + GitHub 发布 | 🔲 |
| M8 | MQTT + ESP32 硬件对接 | 🔲 |

---

## 🏆 创新亮点

| 创新点 | 传统方案 | ThermoGuard |
|--------|----------|-------------|
| 🤖 **AI 辅助** | 无 | DeepSeek + 传感器上下文注入，自然语言交互 |
| 🚨 **告警体系** | 单级阈值 | 三级分级 + 去重 + 免打扰 + 多渠道推送 |
| 📊 **可视化** | 简单列表 | 圆弧温度计 + SparkLine + 多曲线叠加 |
| 🎬 **场景联动** | 手动逐一调节 | 回家/离家/睡眠/节能 一键切换 |
| 🌤️ **天气感知** | 无 | Open-Meteo 免费 API + 全国城市 |
| 🎨 **设计** | 传统工业风 | Dark Industrial Tech，OLED 屏幕友好 |

---

## 🛠️ 技术栈速览

<p align="center">
  <img src="https://img.shields.io/badge/Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Java-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/Node.js-339933?style=flat-square&logo=nodedotjs&logoColor=white" alt="Node.js">
  <img src="https://img.shields.io/badge/Express-000000?style=flat-square&logo=express&logoColor=white" alt="Express">
  <img src="https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL">
  <img src="https://img.shields.io/badge/SQLite-003B57?style=flat-square&logo=sqlite&logoColor=white" alt="SQLite">
  <img src="https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white" alt="Docker">
  <img src="https://img.shields.io/badge/Hilt-FF5722?style=flat-square&logo=dagger&logoColor=white" alt="Hilt">
  <img src="https://img.shields.io/badge/Retrofit-48B983?style=flat-square&logo=square&logoColor=white" alt="Retrofit">
  <img src="https://img.shields.io/badge/DeepSeek-4D6BFE?style=flat-square&logo=openai&logoColor=white" alt="DeepSeek">
  <img src="https://img.shields.io/badge/MQTT-660066?style=flat-square&logo=eclipsemosquitto&logoColor=white" alt="MQTT">
</p>

---

## 👥 开发团队

- **项目名称**: ThermoGuard 智能温控监控系统
- **开发周期**: 2026 年 3 月 — 2026 年 6 月
- **课程**: 移动应用开发

---

## 📄 许可

本项目基于 [MIT License](LICENSE) 开源。

---

<p align="center">
  <b>ThermoGuard</b> — 让温度监控更智能 🌡️
</p>
