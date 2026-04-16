package com.zoctan.api.service.impl;

import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.entity.OperationLog;
import com.zoctan.api.mapper.OperationLogMapper;
import com.zoctan.api.service.OperationLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * @author System
 * @date 2024/01/01
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class OperationLogServiceImpl extends AbstractService<OperationLog> implements OperationLogService {
    @Resource
    private OperationLogMapper operationLogMapper;

    @Override
    public void saveLog(OperationLog operationLog) {
        operationLogMapper.insertSelective(operationLog);
    }

    @Override
    public List<OperationLog> findByCondition(Map<String, Object> params) {
        return operationLogMapper.findByCondition(params);
    }
}
