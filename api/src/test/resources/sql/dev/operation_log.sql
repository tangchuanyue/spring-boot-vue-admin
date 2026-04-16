-- MySQL dump 10.16  Distrib 10.1.26-MariaDB, for debian-linux-gnu (x86_64)
--
-- Host: localhost    Database: admin_dev
-- ------------------------------------------------------
-- Server version	10.1.26-MariaDB-0+deb9u1

/*!40101 SET @OLD_CHARACTER_SET_CLIENT = @@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS = @@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION = @@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE = @@TIME_ZONE */;
/*!40103 SET TIME_ZONE = '+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS = @@UNIQUE_CHECKS, UNIQUE_CHECKS = 0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS = @@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS = 0 */;
/*!40101 SET @OLD_SQL_MODE = @@SQL_MODE, SQL_MODE = 'NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES = @@SQL_NOTES, SQL_NOTES = 0 */;

--
-- Table structure for table `operation_log`
--

DROP TABLE IF EXISTS `operation_log`;
/*!40101 SET @saved_cs_client = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `operation_log`
(
    `id`          bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '日志Id',
    `operation_time` datetime NOT NULL DEFAULT NOW() COMMENT '操作时间',
    `operator`    varchar(128) CHARACTER SET utf8 COLLATE utf8_bin NOT NULL COMMENT '操作用户',
    `operation_type` varchar(32) NOT NULL COMMENT '操作类型: LOGIN/LOGOUT/ACCOUNT/ROLE/MENU',
    `operation_desc` varchar(512) NOT NULL COMMENT '操作描述',
    `ip`          varchar(64) DEFAULT NULL COMMENT '操作IP',
    `request_params` text DEFAULT NULL COMMENT '请求参数',
    PRIMARY KEY (`id`),
    KEY `ix_operation_time` (`operation_time`),
    KEY `ix_operator` (`operator`),
    KEY `ix_operation_type` (`operation_type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Add permission for operation log (only for super admin)
--

INSERT INTO `permission` (`resource`, `code`, `handle`)
VALUES ('操作日志', 'operation-log:list', '列表');

--
-- Assign operation-log permission to super admin (role_id = 1)
--

INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 1, id FROM `permission` WHERE `code` = 'operation-log:list';

/*!40103 SET TIME_ZONE = @OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE = @OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS = @OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS = @OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT = @OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS = @OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION = @OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES = @OLD_SQL_NOTES */;

-- Dump completed on 2024-01-01 00:00:00
