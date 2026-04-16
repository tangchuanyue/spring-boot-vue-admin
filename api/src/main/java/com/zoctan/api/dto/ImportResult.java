package com.zoctan.api.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ImportResult {
    private int successCount;
    private int failCount;
    private List<ImportError> errors = new ArrayList<>();

    @Data
    public static class ImportError {
        private int row;
        private String reason;

        public ImportError(int row, String reason) {
            this.row = row;
            this.reason = reason;
        }
    }

    public void addError(int row, String reason) {
        this.errors.add(new ImportError(row, reason));
        this.failCount++;
    }

    public void incrementSuccess() {
        this.successCount++;
    }
}
