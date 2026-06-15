# AGENTS.md - ThermoGuard 温控项目

## 语言规则

**全程使用中文进行思考、规划、编码和交流。** 包括：
- 内部思考和分析用中文
- 代码注释用中文
- 计划和文档用中文
- 用户交流和回复用中文
- 工具调用描述用中文

例外：代码本身（变量名、类名、方法名、关键字）、配置文件键名、技术标识符、命令行参数、git 命令保持原样。

## 项目概述

ThermoGuard 是智能温控监控系统，包含三个子项目：
- `ThermoGuard/` — Android 客户端
- `ThermoGuard-Server/` — Node.js 后端（server-mysql.js 是主文件）
- `ThermoGuard-Desktop/` — Java 桌面客户端

## Android 项目关键信息

- 包名：`com.thermoguard.app`
- 编译 SDK：34，最低 SDK：24
- 使用 Hilt 依赖注入、Room 数据库、Retrofit 网络、MVVM 架构
- 模拟数据由 `MockDataGenerator` 生成（4 个传感器：客厅/卧室/厨房/仓库）
- 告警系统：`AlertLevelCalculator` → `TempMonitorService` → `AlertNotificationService` + `AlertSoundPlayer`
- AI 助手：`ChatAssistantEngine` 调用 DeepSeek API
