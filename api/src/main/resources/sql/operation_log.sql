-- 操作日志表
CREATE TABLE IF NOT EXISTS `operation_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `username` varchar(100) NOT NULL COMMENT '操作用户名',
  `operation_type` varchar(50) NOT NULL COMMENT '操作类型：LOGIN-登录，LOGOUT-登出，ACCOUNT-账户操作，ROLE-角色操作，PERMISSION-菜单/权限操作',
  `description` varchar(255) DEFAULT NULL COMMENT '操作描述',
  `ip_address` varchar(50) DEFAULT NULL COMMENT '操作IP地址',
  `request_params` text COMMENT '请求参数',
  `operation_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_username` (`username`),
  KEY `idx_operation_type` (`operation_type`),
  KEY `idx_operation_time` (`operation_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- 添加操作日志相关权限数据
-- 注意：这些权限需要关联到超级管理员角色才能使用

-- 权限数据（如果permission表存在的话）
-- INSERT INTO `permission` (`resource`, `code`, `handle`) VALUES
-- ('操作日志', 'operation_log:list', '查询'),
-- ('操作日志', 'operation_log:search', '搜索'),
-- ('操作日志', 'operation_log:detail', '详情');
