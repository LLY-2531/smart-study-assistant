-- =============================================================
-- 改造：emp / emp_expr / dept 由「员工-工作经历」语义改为「学生-学习任务」
-- 执行前请备份：sql/backup/emp_emp_expr_dept_20261206.sql
-- =============================================================

-- 1. dept：部门改为学院
UPDATE dept SET name = '计算机学院'       WHERE id = 1;
UPDATE dept SET name = '软件学院'         WHERE id = 2;
UPDATE dept SET name = '人工智能学院'     WHERE id = 3;
UPDATE dept SET name = '网络空间安全学院' WHERE id = 4;
UPDATE dept SET name = '大数据学院'       WHERE id = 5;
UPDATE dept SET name = '电子信息学院'     WHERE id = 8;

-- 2. emp：job 语义改为学历，历史数据按 1-3 轮转，超出范围的收敛到本科
UPDATE emp SET job = ((job - 1) % 3) + 1 WHERE job IS NOT NULL;
UPDATE emp SET job = 1 WHERE job IS NULL OR job > 3;

-- 3. emp：删除薪资、入职日期
ALTER TABLE emp DROP COLUMN salary;
ALTER TABLE emp DROP COLUMN entry_date;

-- 4. emp：job 注释改为学历
ALTER TABLE emp MODIFY COLUMN job TINYINT UNSIGNED NULL COMMENT '学历: 1本科生 2研究生 3博士研究生';

-- 5. emp_expr：company -> task_name，删除 job，新增学习任务状态
ALTER TABLE emp_expr CHANGE COLUMN company task_name VARCHAR(50) NULL COMMENT '学习任务名称';
ALTER TABLE emp_expr DROP COLUMN job;
ALTER TABLE emp_expr ADD COLUMN status TINYINT NOT NULL DEFAULT 0 COMMENT '0学习中 1已学完 2已放弃' AFTER task_name;
