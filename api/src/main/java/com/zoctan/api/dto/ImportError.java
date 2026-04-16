package com.zoctan.api.dto;

import lombok.Data;

@Data
public class ImportError {
    private Integer rowNum;
    private String field;
    private String message;

    public ImportError(Integer rowNum, String field, String message) {
        this.rowNum = rowNum;
        this.field = field;
        this.message = message;
    }
}
