package com.zoctan.api.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * 角色导入DTO
 *
 * @author Zoctan
 * @date 2024/01/01
 */
@Data
public class RoleImportDto {

    /** 角色名 */
    @NotBlank(message = "角色名不能为空")
    private String name;

    /** 描述 */
    private String description;

    /** 权限ID列表（可选） */
    private List<Long> permissionIdList;

    /** 行号（用于错误提示） */
    private Integer rowNum;

    /** 错误信息 */
    private String errorMsg;
}
