# 智能学习辅助系统 Smart Study Assistant

> 面向大学生的 AI 学习助手 —— 每天自动生成学习规划、写完日记自动复盘、卡住时还能和 AI 聊两句。
> 前端 Vue3 + Element Plus，后端 Spring Boot 3 + MyBatis，AI 走智谱 GLM。

[![Vue](https://img.shields.io/badge/Vue-3.2-42b883)](https://vuejs.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-6db33f)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479a1)](https://www.mysql.com/)
[![AI](https://img.shields.io/badge/AI-GLM--4--Flash-5b6ef5)](https://open.bigmodel.cn/)
[![License](https://img.shields.io/badge/License-MIT-green)](#license)

---

## 简介

项目把「今天学什么、学得怎么样、卡住了问谁」串成一条闭环：

- **规划**：AI 读取你昨天的遗留任务 + 近 30 天分类偏好，生成今天的任务清单，一键导入任务管理
- **执行**：任务管理支持完成 / 放弃 / 待补，配合每日打卡和完成率统计
- **复盘**：AI 读取当天任务数据 **和当天的学习日记**，输出「学习概况 / 存在问题 / 改进建议」
- **答疑**：多轮对话，AI 每次都带着你的任务、打卡、最近报告做上下文

管理端另有一套完整的学习管理能力：学院、学员、学习任务明细、学历/性别统计、操作日志，只有管理员可见。

> 项目由 tlias 教学案例（员工管理系统）改造而来 —— `emp / dept / emp_expr` 三张表的语义被改写成「学员 / 学院 / 学习任务」，详见下文「表的语义改造」。

---

## 功能一览

### 学习助手（所有登录用户）

| 模块 | 说明 |
|---|---|
| 🤖 AI 助手 | 一键生成「昨日复盘」「今日规划」，规划可一键写入任务表 |
| 💬 AI 答疑 | 多轮对话，自动带上任务/打卡/报告上下文，支持追问「上面说的第一步怎么做」 |
| ✅ 任务管理 | 按日期管理任务，完成 / 放弃 / 待补，实时完成率 |
| 📅 每日打卡 | 记录当天学习时长与状态，连续打卡天数 |
| 📓 学习日记 | 一天一篇，**重复提交即覆盖更新**，支持状态标签、字数统计、往期检索 |
| 👤 个人中心 | 修改信息（姓名/性别/手机号/学历/学院/头像）、修改密码、学习统计 |

### 管理端（仅 `ADMIN`）

| 模块 | 说明 |
|---|---|
| 🏫 学院管理 | 学院的增删改查 |
| 🎓 学员管理 | 学员档案（学历、学院、头像）+ 学习任务明细，任务可标记「已学完 / 已放弃 / 删除」 |
| 📊 学员信息统计 | 学历分布柱状图 + 性别分布饼图（ECharts） |
| 📝 日志信息统计 | 操作日志流水 |

---

## 技术栈

| 层 | 选型 |
|---|---|
| 前端 | Vue 3.2 + Vite 3 + Element Plus + ECharts 5 + Axios + Vue Router 4 |
| 后端 | Spring Boot 3.2 + MyBatis + PageHelper + JJWT + Aliyun OSS SDK |
| 数据库 | MySQL 8（`se` 库，utf8mb4） |
| 缓存 | 无（本期未引入 Redis） |
| AI | 智谱 GLM `glm-4-flash`，OpenAI 兼容 `/chat/completions` 接口 |
| 鉴权 | JWT（`Authorization: Bearer`）+ Filter 解析 + 管理员拦截器 |

---

## 架构

```
Vue3 SPA (5173)
   │  Axios + /api 代理
   ▼
TokenFilter ── 解析 JWT → ThreadLocal(userId, role)
   │
AdminInterceptor ── /depts /emps /empExprs /report /log 非 ADMIN 直接 403
   │
Controller ─ Service ─ Mapper ─ MySQL(se)
                │
                └── LlmClient ── 智谱 GLM（密钥只在后端配置）
```

AI 相关设计：

- `PromptBuilder` 统一组装 Prompt，上下文包含：今日任务、待补任务、完成率、连续打卡、最近复盘/规划摘要、**当天日记**（截断 1500 字）
- 规划结果要求模型返回 JSON，后端解析成任务列表，`autoSave=true` 时批量落库
- **失败不降级**：模型不可用时直接返回「AI 服务暂时不可用」，不拿规则模板冒充 AI 结果；确实需要兜底时把 `ai.fallback-enabled` 设为 `true`

---

## 项目结构

```
smart-study-assistant/
├── backend/                      # Spring Boot 3 后端
│   ├── sql/
│   │   ├── schema.sql            # 完整建表 + 学院/管理员初始数据（先跑这个）
│   │   ├── study_planner.sql     # 学习任务 / 打卡 / AI 报告
│   │   ├── ai_chat.sql           # AI 答疑会话与消息
│   │   ├── study_diary.sql       # 学习日记
│   │   └── refactor_edu_expr.sql # 员工表 -> 学员表 的语义改造脚本
│   ├── src/main/java/com/smartedcation/
│   │   ├── controller/           # 管理端接口（学院/学员/学习任务/报表/日志）
│   │   ├── filter/               # TokenFilter（JWT 解析）
│   │   ├── interceptor/          # AdminInterceptor（管理员校验）
│   │   ├── mapper/               # 管理端 Mapper
│   │   └── study/                # 学习助手模块
│   │       ├── ai/               # PromptBuilder / LlmClient / LocalStudyAgent
│   │       ├── controller/       # tasks / checkins / diaries / ai / user
│   │       ├── service/          # 业务实现
│   │       └── mapper/           # 学习模块 Mapper
│   └── src/main/resources/application.yml
├── frontend/                     # Vue3 前端
│   └── src/
│       ├── api/                  # 接口封装
│       ├── router/               # 路由 + 管理员守卫
│       ├── utils/request.js      # Axios 拦截器（统一 token / 错误提示）
│       └── views/
│           ├── layout/           # 侧边栏菜单（按角色渲染）
│           ├── study/            # ai / chat / task / checkin / diary / profile
│           ├── emp/ dept/ log/   # 管理端页面
│           └── report/           # 统计图表
└── docs/images/                  # 界面截图
```

---

## 快速开始

### 1. 数据库

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS se DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

cd backend
mysql -uroot -p se < sql/schema.sql          # 建表 + 学院 + 管理员账号
mysql -uroot -p se < sql/study_planner.sql
mysql -uroot -p se < sql/ai_chat.sql
mysql -uroot -p se < sql/study_diary.sql
```

> Windows 下如果建表时报 `Incorrect string value`，给 mysql 命令加 `--default-character-set=utf8mb4`。

### 2. 后端

> ⚠️ **本仓库不包含任何密钥。** 数据库密码、AI API Key 都在 `application.yml` 里，该文件不随仓库分发，必须自己填；只想看界面不接 AI 的话，`ai.enabled` 设为 `false` 即可。

配置文件不入库（里面有数据库密码和 API Key），从模板复制一份：

```bash
cd backend
cp src/main/resources/application.yml.example src/main/resources/application.yml
```

然后改 `application.yml`：

```yaml
server:
  port: 8085
spring:
  datasource:
    password: 你的数据库密码
ai:
  # 填你自己的智谱 Key（https://open.bigmodel.cn 注册后获取）
  # 推荐用环境变量，不要把 Key 提交进仓库：export DEEPSEEK_API_KEY=xxx
  api-key: ${DEEPSEEK_API_KEY:}
  model: glm-4-flash
```

```bash
mvn spring-boot:run        # http://localhost:8085
```

配好 Key 后可以访问 `GET /ai/status` 确认接入状态（只返回模型名，不返回密钥）。

### 3. 前端

```bash
cd frontend
npm install
npm run dev                # http://localhost:5173
```

`vite.config.js` 里 `/api` 已代理到 `http://localhost:8085`，端口改了就一起改。

### 4. 账号

| 账号 | 密码 | 角色 | 能看什么 |
|---|---|---|---|
| `root` | `123456` | ADMIN | 全部功能 |
| 注册页自行注册 | 自定 | USER | 学习助手 + 个人中心 |

---

## 数据库设计

| 表 | 说明 |
|---|---|
| `emp` | 学员（也是登录用户）。`role` = ADMIN/USER，`job` = 学历（1 本科 / 2 研究生 / 3 博士），`dept_id` = 所属学院 |
| `dept` | 学院（计算机、软件、人工智能、网络空间安全、大数据、电子信息） |
| `emp_expr` | 学习任务明细：`task_name` + `status`（0 学习中 / 1 已学完 / 2 已放弃），`task_id` 关联 `study_task` |
| `study_task` | 每日学习任务：标题、日期、状态、分类、计划时长、来源（手动 / AI 规划） |
| `study_checkin` | 每日打卡：日期、时长、状态、备注 |
| `study_diary` | 学习日记：唯一索引 `(user_id, diary_date)`，保证一天一篇 |
| `ai_report` | AI 报告：类型（review / plan）、正文、业务日期、模型名 |
| `ai_chat_session` / `ai_chat_message` | AI 答疑的多轮会话与消息 |
| `emp_log` / `operate_log` | 操作日志 |

**表的语义改造**（`refactor_edu_expr.sql`）：原教学案例是「员工 - 工作经历」，本项目改成「学员 - 学习任务」——`emp.salary`、`emp.entry_date` 删除，`job` 变学历，`dept` 变学院，`emp_expr.company` → `task_name`、`job` → `status`。

**任务双向数据流**：任务管理新增任务时自动插入一条 `emp_expr`；改标题/日期/状态、删除任务都会同步。同步是单向的（`study_task` → `emp_expr`），避免两侧互相覆盖。

---

## 接口概览

完整接口说明见 [`backend/README.md`](backend/README.md)。

| 模块 | 主要接口 |
|---|---|
| 认证 | `POST /login`、`POST /register` |
| 任务 | `GET/POST /tasks`、`PUT /tasks/{id}`、`PUT /tasks/{id}/status`、`DELETE /tasks/{id}` |
| 打卡 | `POST /checkins`、`GET /checkins` |
| 日记 | `POST /diaries`（同一天覆盖）、`GET /diaries/date`、`GET /diaries/month`、`GET /diaries` |
| AI | `POST /ai/generate-plan`、`POST /ai/generate-review`、`POST /ai/chat`、`GET /ai/status`、`POST /ai/test` |
| 个人中心 | `GET/PUT /user/profile`、`GET /user/colleges`、`PUT /user/password` |
| 管理端 | `/depts`、`/emps`、`/empExprs/{id}/status`、`/report/*`、`/log` |

---

## 角色与权限

- 登录时把 `role` 写进 JWT，`TokenFilter` 解析后放进 `CurrentHolder` 的 ThreadLocal
- `AdminInterceptor` 拦截 `/depts/**`、`/emps/**`、`/empExprs/**`、`/report/**`、`/log/**`，非 ADMIN 返回 403
- 前端两层兜底：菜单按角色渲染、路由守卫拦截手输 URL 的访问
- 改动角色后需要重新登录（旧 token 里还是旧角色）

---

## 界面预览

> 截图存放在 `docs/images/` 目录，如果页面里加载较慢或显示不出来，直接打开该目录查看原图即可。

| 登录 | 首页 |
|---|---|
| ![login](docs/images/login.jpg) | ![home](docs/images/home.jpg) |

| AI 答疑 | 学习日记 |
|---|---|
| ![ai-chat](docs/images/ai-chat.jpg) | ![diary](docs/images/diary.jpg) |

| 任务管理 | 学员信息统计 |
|---|---|
| ![tasks](docs/images/tasks.jpg) | ![report](docs/images/report.jpg) |

| 学员管理（含学习任务） | 个人中心 |
|---|---|
| ![admin-emp](docs/images/admin-emp.jpg) | ![profile](docs/images/profile.jpg) |

---

## License

[MIT](LICENSE) © 2026 LLY-2531
