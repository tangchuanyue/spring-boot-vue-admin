package com.zoctan.api.mapper;

import com.zoctan.api.core.mapper.MyMapper;
import com.zoctan.api.entity.OperationLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author Zoctan
 * @date 2024/01/01
 */
public interface OperationLogMapper extends MyMapper<OperationLog> {

  /**
   * 根据条件查询操作日志
   *
   * @param param 查询参数
   * @return 日志列表
   */
  List<OperationLog> findBy(@Param("param") Map<String, Object> param);
}
