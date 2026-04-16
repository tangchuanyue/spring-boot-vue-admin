package com.zoctan.api.mapper;

import com.zoctan.api.core.mapper.MyMapper;
import com.zoctan.api.entity.OperationLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author System
 * @date 2024/01/01
 */
public interface OperationLogMapper extends MyMapper<OperationLog> {
    List<OperationLog> findByCondition(Map<String, Object> params);
}
