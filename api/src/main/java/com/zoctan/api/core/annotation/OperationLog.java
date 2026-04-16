package com.zoctan.api.core.annotation;

import java.lang.annotation.*;

/**
 * 操作日志注解
 *
 * @author Zoctan
 * @date 2024/01/01
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {
  /**
   * 操作类型
   */
  String type();

  /**
   * 操作描述
   */
  String description();
}
