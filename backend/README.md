# SE 智能学习辅助系统 —— AI 学习任务规划与复盘助手

在原有「注册 / 登录 / JWT 鉴权 / MySQL」基础上扩展的学习任务管理模块：用户输入学习需求，由后端 Agent 结合历史数据生成今日规划；每日任务有量化指标；可生成昨日复盘；支持每日打卡。

## 技术栈

- 前端：Vue3 + Vite + Element Plus + ECharts + markdown-it
- 后端：Spring Boot 3.2 + MyBatis + PageHelper
- 数据库：MySQL 8（库名 `se`）
- 鉴权：JWT，请求头 `Authorization: Bearer {token}`（兼容原有 `token` 头）
- AI：后端封装 OpenAI 兼容接口，密钥只存后端；默认只用大模型，调用失败直接返回友好提示，不拿规则答案充数

## 数据库

先执行 `sql/schema.sql` 建好 `emp` / `dept` / `emp_expr` 等基础表与初始数据（学院、`root / 123456`），再执行 `sql/study_planner.sql` 新增学习模块的三张表：

| 表名 | 说明 |
|---|---|
| `study_task` | 学习任务，`user_id` 逻辑关联 `emp.id`，索引 `idx_user_date(user_id, task_date)` |
| `ai_report` | AI 报告（plan 规划 / review 复盘），索引 `idx_user_type_date` |
| `study_checkin` | 每日打卡，唯一索引 `uk_user_date(user_id, checkin_date)` 保证一天一条 |
| `ai_chat_session` | AI 答疑会话（`sql/ai_chat.sql`） |
| `ai_chat_message` | 答疑消息，role = user / assistant（`sql/ai_chat.sql`） |
| `study_diary` | 学习日记，唯一索引 `uk_user_date` 保证一天一篇，重复提交即覆盖（`sql/study_diary.sql`） |

`sql/refactor_edu_expr.sql` 记录了「员工表 → 学员表」的语义改造过程，全新部署跑 `schema.sql` 即可，不需要再执行它。

## 接口

统一返回 `{ code, msg, data }`，`200` 成功 / `400` 参数错误 / `401` 未登录 / `403` 越权 / `500` 服务异常。
所有业务接口都从 token 解析 `userId`，查询与更新均带 `user_id` 条件，越权直接返回 403。

### 学习任务

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/tasks` | 条件分页：date / status / category / keyword |
| GET | `/tasks/stats` | 每日指标：总数、已完成、完成率、计划时长、打卡状态 |
| GET | `/tasks/trend?days=7` | 近 N 天完成趋势 |
| POST | `/tasks` | 新增任务 |
| PUT | `/tasks/{id}` | 修改任务 |
| PUT | `/tasks/{id}/status?status=1` | 0 待完成 / 1 已完成 / 2 放弃 |
| DELETE | `/tasks/{id}` | 删除任务 |
| POST | `/tasks/batch-delete` | 批量删除 |

### 打卡

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/checkins/today` | 今日状态 + 连续天数 + 累计天数 |
| POST | `/checkins` | 打卡（幂等，重复提交不报错） |
| GET | `/checkins/month?month=2026-12` | 月历打卡记录 |

### 学习日记

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/diaries` | 保存日记，body：`{diaryDate, content, mood}`；**同一天已存在则覆盖更新**，返回 `created` 标记 |
| GET | `/diaries/date?date=2026-12-06` | 查某天日记，没有返回 `data=null` |
| GET | `/diaries/month?month=2026-12` | 某月有日记的日期（不含正文），用于日历/统计 |
| GET | `/diaries?page=1&pageSize=10&keyword=` | 历史日记分页，`keyword` 搜正文 |
| DELETE | `/diaries/{id}` | 删除日记（校验归属） |

写入逻辑：按 `(user_id, diary_date)` 查重 → 有则 `update` 覆盖正文/状态/字数，无则 `insert`，所以一天只会有一条记录，用户每次提交都是"修改这一篇"。字数按去掉空白后的字符数计算，前端实时显示并与后端保持一致。

### AI Agent

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/ai/generate-plan` | 生成今日规划，body：`{requirement, date, autoSave}` |
| POST | `/ai/generate-review?date=2026-12-05` | 生成昨日复盘（date 可省略，默认昨天） |
| GET | `/ai/report/history?type=&page=&pageSize=` | 历史报告分页 |
| GET | `/ai/report/{id}` | 报告详情 |

`generate-plan` 流程：解析 userId → 查昨日遗留任务 + 近 30 天分类偏好 → 组装 Prompt → 调大模型 → 解析 JSON 任务 → 报告入库（当天同类型覆盖）→ `autoSave=true` 时批量写入 `study_task`。

`generate-review` 流程：查当天任务与统计 → **读取当天的学习日记**（截断 1500 字注入 Prompt）→ 调大模型 → 报告入库。日记里写的收获与卡点会直接影响复盘结论，任务状态与日记描述冲突时以日记为准。

### AI 答疑（多轮对话）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/ai/status` | 接入状态：`available / model`（不返回地址与密钥） |
| POST | `/ai/test` | 连通性自测，填完密钥点一次即可确认是否真正调通 |
| POST | `/ai/chat` | 提问，body：`{sessionId, question}`，sessionId 为空则新建会话 |
| GET | `/ai/chat/sessions` | 我的会话列表（带消息数与最后一条摘要） |
| GET | `/ai/chat/sessions/{id}/messages` | 会话历史消息（校验归属） |
| DELETE | `/ai/chat/sessions/{id}` | 删除会话及其消息 |

`chat` 流程：校验问题 → 建/取会话 → 存用户消息 → 组装上下文（今日任务、待补任务、完成率、连续打卡、最近复盘/规划摘要）→ 带上最近 10 条历史消息调大模型 → 存 AI 回复 → 返回。

### 个人中心

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/user/profile` | 个人信息 + 学习统计（含学历、所属学院、头像） |
| PUT | `/user/profile` | 修改信息：`{name, gender, phone, job, deptId, image}`，与学员管理编辑一致；手机号查重、学历 1-3、学院必须存在 |
| GET | `/user/colleges` | 学院下拉（普通用户可访问，避免走管理员接口） |
| PUT | `/user/password` | 修改密码 `{oldPassword, newPassword}` |

## AI 配置（密钥只在你本地，仓库不含任何 Key）

配置文件不随仓库分发，从模板复制一份再填**你自己的**密钥（去 [智谱开放平台](https://open.bigmodel.cn) 申请，仓库里没有任何可用 Key）：

```bash
cp src/main/resources/application.yml.example src/main/resources/application.yml
```

```yaml
ai:
  enabled: true
  base-url: https://open.bigmodel.cn/api/paas/v4
  model: glm-4-flash
  # 推荐用环境变量，避免把 Key 写进文件后误提交：export DEEPSEEK_API_KEY=xxx
  api-key: ${DEEPSEEK_API_KEY:}
  timeout: 90000
```

换厂商只改 `base-url` + `model`，任何 OpenAI 兼容接口都行。

**密钥安全边界**

- 密钥只被后端的 `AiProperties` 读取，所有 AI 接口都不返回密钥；`/ai/status` 只返回 `available` 和模型名
- 前端只调后端自己的接口，浏览器里拿不到密钥；打包产物里也没有密钥
- 启动日志只打印脱敏预览，不打印完整密钥
- `application.yml` 已在 `.gitignore` 里，仓库只提交 `application.yml.example`（占位符），历史提交中也没有真实 Key

配好后访问 `GET /ai/status`，返回 `available: true` 说明接入成功。

默认**只用大模型**：未配置密钥或调用失败时接口返回「AI 服务暂时不可用，请稍后再试」，不会用规则答案充数。如需兜底，把 `ai.fallback-enabled` 设为 `true` 才会启用 `LocalStudyAgent` / `LocalChatAgent`。

## 角色与权限

`emp.role` 区分角色：`ADMIN` 管理员 / `USER` 普通用户（建表默认 `USER`）。

- 管理员账号：`root / 123456`
- 仅管理员可访问：系统信息管理（`/depts`、`/emps`、`/empExprs`）、数据统计管理（`/report`、`/log`）
- 学习助手（`/tasks`、`/checkins`、`/diaries`、`/ai`）、个人中心（`/user`）、登录注册对所有登录用户开放

> 原「班级学员管理」模块（`/clazzs`、`/students`、学员统计报表）已整体移除，前后端代码删除，数据库 `clazz` / `student` 表暂留未删。

实现链路：登录时把 `role` 写进 JWT → `TokenFilter` 解析后放入 `CurrentHolder` 的 ThreadLocal → `AdminInterceptor` 校验，非管理员返回 HTTP 403 与 `{"code":0,"msg":"该功能仅管理员可访问"}`。前端另做两层：菜单按角色隐藏、路由守卫拦截直接输入 URL 的访问。

新增员工默认是 `USER`（`insert` 语句不写 `role` 列，走数据库默认值），提权直接在库里改：

```sql
update emp set role = 'ADMIN' where username = 'root';
```

> 注意：`role` 放在 JWT 里，改动角色后需要重新登录才生效。

## 原 HR 表的语义改造

把「员工 - 工作经历」改成「学员 - 学习任务」，脚本 `sql/refactor_edu_expr.sql`，改造前备份在 `sql/backup/emp_emp_expr_dept_20261206.sql`。

| 表 | 改造内容 |
|---|---|
| `dept` | 部门改为学院：计算机学院、软件学院、人工智能学院、网络空间安全学院、大数据学院、电子信息学院 |
| `emp` | **删除** `salary`、`entry_date`；`job` 语义改为**学历**（1 本科生 / 2 研究生 / 3 博士研究生），历史数据按 1-3 收敛；`dept_id` 指向学院 |
| `emp_expr` | `company` → `task_name`（学习任务名称）；**删除** `job`；**新增** `status`（0 学习中 / 1 已学完 / 2 已放弃） |

| 方法 | 路径 | 说明 |
|---|---|---|
| PUT | `/empExprs/{id}/status?status=1` | 学习任务改为「已学完 / 已放弃 / 学习中」，非法值返回 400 |
| DELETE | `/empExprs/{id}` | 物理删除该条学习任务 |

前端对应调整：学员管理页去掉「薪资 / 入职日期」，职位下拉换成学历，工作经历子表改为「时间 + 学习任务 + 状态」，每条带「完成 / 放弃 / 删除」；部门管理改为学院管理；统计页改为「学员学历分布」。`/empExprs/**` 同样只在管理员权限内可访问。

### 学习任务与 emp_expr 的联动

学习助手「任务管理」里的任务会同步写进 `emp_expr`（学员管理里看到的「学习任务」），靠 `emp_expr.task_id` 关联：

| 操作 | emp_expr 变化 |
|---|---|
| 新增任务 | 插入一条：`task_name` = 标题，`begin = end` = 任务日期，`status` 跟随任务 |
| 修改标题 / 日期 / 状态 | 更新对应行 |
| 完成任务 / 放弃 / 改回待完成 | `status` 同步为 1 / 2 / 0 |
| 删除任务（含批量删除） | 删除对应行 |
| AI 规划批量导入 | 导入后按当天任务重新查询再同步（批量插入不回填 id） |

同步是**单向**的：`study_task` → `emp_expr`。管理员在学员管理里点「完成 / 放弃」只改 `emp_expr`，不会反向覆盖 `study_task`，避免两边互相拉扯。历史 `emp_expr` 行（`task_id` 为空）属于手工录入，不受影响。

## 启动

```bash
# 1. 建库 + 建表（schema.sql 含学院与 root 管理员初始数据）
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS se DEFAULT CHARSET utf8mb4;"
mysql -uroot -p se < sql/schema.sql
mysql -uroot -p se < sql/study_planner.sql
mysql -uroot -p se < sql/ai_chat.sql
mysql -uroot -p se < sql/study_diary.sql

# 2. 后端（8085）
mvn spring-boot:run

# 3. 前端（另一个目录 frontend/，5173）
npm install && npm run dev
```

`application.yml` 不入库（含数据库密码与 AI 密钥），先复制模板：

```bash
cp src/main/resources/application.yml.example src/main/resources/application.yml
```

然后改两处：数据库密码、`ai.api-key`（也可用环境变量 `DEEPSEEK_API_KEY`）。

前端代理 `/api` → `http://localhost:8085`，页面路径：

- `/index` 学习仪表盘（今日指标 / 趋势 / 快捷入口）
- `/study/ai` AI 助手（需求 → 规划；生成复盘；历史报告）
- `/study/chat` AI 答疑（多轮对话，结合任务数据回答）
- `/study/task` 任务管理
- `/study/checkin` 每日打卡
- `/study/diary` 学习日记（写作 + 往期 + 本月统计）
- `/study/profile` 个人中心
