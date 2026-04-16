package com.zoctan.api.service;

import com.zoctan.api.core.service.Service;
import com.zoctan.api.dto.ImportResultDto;
import com.zoctan.api.dto.RoleImportDto;
import com.zoctan.api.dto.RoleWithPermission;
import com.zoctan.api.dto.RoleWithResource;
import com.zoctan.api.entity.Role;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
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
   * 导出所有角色到Excel
   *
   * @param response HttpServletResponse
   * @throws IOException IOException
   */
  void exportAllToExcel(HttpServletResponse response) throws IOException;

  /**
   * 下载角色导入模板
   *
   * @param response HttpServletResponse
   * @throws IOException IOException
   */
  void downloadImportTemplate(HttpServletResponse response) throws IOException;

  /**
   * 从Excel导入角色
   *
   * @param inputStream 输入流
   * @return 导入结果
   */
  ImportResultDto<RoleImportDto> importFromExcel(InputStream inputStream);
}
