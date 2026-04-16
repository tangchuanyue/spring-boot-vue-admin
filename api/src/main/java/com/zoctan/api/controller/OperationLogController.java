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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author System
 * @date 2024/01/01
 */
@RestController
@RequestMapping("/operation-log")
public class OperationLogController {
    @Resource
    private OperationLogService operationLogService;

    @PreAuthorize("hasAuthority('operation-log:list')")
    @GetMapping
    public Result list(
            @RequestParam(defaultValue = "0") final Integer page,
            @RequestParam(defaultValue = "0") final Integer size) {
        PageHelper.startPage(page, size);
        final List<OperationLog> list = this.operationLogService.listAll();
        final PageInfo<OperationLog> pageInfo = new PageInfo<>(list);
        return ResultGenerator.genOkResult(pageInfo);
    }

    @PreAuthorize("hasAuthority('operation-log:list')")
    @PostMapping("/search")
    public Result search(@RequestBody final Map<String, Object> param) {
        PageHelper.startPage((Integer) param.get("page"), (Integer) param.get("size"));
        final Map<String, Object> condition = new HashMap<>();
        if (param.get("operator") != null && !"".equals(param.get("operator"))) {
            condition.put("operator", param.get("operator"));
        }
        if (param.get("operationType") != null && !"".equals(param.get("operationType"))) {
            condition.put("operationType", param.get("operationType"));
        }
        if (param.get("startTime") != null && !"".equals(param.get("startTime"))) {
            condition.put("startTime", param.get("startTime"));
        }
        if (param.get("endTime") != null && !"".equals(param.get("endTime"))) {
            condition.put("endTime", param.get("endTime"));
        }
        final List<OperationLog> list = this.operationLogService.findByCondition(condition);
        final PageInfo<OperationLog> pageInfo = new PageInfo<>(list);
        return ResultGenerator.genOkResult(pageInfo);
    }
}
