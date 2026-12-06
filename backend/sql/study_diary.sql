-- =============================================================
-- 学习日记（一天一篇，同一天再次提交执行更新）
-- 库：se
-- =============================================================

CREATE TABLE IF NOT EXISTS study_diary
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日记ID',
    user_id    BIGINT UNSIGNED NOT NULL COMMENT '所属用户ID(emp.id)',
    diary_date DATE            NOT NULL COMMENT '日记日期',
    content    TEXT            NOT NULL COMMENT '日记正文',
    mood       VARCHAR(10)     NULL COMMENT '当天状态：顺利 / 一般 / 吃力',
    word_count INT             NOT NULL DEFAULT 0 COMMENT '字数(去掉空白)',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date (user_id, diary_date),
    KEY idx_user_date (user_id, diary_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT '学习日记';
