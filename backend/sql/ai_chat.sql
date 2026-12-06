-- =============================================================
-- AI 答疑（多轮对话）数据表
-- 库：se
-- =============================================================

CREATE TABLE IF NOT EXISTS ai_chat_session
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话ID',
    user_id    BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID(emp.id)',
    title      VARCHAR(60)     NOT NULL COMMENT '会话标题(取首个问题前30字)',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后活跃时间',
    PRIMARY KEY (id),
    KEY idx_user_updated (user_id, updated_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT 'AI 答疑会话';

CREATE TABLE IF NOT EXISTS ai_chat_message
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    session_id BIGINT UNSIGNED NOT NULL COMMENT '会话ID',
    user_id    BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID',
    role       VARCHAR(16)     NOT NULL COMMENT 'user / assistant',
    content    TEXT            NOT NULL COMMENT '消息内容(Markdown)',
    model      VARCHAR(50)     NULL COMMENT '生成模型，local 表示本地降级',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_session (session_id, id),
    KEY idx_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT 'AI 答疑消息';
