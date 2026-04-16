package com.zoctan.api.service;

import com.zoctan.api.core.service.Service;
import com.zoctan.api.dto.AccountDto;
import com.zoctan.api.dto.AccountImportDto;
import com.zoctan.api.dto.AccountWithRole;
import com.zoctan.api.dto.AccountWithRolePermission;
import com.zoctan.api.dto.ImportResultDto;
import com.zoctan.api.entity.Account;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * @author Zoctan
 * @date 2018/06/09
 */
public interface AccountService extends Service<Account> {
  /**
   * 保存用户
   *
   * @param accountDto 用户
   */
  void save(AccountDto accountDto);

  /**
   * 获取所有用户以及对应角色
   *
   * @return 用户列表
   */
  List<AccountWithRole> listAllWithRole();

  /**
   * 按条件查询用户
   *
   * @param params 参数
   * @return 用户列表
   */
  List<AccountWithRole> findWithRoleBy(final Map<String, Object> params);

  /**
   * 按条件查询用户信息
   *
   * @param column 列名
   * @param params 参数
   * @return 用户
   */
  AccountWithRolePermission findDetailBy(String column, Object params);

  /**
   * 按用户名查询用户信息
   *
   * @param name 用户名
   * @return 用户
   * @throws UsernameNotFoundException 用户名找不到
   */
  AccountWithRolePermission findDetailByName(String name) throws UsernameNotFoundException;

  /**
   * 按用户名更新最后一次登录时间
   *
   * @param name 用户名
   */
  void updateLoginTimeByName(String name);

  /**
   * 验证用户密码
   *
   * @param rawPassword 原密码
   * @param encodedPassword 加密后的密码
   * @return boolean
   */
  boolean verifyPassword(String rawPassword, String encodedPassword);

  /**
   * 导出所有账户到Excel
   *
   * @param response HttpServletResponse
   * @throws IOException IOException
   */
  void exportAllToExcel(HttpServletResponse response) throws IOException;

  /**
   * 下载账户导入模板
   *
   * @param response HttpServletResponse
   * @throws IOException IOException
   */
  void downloadImportTemplate(HttpServletResponse response) throws IOException;

  /**
   * 从Excel导入账户
   *
   * @param inputStream 输入流
   * @return 导入结果
   */
  ImportResultDto<AccountImportDto> importFromExcel(InputStream inputStream);
}
