# 智汇空间 · 校园科创实训资产调度平台

> 面向高校的一体化科创实训资源调度平台：**场馆预约 + 实训设备申领借还 + 科创活动公告 + 统计监管**，服务学生 / 社团 / 管理员的资源调度与审批场景，可用于科创比赛、大创项目、软件著作权申报与求职简历展示。

---

## ✨ 功能一览

| 模块 | 内容 |
|------|------|
| **用户与权限** | 注册 / 登录（JWT 鉴权）、角色区分（学生 / 管理员）、个人登录态 |
| **场馆预约** | 场馆列表、**关键词搜索 / 类型筛选**、**资源分级**（普通 / 重要 / 核心）、日历选时段、用途 / 人数 / 科创项目名、**防重复预约**、审批、**二维码签到**、**过期提示**、**取消原因留痕** |
| **实训设备调度** | 设备库（编号 / 数量 / 可借数）、申领、审批、**借还归还**、**借用超期提醒**、**取消申领留痕**、损耗报修 |
| **科创活动 & 公告** | 活动 / 公告发布，首页公开展示 |
| **统计看板** | 场馆预约次数、设备借用次数、预约状态分布、总量卡片 |
| **管理后台** | 预约审批 / 场馆管理 / 设备管理 / 申领审批 / 用户管理 / 活动公告 / 统计看板（多标签，**审批列表支持状态筛选与申请人关键词搜索**） |

> 资源分级规则：普通级预约**直接通过**；重要 / 核心级预约进入**管理员审批**，核心资源额外标注。

---

## 🧱 技术栈

- **后端**：Spring Boot 3.3 · MyBatis-Plus 3.5 · MySQL 8 · JWT（jjwt 0.12）· BCrypt 密码加密
- **前端**：Vue 3 · Vite 5 · 原生 CSS · qrcode（签到二维码生成）
- **构建**：Maven（后端）/ npm（前端）
- **部署**：Nginx 反向代理 + 华为云 ECS（VPC / 安全组 / 弹性公网 IP）

---

## 📁 项目结构

```
zhihui-space/
├── backend/                     # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/zhihui/space/
│       │   ├── ZhihuiSpaceApplication.java
│       │   ├── controller/       # 接口层（Auth / Venue / Reservation / Device / Admin / Content / Stats）
│       │   ├── service/          # 业务层
│       │   ├── mapper/           # 数据访问层（MyBatis-Plus）
│       │   ├── entity/           # 实体类
│       │   └── util/             # JWT 工具
│       └── resources/application.properties
├── frontend/                    # Vue3 前端
│   ├── package.json
│   ├── vite.config.js            # /api 代理到 8080
│   └── src/App.vue
├── sql/                         # 数据库脚本
│   ├── init.sql                 # 初始化（建库建表 + 初始场馆/时段）
│   ├── upgrade_level.sql        # 场馆资源分级
│   └── upgrade_platform.sql     # 平台扩展（设备/公告/活动）
└── README.md
```

---

## 🗄️ 数据库（库名 `zhihui_space`，8 张表）

| 表 | 作用 |
|----|------|
| `user` | 用户（角色、实名、班级、学号） |
| `venue` | 场馆（类型、位置、容量、**重要程度等级**） |
| `time_slot` | 标准时段模板 |
| `reservation` | 场馆预约（用途 / 人数 / 科创项目名 / 状态 / 签到码） |
| `device` | 实训设备（编号 / 数量 / 可借数 / 状态） |
| `device_apply` | 设备申领 / 借还（审批 / 归还 / 损耗说明） |
| `notice` | 公告 |
| `activity` | 科创活动 |

---

## 🚀 快速开始

**1. 准备环境**：JDK 17、Maven、Node.js、MySQL 8

**2. 初始化数据库**：依次执行 `sql/` 下的脚本
```sql
source sql/init.sql;
source sql/upgrade_level.sql;
source sql/upgrade_platform.sql;
```

**3. 配置数据源**：修改 `backend/src/main/resources/application.properties` 中的
`spring.datasource.url / username / password` 为本机 MySQL 配置。

**4. 启动后端**（默认 8080）
```bash
cd backend
mvn spring-boot:run
```

**5. 启动前端**（默认 5173，已配置代理到 8080）
```bash
cd frontend
npm install
npm run dev
```

**6. 浏览器访问** http://localhost:5173

---

## 🔑 演示账号

| 角色 | 账号 | 密码 |
|------|------|------|
| 管理员 | `testuser` | `123456` |

> 普通用户可在页面自助注册。管理员登录后右上角出现「管理后台」入口。

---

## 📦 代码托管

- **Gitee（中文主站）**：`https://gitee.com/cl-liangkun/zhihui-space`
- **GitHub（国际备份）**：`https://github.com/cl-liangkun/zhihui-space`

---

## 📌 项目说明

- 项目原型为「校园场馆预约系统」，后重定位升级为「科创实训资产调度平台」，在一次系统中同时管理**场地**与**实训硬件资产**，而非单纯预约。
- 配套完整审批流程、资源分级准入、借还归还与统计监管，贴合高校实训资源管理场景。
- 可作为科创作品集 / 软件著作权申请材料 / 求职简历项目。

---

## 📄 许可证

本项目仅用于学习、课程与科创实践，代码可参考学习。