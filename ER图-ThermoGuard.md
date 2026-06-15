# ThermoGuard 多端智能温控监控系统 ER 图

> 说明：本 ER 图以后端 `ThermoGuard-Server/server-mysql.js` 与 `setup-db.sql` 的云端数据库为主，补充 Android Room 本地数据库中独有的 `energy_log`、`user_habit_log` 两张扩展表。

```mermaid
erDiagram
    USERS ||--o{ SENSOR_CONFIG : "拥有"
    USERS ||--o{ TEMPERATURE_LOG : "上传"
    USERS ||--o{ ALERT_LOG : "产生"
    USERS ||--o{ SYNC_RECORD : "同步设备"
    USERS ||--o{ SHARED_GROUP : "创建"
    USERS ||--o{ GROUP_MEMBER : "加入"

    SENSOR_CONFIG ||--o{ TEMPERATURE_LOG : "采集记录"
    SENSOR_CONFIG ||--o{ ALERT_LOG : "触发告警"

    SHARED_GROUP ||--o{ GROUP_MEMBER : "包含成员"
    SCENARIO_CONFIG }o..o{ SENSOR_CONFIG : "批量应用阈值"

    USERS {
        int id PK "用户ID"
        varchar username UK "用户名"
        varchar password_hash "密码哈希"
        varchar role "角色：admin/user"
        bigint created_at "创建时间"
    }

    SENSOR_CONFIG {
        int id PK "传感器ID"
        int user_id FK "所属用户"
        varchar sensor_name "传感器名称"
        varchar location "安装位置"
        varchar device_mac "设备MAC"
        double high_threshold "高温阈值"
        double low_threshold "低温阈值"
        tinyint is_active "是否启用"
        bigint created_at "创建时间"
    }

    TEMPERATURE_LOG {
        int id PK "记录ID"
        int sensor_id FK "传感器ID"
        int user_id FK "上传用户"
        double temperature "温度"
        double humidity "湿度"
        double battery_level "电量"
        int signal_strength "信号强度"
        bigint recorded_at "采集时间"
    }

    ALERT_LOG {
        int id PK "告警ID"
        int sensor_id FK "传感器ID"
        int user_id FK "所属用户"
        varchar alert_level "告警级别"
        varchar alert_type "告警类型"
        double current_temp "当前温度"
        double threshold_temp "触发阈值"
        tinyint is_handled "是否处理"
        bigint handled_at "处理时间"
        varchar handled_by "处理人"
        bigint created_at "告警时间"
    }

    SCENARIO_CONFIG {
        int id PK "场景ID"
        varchar scenario_name "场景编码"
        varchar display_name "场景名称"
        double high_threshold "高温阈值"
        double low_threshold "低温阈值"
        tinyint is_active "是否启用"
        bigint created_at "创建时间"
    }

    SHARED_GROUP {
        int id PK "共享组ID"
        varchar group_name "组名"
        varchar invite_code UK "邀请码"
        int created_by FK "创建者用户ID"
        bigint created_at "创建时间"
    }

    GROUP_MEMBER {
        int id PK "成员记录ID"
        int group_id FK "共享组ID"
        int user_id FK "用户ID"
        varchar role "组内角色"
        bigint joined_at "加入时间"
    }

    SYNC_RECORD {
        int id PK "同步记录ID"
        int user_id FK "用户ID"
        varchar device_id "设备ID"
        bigint last_sync_at "最后拉取时间"
        bigint last_push_at "最后推送时间"
    }

    ENERGY_LOG {
        int id PK "能耗记录ID"
        varchar device_name "设备名称"
        double power_watts "功率"
        double duration_min "使用时长"
        double consumption_kwh "耗电量"
        double carbon_kg "碳排放"
        varchar recorded_date "记录日期"
    }

    USER_HABIT_LOG {
        int id PK "习惯记录ID"
        varchar action_type "操作类型"
        double target_temp "目标温度"
        int hour_of_day "小时"
        int day_of_week "星期"
        double outdoor_temp "室外温度"
        bigint timestamp "记录时间"
    }
```

## 关系说明

- `users` 是系统用户主表，登录、JWT 鉴权和数据隔离都围绕用户展开。
- `sensor_config` 保存每个用户的传感器配置，一个用户可以拥有多个传感器。
- `temperature_log` 是核心业务数据表，记录传感器采集到的温度、湿度、电量和信号强度。
- `alert_log` 保存告警记录，由传感器温度超过阈值后产生。
- `scenario_config` 保存回家、离家、睡眠、节能等场景阈值，可批量影响传感器阈值。
- `shared_group` 与 `group_member` 组成共享组功能，用户通过邀请码加入同一组后，可以查看组内共享温度和告警数据。
- `sync_record` 用于记录 App 或其他客户端的同步状态。
- `energy_log`、`user_habit_log` 主要来自 Android 本地 Room 数据库，是能耗统计和用户习惯分析的扩展数据。

