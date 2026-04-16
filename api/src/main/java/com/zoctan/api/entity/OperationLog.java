package com.zoctan.api.entity;

import lombok.Data;

import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import java.sql.Timestamp;

/**
 * 操作日志实体
 *
 * @author Zoctan
 * @date 2024/01/01
 */
@Data
public class OperationLog {
  /** 日志Id */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** 操作用户名 */
  private String username;

  /** 操作类型：LOGIN-登录，LOGOUT-登出，ACCOUNT-账户操作，ROLE-角色操作，PERMISSION-菜单/权限操作 */
  private String operationType;

  /** 操作描述 */
  private String description;

  /** 操作IP地址 */
  private String ipAddress;

  /** 请求参数 */
  private String requestParams;

  /** 操作时间 */
  private Timestamp operationTime;
}
