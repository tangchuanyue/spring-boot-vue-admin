package com.zoctan.api.service;

import com.zoctan.api.core.service.Service;
import com.zoctan.api.dto.ImportResult;
import com.zoctan.api.dto.RoleExcelVO;
import com.zoctan.api.dto.RoleWithPermission;
import com.zoctan.api.dto.RoleWithResource;
import com.zoctan.api.entity.Role;

import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.util.List;

/**
 * @author Zoctan
 * @date 2018/06/09
 */
public interface RoleService extends Service<Role> {

  /**
   * 新建角色
   *
   * @param roleWithPermission 带权限列表的角色
   */
  void save(RoleWithPermission roleWithPermission);

  /**
   * 更新角色
   *
   * @param roleWithPermission 带权限列表的角色
   */
  void update(RoleWithPermission roleWithPermission);

  /**
   * 获取所有角色以及对应的权限
   *
   * @return 角色可控资源列表
   */
  List<RoleWithResource> listRoleWithPermission();

  /**
   * 导出角色列表到Excel
   *
   * @param response HttpServletResponse
   */
  void exportExcel(HttpServletResponse response);

  /**
   * 下载角色导入模板
   *
   * @param response HttpServletResponse
   */
  void exportTemplate(HttpServletResponse response);

  /**
   * 预览导入的角色数据并校验
   *
   * @param inputStream 文件流
   * @return 导入结果
   */
  ImportResult<RoleExcelVO> previewAndValidate(InputStream inputStream);

  /**
   * 执行角色导入
   *
   * @param list 角色列表
   * @return 导入结果
   */
  ImportResult<RoleExcelVO> executeImport(List<RoleExcelVO> list);
}
