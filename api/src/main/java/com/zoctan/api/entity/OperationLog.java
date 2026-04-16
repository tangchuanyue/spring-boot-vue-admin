package com.zoctan.api.entity;

import lombok.Data;

import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import java.sql.Timestamp;

/**
 * @author System
 * @date 2024/01/01
 */
@Data
public class OperationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Timestamp operationTime;

    private String operator;

    private String operationType;

    private String operationDesc;

    private String ip;

    private String requestParams;
}
