package com.zoctan.api.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入结果DTO
 *
 * @author Zoctan
 * @date 2024/01/01
 */
@Data
public class ImportResultDto<T> {

    /** 成功数量 */
    private int successCount = 0;

    /** 失败数量 */
    private int failCount = 0;

    /** 总数量 */
    private int totalCount = 0;

    /** 错误列表 */
    private List<ErrorInfo> errorList = new ArrayList<>();

    /** 成功列表 */
    private List<T> successList = new ArrayList<>();

    /**
     * 添加错误信息
     *
     * @param rowNum 行号
     * @param errorMsg 错误信息
     */
    public void addError(int rowNum, String errorMsg) {
        ErrorInfo errorInfo = new ErrorInfo();
        errorInfo.setRowNum(rowNum);
        errorInfo.setErrorMsg(errorMsg);
        this.errorList.add(errorInfo);
        this.failCount++;
    }

    /**
     * 添加成功记录
     *
     * @param data 数据
     */
    public void addSuccess(T data) {
        this.successList.add(data);
        this.successCount++;
    }

    /**
     * 错误信息
     */
    @Data
    public static class ErrorInfo {
        /** 行号 */
        private int rowNum;
        /** 错误信息 */
        private String errorMsg;
    }
}
