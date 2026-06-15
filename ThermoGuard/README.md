# ThermoGuard 智能温控监控系统

Android 端智能温度监控系统，支持实时监控、智能告警、历史分析、AI 对话与场景联动。

## 功能特性

| 模块 | 功能 |
|------|------|
| 仪表盘 | 圆弧温度计 + 传感器卡片 + 实时趋势图 + 天气卡片 + 场景按钮 |
| 告警中心 | 三级告警（预警/严重/紧急）+ 去重 + 免打扰 + 多渠道推送 |
| 历史数据 | 多传感器折线图 + 时间范围筛选 + 数据采样 + CSV导出 |
| AI 助手 | 基于 DeepSeek 大模型的智能对话 + 实时传感器上下文注入 |
| 场景联动 | 回家/离家/睡眠/节能四种模式一键切换 |
| 用户系统 | 注册/登录 + 用户中心 + 密码加密存储 |

## 技术栈

- **语言**: Java 11
- **架构**: MVVM (ViewModel + LiveData + Repository)
- **数据库**: Room (SQLite)
- **图表**: MPAndroidChart
- **网络**: Retrofit2 + OkHttp3
- **DI**: Hilt (Dagger)
- **UI**: Material Design 3 + 深色工业科技风
- **AI**: DeepSeek API (在线聊天)
- **天气**: Open-Meteo API (免费，无需Key)

## 设计风格

**Dark Industrial Tech（深色工业科技风）**

| 颜色 | 值 | 用途 |
|------|-----|------|
| CyberTeal | `#00D4AA` | 主色调、安全状态 |
| AlertOrange | `#FF6B35` | 告警强调 |
| DangerRed | `#FF4444` | 严重告警 |
| IceBlue | `#58A6FF` | 低温提示 |
| DeepDark | `#0D1117` | 背景 |
| DarkSurface | `#161B22` | 卡片/面板 |

## 项目结构

```
com.thermoguard.app/
├── ai/                    # AI 引擎
├── data/
│   ├── local/             # Room 数据库、DAO、Entity
│   ├── remote/            # 天气 API、聊天 API
│   └── mock/              # 模拟数据生成器
├── di/                    # Hilt 依赖注入模块
├── repository/            # 数据仓库层
├── service/               # 前台服务、通知服务
├── ui/                    # 界面层
│   ├── adapter/           # RecyclerView 适配器
│   ├── alert/             # 告警中心
│   ├── chat/              # AI 聊天
│   ├── dashboard/         # 仪表盘
│   ├── history/           # 历史数据
│   ├── login/             # 登录/用户中心
│   ├── scenario/          # 场景模式
│   └── settings/          # 设置
├── util/                  # 工具类
├── viewmodel/             # ViewModel
└── widget/                # 自定义控件
```

## 构建步骤

1. 用 Android Studio (Hedgehog 2023.1+) 打开项目
2. 等待 Gradle 同步完成
3. 选择 `app` 模块 → Run

### 生成发布 APK

```bash
./gradlew assembleRelease
```

APK 位于 `app/build/outputs/apk/release/`

### AI 助手配置

1. 申请 DeepSeek API Key: https://platform.deepseek.com
2. 打开 App → 点击 AI 悬浮球 → 首次弹窗输入 Key

### 天气功能

默认使用 Open-Meteo 免费 API，无需配置。点击仪表盘天气卡片选择城市即可。

## 截图

> 在 Android 模拟器或真机上运行 App，截取以下页面截图放入 `screenshots/` 目录：
>
> - 仪表盘（温度计 + 传感器卡片 + 天气）
> - 告警中心（告警列表 + 级别筛选）
> - 历史数据（多曲线折线图）
> - AI 助手（对话界面）
>
> 然后在下方引用：
> `![](screenshots/dashboard.png)`

## 下载

前往 [Releases](../../releases) 页面下载最新 APK，或自行构建：

```bash
git clone https://github.com/<your-username>/ThermoGuard.git
cd ThermoGuard
./gradlew assembleRelease
```

## 许可证

MIT License
