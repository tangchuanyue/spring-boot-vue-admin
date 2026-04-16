package com.zoctan.api.service.impl;

import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.entity.OperationLog;
import com.zoctan.api.mapper.OperationLogMapper;
import com.zoctan.api.service.OperationLogService;
import com.zoctan.api.util.IpUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@Service
@Transactional(rollbackFor = Exception.class)
public class OperationLogServiceImpl extends AbstractService<OperationLog> implements OperationLogService {
  @Resource
  private OperationLogMapper operationLogMapper;

  @Override
  public List<OperationLog> findWithParam(Map<String, Object> params) {
    return operationLogMapper.findWithParam(params);
  }

  @Override
  public void saveLog(String username, String operationType, String description, String requestParams) {
    OperationLog log = new OperationLog();
    log.setUsername(username);
    log.setOperationType(operationType);
    log.setDescription(description);
    log.setIp(IpUtils.getIpAddress());
    log.setRequestParams(requestParams);
    this.save(log);
  }
}
