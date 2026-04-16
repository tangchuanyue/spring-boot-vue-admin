package com.zoctan.api.service;

import com.zoctan.api.core.service.Service;
import com.zoctan.api.entity.OperationLog;

import java.util.List;
import java.util.Map;

public interface OperationLogService extends Service<OperationLog> {
  List<OperationLog> findWithParam(Map<String, Object> params);

  void saveLog(String username, String operationType, String description, String requestParams);
}
