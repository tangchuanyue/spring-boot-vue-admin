package com.zoctan.api.dto;

import lombok.Data;

import java.util.List;

@Data
public class ImportResult<T> {
    private Integer successCount;
    private Integer failCount;
    private List<ImportError> errors;
    private List<T> previewData;

    public ImportResult() {
    }

    public ImportResult(Integer successCount, Integer failCount, List<ImportError> errors, List<T> previewData) {
        this.successCount = successCount;
        this.failCount = failCount;
        this.errors = errors;
        this.previewData = previewData;
    }
}
