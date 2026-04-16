package com.zoctan.api.service;

import com.zoctan.api.core.service.Service;
import com.zoctan.api.entity.OperationLog;

import java.util.List;
import java.util.Map;

/**
 * @author Zoctan
 * @date 2024/01/01
 */
public interface OperationLogService extends Service<OperationLog> {

  /**
   * 根据条件查询操作日志
   *
   * @param param 查询参数
   * @return 日志列表
   */
  List<OperationLog> findBy(Map<String, Object> param);
}
