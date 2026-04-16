package com.zoctan.api.dto;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;

/**
 * 账户导入DTO
 *
 * @author Zoctan
 * @date 2024/01/01
 */
@Data
public class AccountImportDto {

    /** 用户名 */
    @NotBlank(message = "用户名不能为空")
    private String name;

    /** 邮箱 */
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 角色名 */
    @NotBlank(message = "角色不能为空")
    private String roleName;

    /** 密码（可选，为空则使用默认密码） */
    private String password;

    /** 行号（用于错误提示） */
    private Integer rowNum;

    /** 错误信息 */
    private String errorMsg;
}
