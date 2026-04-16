package com.zoctan.api.service.impl;

import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.dto.ImportResultDto;
import com.zoctan.api.dto.RoleImportDto;
import com.zoctan.api.dto.RoleWithPermission;
import com.zoctan.api.dto.RoleWithResource;
import com.zoctan.api.entity.Role;
import com.zoctan.api.entity.RolePermission;
import com.zoctan.api.mapper.PermissionMapper;
import com.zoctan.api.mapper.RoleMapper;
import com.zoctan.api.mapper.RolePermissionMapper;
import com.zoctan.api.service.RoleService;
import com.zoctan.api.util.ExcelUtils;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tk.mybatis.mapper.entity.Condition;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Zoctan
 * @date 2018/06/09
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class RoleServiceImpl extends AbstractService<Role> implements RoleService {
  @Resource private RoleMapper roleMapper;
  @Resource private PermissionMapper permissionMapper;
  @Resource private RolePermissionMapper rolePermissionMapper;

  @Override
  public List<RoleWithResource> listRoleWithPermission() {
    // 由于mybatis在嵌套查询时和pagehelper有冲突
    // 暂时用for循环代替
    final List<RoleWithResource> roles = this.roleMapper.listRoles();
    roles.forEach(
        role -> {
          final List<com.zoctan.api.entity.Resource> resources =
              this.permissionMapper.listRoleWithResourceByRoleId(role.getId());
          role.setResourceList(resources);
        });
    return roles;
  }

  @Override
  public void save(final RoleWithPermission role) {
    this.roleMapper.insert(role);
    this.rolePermissionMapper.saveRolePermission(role.getId(), role.getPermissionIdList());
  }

  @Override
  public void update(final RoleWithPermission role) {
    // 删掉所有权限，再添加回去
    final Condition condition = new Condition(RolePermission.class);
    condition.createCriteria().andCondition("role_id = ", role.getId());
    this.rolePermissionMapper.deleteByCondition(condition);
    this.rolePermissionMapper.saveRolePermission(role.getId(), role.getPermissionIdList());
    this.roleMapper.updateTimeById(role.getId());
  }

  // Excel表头
  private static final String[] ROLE_HEADERS = {"ID", "角色名", "描述", "创建时间"};
  private static final String[] IMPORT_HEADERS = {"角色名", "描述"};

  @Override
  public void exportAllToExcel(HttpServletResponse response) throws IOException {
    List<Role> roleList = this.listAll();

    Workbook workbook = ExcelUtils.createWorkbook("角色列表", ROLE_HEADERS);
    Sheet sheet = workbook.getSheetAt(0);

    // 创建数据样式
    CellStyle dataStyle = workbook.createCellStyle();
    dataStyle.setBorderBottom(BorderStyle.THIN);
    dataStyle.setBorderLeft(BorderStyle.THIN);
    dataStyle.setBorderRight(BorderStyle.THIN);
    dataStyle.setBorderTop(BorderStyle.THIN);

    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    // 填充数据
    int rowNum = 1;
    for (Role role : roleList) {
      Row row = sheet.createRow(rowNum++);

      Cell cell0 = row.createCell(0);
      cell0.setCellValue(role.getId());
      cell0.setCellStyle(dataStyle);

      Cell cell1 = row.createCell(1);
      cell1.setCellValue(role.getName());
      cell1.setCellStyle(dataStyle);

      Cell cell2 = row.createCell(2);
      cell2.setCellValue(""); // 角色实体没有描述字段，留空
      cell2.setCellStyle(dataStyle);

      Cell cell3 = row.createCell(3);
      cell3.setCellValue(role.getCreateTime() != null ? dateFormat.format(role.getCreateTime()) : "");
      cell3.setCellStyle(dataStyle);
    }

    // 自动调整列宽
    for (int i = 0; i < ROLE_HEADERS.length; i++) {
      sheet.autoSizeColumn(i);
    }

    ExcelUtils.setResponseHeader(response, "角色列表.xlsx");
    workbook.write(response.getOutputStream());
    workbook.close();
  }

  @Override
  public void downloadImportTemplate(HttpServletResponse response) throws IOException {
    Workbook workbook = ExcelUtils.createWorkbook("角色导入模板", IMPORT_HEADERS);
    Sheet sheet = workbook.getSheetAt(0);

    // 创建示例数据样式（灰色背景）
    CellStyle exampleStyle = workbook.createCellStyle();
    exampleStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
    exampleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
    exampleStyle.setBorderBottom(BorderStyle.THIN);
    exampleStyle.setBorderLeft(BorderStyle.THIN);
    exampleStyle.setBorderRight(BorderStyle.THIN);
    exampleStyle.setBorderTop(BorderStyle.THIN);

    // 添加示例数据行
    Row exampleRow = sheet.createRow(1);
    exampleRow.createCell(0).setCellValue("新角色");
    exampleRow.createCell(1).setCellValue("角色描述信息");

    for (int i = 0; i < IMPORT_HEADERS.length; i++) {
      exampleRow.getCell(i).setCellStyle(exampleStyle);
    }

    // 自动调整列宽
    for (int i = 0; i < IMPORT_HEADERS.length; i++) {
      sheet.autoSizeColumn(i);
    }

    ExcelUtils.setResponseHeader(response, "角色导入模板.xlsx");
    workbook.write(response.getOutputStream());
    workbook.close();
  }

  @Override
  public ImportResultDto<RoleImportDto> importFromExcel(InputStream inputStream) {
    ImportResultDto<RoleImportDto> result = new ImportResultDto<>();

    try (Workbook workbook = ExcelUtils.readExcel(inputStream)) {
      Sheet sheet = workbook.getSheetAt(0);

      // 验证表头
      Row headerRow = sheet.getRow(0);
      if (!ExcelUtils.validateHeaders(headerRow, IMPORT_HEADERS)) {
        result.addError(0, "模板格式不正确，请使用系统提供的模板");
        return result;
      }

      // 从第二行开始读取数据
      for (int i = 1; i <= sheet.getLastRowNum(); i++) {
        Row row = sheet.getRow(i);
        if (row == null) {
          continue;
        }

        RoleImportDto importDto = new RoleImportDto();
        importDto.setRowNum(i + 1);

        // 读取角色名
        String name = ExcelUtils.getCellStringValue(row.getCell(0));
        importDto.setName(name);

        // 读取描述
        String description = ExcelUtils.getCellStringValue(row.getCell(1));
        importDto.setDescription(description);

        result.setTotalCount(result.getTotalCount() + 1);

        // 验证数据
        StringBuilder errorMsg = new StringBuilder();

        if (!StringUtils.hasText(name)) {
          errorMsg.append("角色名不能为空；");
        }

        if (errorMsg.length() > 0) {
          result.addError(i + 1, errorMsg.toString());
          continue;
        }

        try {
          // 检查角色名是否已存在
          Role existingRole = this.getBy("name", name);

          if (existingRole != null) {
            // 更新已有角色（只更新描述，不更新权限）
            // 由于Role实体没有description字段，这里只更新时间
            this.roleMapper.updateTimeById(existingRole.getId());
          } else {
            // 创建新角色
            Role newRole = new Role();
            newRole.setName(name);
            newRole.setCreateTime(new Timestamp(System.currentTimeMillis()));
            newRole.setUpdateTime(new Timestamp(System.currentTimeMillis()));
            this.roleMapper.insertSelective(newRole);
          }

          result.addSuccess(importDto);
        } catch (Exception e) {
          result.addError(i + 1, "保存失败：" + e.getMessage());
        }
      }
    } catch (IOException e) {
      result.addError(0, "读取Excel文件失败：" + e.getMessage());
    }

    return result;
  }
}
