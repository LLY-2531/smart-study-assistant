-- =============================================================
-- AI 学习任务规划与复盘助手 —— 新增数据表
-- 库：se（复用已有用户表 emp，user_id 逻辑关联 emp.id）
-- =============================================================

CREATE TABLE IF NOT EXISTS study_task (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '任务ID',
    user_id     BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID(emp.id)，数据隔离核心',
    title       VARCHAR(120)    NOT NULL COMMENT '任务名称',
    description TEXT            NULL COMMENT '任务备注、细节',
    task_date   DATE            NOT NULL COMMENT '计划学习日期，用于区分昨天/今日任务',
    status      TINYINT         NOT NULL DEFAULT 0 COMMENT '0：待完成，1：已完成，2：放弃',
    category    VARCHAR(30)     NULL COMMENT '分类：前端 / 后端 / 算法 / 英语 等',
    plan_hours  DECIMAL(4, 1)   NULL COMMENT '计划学习时长(小时)，用于每日任务指标',
    deadline    DATETIME        NULL COMMENT '任务截止时间',
    source      TINYINT         NOT NULL DEFAULT 0 COMMENT '来源：0 手动创建，1 AI规划导入',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user_date (user_id, task_date),
    KEY idx_user_status (user_id, status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT '学习任务表';

CREATE TABLE IF NOT EXISTS ai_report (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '报告ID',
    user_id     BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID',
    report_type VARCHAR(20)     NOT NULL COMMENT 'review：昨日复盘；plan：今日规划',
    content     LONGTEXT        NOT NULL COMMENT 'AI 返回的报告正文(Markdown)',
    report_date DATE            NOT NULL COMMENT '报告对应的业务日期',
    requirement VARCHAR(500)    NULL COMMENT '用户输入的原始学习需求(plan 报告专用)',
    model       VARCHAR(50)     NULL COMMENT '生成模型，local 表示本地降级生成',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    PRIMARY KEY (id),
    KEY idx_user_type_date (user_id, report_type, report_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT 'AI 报告记录表';

CREATE TABLE IF NOT EXISTS study_checkin (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '打卡ID',
    user_id      BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID',
    checkin_date DATE            NOT NULL COMMENT '打卡日期',
    note         VARCHAR(255)    NULL COMMENT '打卡备注',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '打卡时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date (user_id, checkin_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT '每日学习打卡表';
