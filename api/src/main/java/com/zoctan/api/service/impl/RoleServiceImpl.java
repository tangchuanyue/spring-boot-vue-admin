package com.zoctan.api.service.impl;

import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.dto.ImportResult;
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
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Condition;

import javax.annotation.Resource;
import java.sql.Timestamp;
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
    final Condition condition = new Condition(RolePermission.class);
    condition.createCriteria().andCondition("role_id = ", role.getId());
    this.rolePermissionMapper.deleteByCondition(condition);
    this.rolePermissionMapper.saveRolePermission(role.getId(), role.getPermissionIdList());
    this.roleMapper.updateTimeById(role.getId());
  }

  @Override
  public byte[] exportRoles() throws Exception {
    List<Role> roleList = this.listAll();
    String[] headers = {"ID", "角色名", "创建时间"};
    List<List<Object>> dataList = new ArrayList<>();
    for (Role role : roleList) {
      List<Object> row = new ArrayList<>();
      row.add(role.getId());
      row.add(role.getName());
      row.add(role.getCreateTime() != null ? role.getCreateTime().toString() : "");
      dataList.add(row);
    }
    return ExcelUtils.createExcel("角色列表", headers, dataList);
  }

  @Override
  public ImportResult importRoles(MultipartFile file) throws Exception {
    ImportResult result = new ImportResult();
    List<RoleImportDto> validRoles = new ArrayList<>();
    
    try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
      Sheet sheet = workbook.getSheetAt(0);
      int rowCount = 0;
      for (Row row : sheet) {
        rowCount++;
        if (rowCount == 1) {
          continue;
        }
        
        String name = getCellValue(row.getCell(1));
        
        if (name == null || name.trim().isEmpty()) {
          result.addError(rowCount, "角色名不能为空");
          continue;
        }
        
        RoleImportDto dto = new RoleImportDto();
        dto.setName(name.trim());
        validRoles.add(dto);
        result.incrementSuccess();
      }
    }
    
    if (!validRoles.isEmpty()) {
      saveOrUpdateBatch(validRoles);
    }
    
    return result;
  }

  @Override
  public void saveOrUpdateBatch(List<RoleImportDto> roleList) {
    for (RoleImportDto dto : roleList) {
      Condition condition = new Condition(Role.class);
      condition.createCriteria().andEqualTo("name", dto.getName());
      List<Role> existingRoles = roleMapper.selectByCondition(condition);
      
      if (!existingRoles.isEmpty()) {
        Role existingRole = existingRoles.get(0);
        existingRole.setUpdateTime(new Timestamp(System.currentTimeMillis()));
        this.roleMapper.updateByPrimaryKeySelective(existingRole);
      } else {
        Role newRole = new Role();
        newRole.setName(dto.getName());
        newRole.setCreateTime(new Timestamp(System.currentTimeMillis()));
        newRole.setUpdateTime(new Timestamp(System.currentTimeMillis()));
        this.roleMapper.insertSelective(newRole);
      }
    }
  }

  private String getCellValue(org.apache.poi.ss.usermodel.Cell cell) {
    if (cell == null) {
      return null;
    }
    switch (cell.getCellType()) {
      case STRING:
        return cell.getStringCellValue();
      case NUMERIC:
        return String.valueOf((long) cell.getNumericCellValue());
      case BOOLEAN:
        return String.valueOf(cell.getBooleanCellValue());
      default:
        return null;
    }
  }
}
