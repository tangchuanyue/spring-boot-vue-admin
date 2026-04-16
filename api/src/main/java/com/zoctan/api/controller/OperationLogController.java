package com.zoctan.api.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zoctan.api.core.response.Result;
import com.zoctan.api.core.response.ResultGenerator;
import com.zoctan.api.entity.OperationLog;
import com.zoctan.api.service.OperationLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 操作日志控制器
 *
 * @author Zoctan
 * @date 2024/01/01
 */
@RestController
@RequestMapping("/operation-log")
public class OperationLogController {
  @Resource
  private OperationLogService operationLogService;

  /**
   * 查询操作日志列表（仅超级管理员可访问）
   */
  @PreAuthorize("hasAuthority('operation_log:list')")
  @GetMapping
  public Result list(
      @RequestParam(defaultValue = "0") final Integer page,
      @RequestParam(defaultValue = "0") final Integer size,
      @RequestParam(required = false) final String operationType,
      @RequestParam(required = false) final String username,
      @RequestParam(required = false) final String startTime,
      @RequestParam(required = false) final String endTime) {

    PageHelper.startPage(page, size);

    // 构建查询参数
    java.util.Map<String, Object> param = new java.util.HashMap<>();
    if (operationType != null && !operationType.isEmpty()) {
      param.put("operationType", operationType);
    }
    if (username != null && !username.isEmpty()) {
      param.put("username", username);
    }
    if (startTime != null && !startTime.isEmpty()) {
      param.put("startTime", startTime);
    }
    if (endTime != null && !endTime.isEmpty()) {
      param.put("endTime", endTime);
    }

    final List<OperationLog> list = this.operationLogService.findBy(param);
    final PageInfo<OperationLog> pageInfo = new PageInfo<>(list);
    return ResultGenerator.genOkResult(pageInfo);
  }

  /**
   * 搜索操作日志（仅超级管理员可访问）
   */
  @PreAuthorize("hasAuthority('operation_log:search')")
  @PostMapping("/search")
  public Result search(@RequestBody final Map<String, Object> param) {
    PageHelper.startPage((Integer) param.get("page"), (Integer) param.get("size"));
    final List<OperationLog> list = this.operationLogService.findBy(param);
    final PageInfo<OperationLog> pageInfo = new PageInfo<>(list);
    return ResultGenerator.genOkResult(pageInfo);
  }

  /**
   * 获取操作日志详情（仅超级管理员可访问）
   */
  @PreAuthorize("hasAuthority('operation_log:detail')")
  @GetMapping("/{id}")
  public Result detail(@PathVariable final Long id) {
    final OperationLog operationLog = this.operationLogService.getById(id);
    return ResultGenerator.genOkResult(operationLog);
  }
}
