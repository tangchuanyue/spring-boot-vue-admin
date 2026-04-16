package com.zoctan.api.service;

import com.zoctan.api.core.service.Service;
import com.zoctan.api.entity.OperationLog;

import java.util.List;
import java.util.Map;

/**
 * @author System
 * @date 2024/01/01
 */
public interface OperationLogService extends Service<OperationLog> {
    void saveLog(OperationLog operationLog);

    List<OperationLog> findByCondition(Map<String, Object> params);
}
