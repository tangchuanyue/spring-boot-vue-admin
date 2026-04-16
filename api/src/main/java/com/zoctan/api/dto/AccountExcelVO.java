package com.zoctan.api.dto;

import lombok.Data;

@Data
public class AccountExcelVO {
    private Long id;
    private String name;
    private String email;
    private String role;
    private String registerTime;
    private String loginTime;
    private String password;
}
