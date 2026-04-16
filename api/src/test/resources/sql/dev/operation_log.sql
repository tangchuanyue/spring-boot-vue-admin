DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log`
(
    `id`             bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '日志Id',
    `username`       varchar(128) CHARACTER SET utf8 COLLATE utf8_bin NOT NULL COMMENT '操作用户',
    `operation_type` varchar(64) CHARACTER SET utf8 COLLATE utf8_bin NOT NULL COMMENT '操作类型',
    `description`    varchar(512) CHARACTER SET utf8 COLLATE utf8_bin COMMENT '操作描述',
    `ip`             varchar(64) CHARACTER SET utf8 COLLATE utf8_bin COMMENT '操作IP',
    `request_params` text CHARACTER SET utf8 COLLATE utf8_bin COMMENT '请求参数',
    `operation_time` datetime DEFAULT NOW() COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `ix_operation_log_username` (`username`),
    KEY `ix_operation_log_type` (`operation_type`),
    KEY `ix_operation_log_time` (`operation_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='操作日志表';
