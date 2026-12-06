-- MySQL dump 10.13  Distrib 8.3.0, for Win64 (x86_64)
--
-- Host: localhost    Database: se
-- ------------------------------------------------------
-- Server version	8.3.0

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `ai_chat_message`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_chat_message` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '娑堟伅ID',
  `session_id` bigint unsigned NOT NULL COMMENT '浼氳瘽ID',
  `user_id` bigint unsigned NOT NULL COMMENT '鎵?睘鐢ㄦ埛ID',
  `role` varchar(16) NOT NULL COMMENT 'user / assistant',
  `content` text NOT NULL COMMENT '娑堟伅鍐呭?(Markdown)',
  `model` varchar(50) DEFAULT NULL COMMENT '鐢熸垚妯″瀷锛宭ocal 琛ㄧず鏈?湴闄嶇骇',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  PRIMARY KEY (`id`),
  KEY `idx_session` (`session_id`,`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 绛旂枒娑堟伅';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ai_chat_session`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_chat_session` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '浼氳瘽ID',
  `user_id` bigint unsigned NOT NULL COMMENT '鎵?睘鐢ㄦ埛ID(emp.id)',
  `title` varchar(60) NOT NULL COMMENT '浼氳瘽鏍囬?(鍙栭?涓?棶棰樺墠30瀛?',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏈?悗娲昏穬鏃堕棿',
  PRIMARY KEY (`id`),
  KEY `idx_user_updated` (`user_id`,`updated_at`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 绛旂枒浼氳瘽';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ai_report`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_report` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '鎶ュ憡ID',
  `user_id` bigint unsigned NOT NULL COMMENT '鎵?睘鐢ㄦ埛ID',
  `report_type` varchar(20) NOT NULL COMMENT 'review锛氭槰鏃ュ?鐩橈紱plan锛氫粖鏃ヨ?鍒',
  `content` longtext NOT NULL COMMENT 'AI 杩斿洖鐨勬姤鍛婃?鏂?Markdown)',
  `report_date` date NOT NULL COMMENT '鎶ュ憡瀵瑰簲鐨勪笟鍔℃棩鏈',
  `requirement` varchar(500) DEFAULT NULL COMMENT '鐢ㄦ埛杈撳叆鐨勫師濮嬪?涔犻渶姹?plan 鎶ュ憡涓撶敤)',
  `model` varchar(50) DEFAULT NULL COMMENT '鐢熸垚妯″瀷锛宭ocal 琛ㄧず鏈?湴闄嶇骇鐢熸垚',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鐢熸垚鏃堕棿',
  PRIMARY KEY (`id`),
  KEY `idx_user_type_date` (`user_id`,`report_type`,`report_date`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 鎶ュ憡璁板綍琛';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `dept`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dept` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT 'ID, 主键',
  `name` varchar(10) NOT NULL COMMENT '部门名称',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `emp`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `emp` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT 'ID,主键',
  `username` varchar(20) NOT NULL COMMENT '用户名',
  `password` varchar(100) DEFAULT NULL,
  `role` varchar(20) NOT NULL DEFAULT 'USER',
  `name` varchar(10) NOT NULL COMMENT '姓名',
  `gender` tinyint unsigned NOT NULL COMMENT '性别, 1:男, 2:女',
  `phone` char(11) NOT NULL COMMENT '手机号',
  `job` tinyint unsigned DEFAULT NULL COMMENT '学历: 1本科生 2研究生 3博士研究生',
  `image` varchar(255) DEFAULT NULL COMMENT '头像',
  `dept_id` int unsigned DEFAULT NULL COMMENT '部门ID',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `phone` (`phone`)
) ENGINE=InnoDB AUTO_INCREMENT=69 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `emp_expr`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `emp_expr` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT 'ID, 主键',
  `emp_id` int unsigned DEFAULT NULL COMMENT '员工ID',
  `task_id` bigint unsigned DEFAULT NULL COMMENT '关联 study_task.id',
  `begin` date DEFAULT NULL COMMENT '开始时间',
  `end` date DEFAULT NULL COMMENT '结束时间',
  `task_name` varchar(50) DEFAULT NULL COMMENT '学习任务名称',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0学习中 1已学完 2已放弃',
  PRIMARY KEY (`id`),
  KEY `idx_expr_task` (`task_id`)
) ENGINE=InnoDB AUTO_INCREMENT=41 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工作经历';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `emp_log`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `emp_log` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT 'ID, 主键',
  `operate_time` datetime DEFAULT NULL COMMENT '操作时间',
  `info` varchar(2000) DEFAULT NULL COMMENT '日志信息',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `operate_log`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operate_log` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `operate_emp_id` int unsigned DEFAULT NULL COMMENT '操作人ID',
  `operate_time` datetime DEFAULT NULL COMMENT '操作时间',
  `class_name` varchar(100) DEFAULT NULL COMMENT '操作的类名',
  `method_name` varchar(100) DEFAULT NULL COMMENT '操作的方法名',
  `method_params` varchar(2000) DEFAULT NULL COMMENT '方法参数',
  `return_value` varchar(2000) DEFAULT NULL COMMENT '返回值',
  `cost_time` bigint unsigned DEFAULT NULL COMMENT '方法执行耗时, 单位:ms',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `study_checkin`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `study_checkin` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '鎵撳崱ID',
  `user_id` bigint unsigned NOT NULL COMMENT '鎵?睘鐢ㄦ埛ID',
  `checkin_date` date NOT NULL COMMENT '鎵撳崱鏃ユ湡',
  `note` varchar(255) DEFAULT NULL COMMENT '鎵撳崱澶囨敞',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鎵撳崱鏃堕棿',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`,`checkin_date`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='姣忔棩瀛︿範鎵撳崱琛';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `study_diary`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `study_diary` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '鏃ヨ?ID',
  `user_id` bigint unsigned NOT NULL COMMENT '鎵?睘鐢ㄦ埛ID(emp.id)',
  `diary_date` date NOT NULL COMMENT '鏃ヨ?鏃ユ湡',
  `content` text NOT NULL COMMENT '鏃ヨ?姝ｆ枃',
  `mood` varchar(10) DEFAULT NULL COMMENT '褰撳ぉ鐘舵?锛氶『鍒?/ 涓?埇 / 鍚冨姏',
  `word_count` int NOT NULL DEFAULT '0' COMMENT '瀛楁暟(鍘绘帀绌虹櫧)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏈?悗淇?敼鏃堕棿',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`,`diary_date`),
  KEY `idx_user_date` (`user_id`,`diary_date`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='瀛︿範鏃ヨ?';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `study_task`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `study_task` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '浠诲姟ID',
  `user_id` bigint unsigned NOT NULL COMMENT '鎵?睘鐢ㄦ埛ID(emp.id)锛屾暟鎹?殧绂绘牳蹇',
  `title` varchar(120) NOT NULL COMMENT '浠诲姟鍚嶇О',
  `description` text COMMENT '浠诲姟澶囨敞銆佺粏鑺',
  `task_date` date NOT NULL COMMENT '璁″垝瀛︿範鏃ユ湡锛岀敤浜庡尯鍒嗘槰澶?浠婃棩浠诲姟',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0锛氬緟瀹屾垚锛?锛氬凡瀹屾垚锛?锛氭斁寮',
  `category` varchar(30) DEFAULT NULL COMMENT '鍒嗙被锛氬墠绔?/ 鍚庣? / 绠楁硶 / 鑻辫? 绛',
  `plan_hours` decimal(4,1) DEFAULT NULL COMMENT '璁″垝瀛︿範鏃堕暱(灏忔椂)锛岀敤浜庢瘡鏃ヤ换鍔℃寚鏍',
  `deadline` datetime DEFAULT NULL COMMENT '浠诲姟鎴??鏃堕棿',
  `source` tinyint NOT NULL DEFAULT '0' COMMENT '鏉ユ簮锛? 鎵嬪姩鍒涘缓锛? AI瑙勫垝瀵煎叆',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
  PRIMARY KEY (`id`),
  KEY `idx_user_date` (`user_id`,`task_date`),
  KEY `idx_user_status` (`user_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=37 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='瀛︿範浠诲姟琛';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-06 20:15:57

-- =============================================================
-- 初始化数据：学院 + 管理员账号
-- =============================================================

INSERT INTO `dept` (`id`, `name`, `create_time`, `update_time`) VALUES
(1, '计算机学院', NOW(), NOW()),
(2, '软件学院', NOW(), NOW()),
(3, '人工智能学院', NOW(), NOW()),
(4, '网络空间安全学院', NOW(), NOW()),
(5, '大数据学院', NOW(), NOW()),
(8, '电子信息学院', NOW(), NOW())
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 管理员账号：root / 123456
INSERT INTO `emp` (`username`, `password`, `role`, `name`, `gender`, `phone`, `job`, `dept_id`, `create_time`, `update_time`)
VALUES ('root', '123456', 'ADMIN', '系统管理员', 1, '13900000000', 1, 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE `role` = 'ADMIN';
