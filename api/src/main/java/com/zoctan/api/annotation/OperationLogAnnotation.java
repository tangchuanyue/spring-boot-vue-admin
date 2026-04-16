package com.zoctan.api.annotation;

import java.lang.annotation.*;

/**
 * 操作日志注解
 *
 * @author System
 * @date 2024/01/01
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLogAnnotation {
    String operationType();

    String operationDesc();
}
