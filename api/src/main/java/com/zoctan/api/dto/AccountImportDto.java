package com.zoctan.api.dto;

import lombok.Data;

@Data
public class AccountImportDto {
    private String username;
    private String email;
    private String roleName;
    private String password;
}
