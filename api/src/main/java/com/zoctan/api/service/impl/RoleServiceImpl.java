package com.zoctan.api.service.impl;

import com.zoctan.api.core.exception.ServiceException;
import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.dto.ImportError;
import com.zoctan.api.dto.ImportResult;
import com.zoctan.api.dto.RoleExcelVO;
import com.zoctan.api.dto.RoleWithPermission;
import com.zoctan.api.dto.RoleWithResource;
import com.zoctan.api.entity.Role;
import com.zoctan.api.entity.RolePermission;
import com.zoctan.api.mapper.PermissionMapper;
import com.zoctan.api.mapper.RoleMapper;
import com.zoctan.api.mapper.RolePermissionMapper;
import com.zoctan.api.service.RoleService;
import com.zoctan.api.util.ExcelUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tk.mybatis.mapper.entity.Condition;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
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

  @Override
  public void exportExcel(HttpServletResponse response) {
    try {
      List<Role> roleList = this.roleMapper.selectAll();
      List<RoleExcelVO> voList = new ArrayList<>();
      for (Role role : roleList) {
        RoleExcelVO vo = new RoleExcelVO();
        BeanUtils.copyProperties(role, vo);
        voList.add(vo);
      }
      String[] headers = {"ID", "角色名", "描述", "创建时间"};
      String[] columns = {"id", "name", "description", "createTime"};
      ExcelUtils.exportExcel(response, "角色列表", headers, columns, voList, RoleExcelVO.class);
    } catch (Exception e) {
      throw new ServiceException("导出失败：" + e.getMessage());
    }
  }

  @Override
  public void exportTemplate(HttpServletResponse response) {
    try {
      String[] headers = {"角色名", "描述"};
      String[] columns = {"name", "description"};
      ExcelUtils.exportExcel(response, "角色导入模板", headers, columns, new ArrayList<>(), RoleExcelVO.class);
    } catch (Exception e) {
      throw new ServiceException("模板下载失败：" + e.getMessage());
    }
  }

  @Override
  public ImportResult<RoleExcelVO> previewAndValidate(InputStream inputStream) {
    try {
      String[] columns = {"name", "description"};
      List<RoleExcelVO> list = ExcelUtils.importExcel(inputStream, columns, RoleExcelVO.class);
      return validateRoleData(list);
    } catch (Exception e) {
      throw new ServiceException("解析Excel失败：" + e.getMessage());
    }
  }

  private ImportResult<RoleExcelVO> validateRoleData(List<RoleExcelVO> list) {
    List<ImportError> errors = new ArrayList<>();
    int successCount = 0;
    int failCount = 0;
    for (int i = 0; i < list.size(); i++) {
      int rowNum = i + 2;
      RoleExcelVO vo = list.get(i);
      boolean hasError = false;
      if (vo.getName() == null || vo.getName().trim().isEmpty()) {
        errors.add(new ImportError(rowNum, "角色名", "角色名不能为空"));
        hasError = true;
      }
      if (hasError) {
        failCount++;
      } else {
        successCount++;
      }
    }
    ImportResult<RoleExcelVO> result = new ImportResult<>();
    result.setSuccessCount(successCount);
    result.setFailCount(failCount);
    result.setErrors(errors);
    result.setPreviewData(list);
    return result;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public ImportResult<RoleExcelVO> executeImport(List<RoleExcelVO> list) {
    List<ImportError> errors = new ArrayList<>();
    int successCount = 0;
    int failCount = 0;
    for (int i = 0; i < list.size(); i++) {
      int rowNum = i + 2;
      RoleExcelVO vo = list.get(i);
      try {
        if (vo.getName() == null || vo.getName().trim().isEmpty()) {
          errors.add(new ImportError(rowNum, "角色名", "角色名不能为空"));
          failCount++;
          continue;
        }
        Condition condition = new Condition(Role.class);
        condition.createCriteria().andCondition("name = ", vo.getName());
        List<Role> existingRoles = this.roleMapper.selectByCondition(condition);
        if (existingRoles != null && !existingRoles.isEmpty()) {
          Role existingRole = existingRoles.get(0);
          existingRole.setUpdateTime(new Timestamp(System.currentTimeMillis()));
          this.roleMapper.updateByPrimaryKeySelective(existingRole);
        } else {
          Role newRole = new Role();
          newRole.setName(vo.getName());
          newRole.setCreateTime(new Timestamp(System.currentTimeMillis()));
          newRole.setUpdateTime(new Timestamp(System.currentTimeMillis()));
          this.roleMapper.insertSelective(newRole);
        }
        successCount++;
      } catch (Exception e) {
        failCount++;
        errors.add(new ImportError(rowNum, "系统错误", e.getMessage()));
      }
    }
    ImportResult<RoleExcelVO> result = new ImportResult<>();
    result.setSuccessCount(successCount);
    result.setFailCount(failCount);
    result.setErrors(errors);
    return result;
  }
}
