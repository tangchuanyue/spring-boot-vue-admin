package com.zoctan.api.aspect;

import com.alibaba.fastjson.JSON;
import com.zoctan.api.annotation.OperationLogAnnotation;
import com.zoctan.api.entity.OperationLog;
import com.zoctan.api.service.OperationLogService;
import com.zoctan.api.util.ContextUtils;
import com.zoctan.api.util.IpUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.security.Principal;
import java.sql.Timestamp;

/**
 * 操作日志切面
 *
 * @author System
 * @date 2024/01/01
 */
@Slf4j
@Aspect
@Component
public class OperationLogAspect {
    @Resource
    private OperationLogService operationLogService;

    @Pointcut("@annotation(com.zoctan.api.annotation.OperationLogAnnotation)")
    public void operationLogPointCut() {}

    @AfterReturning(pointcut = "operationLogPointCut()", returning = "result")
    public void saveOperationLog(JoinPoint joinPoint, Object result) {
        this.saveLog(joinPoint, null);
    }

    @AfterThrowing(pointcut = "operationLogPointCut()", throwing = "e")
    public void saveOperationLogAfterThrowing(JoinPoint joinPoint, Exception e) {
        this.saveLog(joinPoint, e);
    }

    private void saveLog(JoinPoint joinPoint, Exception e) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            OperationLogAnnotation annotation = method.getAnnotation(OperationLogAnnotation.class);
            if (annotation == null) {
                return;
            }

            OperationLog operationLog = new OperationLog();
            operationLog.setOperationType(annotation.operationType());
            if (e != null) {
                operationLog.setOperationDesc(annotation.operationDesc() + " - 失败: " + e.getMessage());
            } else {
                operationLog.setOperationDesc(annotation.operationDesc());
            }
            operationLog.setOperationTime(new Timestamp(System.currentTimeMillis()));

            HttpServletRequest request = ContextUtils.getRequest();
            if (request != null) {
                operationLog.setIp(IpUtils.getIpAddress(request));
                Object[] args = joinPoint.getArgs();
                if (args != null && args.length > 0) {
                    StringBuilder params = new StringBuilder();
                    for (Object arg : args) {
                        if (arg != null && !(arg instanceof Principal) && !(arg instanceof HttpServletRequest)) {
                            try {
                                params.append(JSON.toJSONString(arg)).append(";");
                            } catch (Exception ex) {
                                params.append(arg.toString()).append(";");
                            }
                        }
                    }
                    if (params.length() > 0) {
                        operationLog.setRequestParams(params.toString());
                    }
                }
                Principal principal = request.getUserPrincipal();
                if (principal != null) {
                    operationLog.setOperator(principal.getName());
                } else {
                    Object[] args = joinPoint.getArgs();
                    if (args != null && args.length > 0) {
                        for (Object arg : args) {
                            if (arg != null && arg.getClass().getSimpleName().equals("Account")) {
                                try {
                                    Method getNameMethod = arg.getClass().getMethod("getName");
                                    Object name = getNameMethod.invoke(arg);
                                    if (name != null) {
                                        operationLog.setOperator(name.toString());
                                        break;
                                    }
                                } catch (Exception ignored) {
                                }
                            }
                        }
                    }
                }
            }

            this.operationLogService.saveLog(operationLog);
        } catch (Exception ex) {
            OperationLogAspect.log.error("保存操作日志失败: {}", ex.getMessage());
        }
    }
}
