package com.zoctan.api.aspect;

import com.alibaba.fastjson.JSON;
import com.zoctan.api.core.annotation.OperationLog;
import com.zoctan.api.entity.OperationLog;
import com.zoctan.api.service.OperationLogService;
import com.zoctan.api.util.IpUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * 操作日志记录切面
 *
 * @author Zoctan
 * @date 2024/01/01
 */
@Aspect
@Slf4j
@Component
public class OperationLogAspect {
  @Resource
  private OperationLogService operationLogService;

  @Pointcut("@annotation(com.zoctan.api.core.annotation.OperationLog)")
  public void operationLogPointCut() {}

  @AfterReturning(pointcut = "operationLogPointCut()", returning = "result")
  public void doAfterReturning(JoinPoint joinPoint, Object result) {
    try {
      // 获取方法签名
      MethodSignature signature = (MethodSignature) joinPoint.getSignature();
      Method method = signature.getMethod();
      OperationLog operationLog = method.getAnnotation(OperationLog.class);

      if (operationLog != null) {
        // 获取当前用户
        String username = getCurrentUsername();

        // 获取请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        String ipAddress = "unknown";
        String requestParams = "";

        if (attributes != null) {
          HttpServletRequest request = attributes.getRequest();
          ipAddress = IpUtils.getIpAddress();
          // 获取请求参数
          Object[] args = joinPoint.getArgs();
          if (args != null && args.length > 0) {
            // 过滤掉敏感信息如密码
            requestParams = filterSensitiveParams(args);
          }
        }

        // 保存操作日志
        OperationLog logEntity = new OperationLog();
        logEntity.setUsername(username);
        logEntity.setOperationType(operationLog.type());
        logEntity.setDescription(operationLog.description());
        logEntity.setIpAddress(ipAddress);
        logEntity.setRequestParams(requestParams);
        logEntity.setOperationTime(Timestamp.valueOf(LocalDateTime.now()));

        operationLogService.save(logEntity);
        log.debug("操作日志已记录: {} - {}", username, operationLog.description());
      }
    } catch (Exception e) {
      log.error("记录操作日志失败", e);
    }
  }

  /**
   * 获取当前登录用户名
   */
  private String getCurrentUsername() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null && authentication.isAuthenticated()) {
      return authentication.getName();
    }
    return "anonymous";
  }

  /**
   * 过滤敏感参数
   */
  private String filterSensitiveParams(Object[] args) {
    try {
      if (args == null || args.length == 0) {
        return "";
      }
      // 转换为JSON字符串并限制长度
      String jsonStr = JSON.toJSONString(args);
      // 简单过滤密码字段
      jsonStr = jsonStr.replaceAll("\"password\":\"[^\"]*\"", "\"password\":\"***\"");
      // 限制长度
      if (jsonStr.length() > 2000) {
        jsonStr = jsonStr.substring(0, 2000) + "...";
      }
      return jsonStr;
    } catch (Exception e) {
      return "";
    }
  }
}
