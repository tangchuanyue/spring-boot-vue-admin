package com.zoctan.api.service.impl;

import com.zoctan.api.core.exception.ServiceException;
import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.dto.AccountDto;
import com.zoctan.api.dto.AccountExcelVO;
import com.zoctan.api.dto.AccountWithRole;
import com.zoctan.api.dto.AccountWithRolePermission;
import com.zoctan.api.dto.ImportError;
import com.zoctan.api.dto.ImportResult;
import com.zoctan.api.entity.Account;
import com.zoctan.api.entity.AccountRole;
import com.zoctan.api.entity.Role;
import com.zoctan.api.mapper.*;
import com.zoctan.api.service.AccountService;
import com.zoctan.api.service.RoleService;
import com.zoctan.api.util.ExcelUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * @author Zoctan
 * @date 2018/06/09
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class AccountServiceImpl extends AbstractService<Account> implements AccountService {
  @Resource private AccountMapper accountMapper;
  @Resource private AccountRoleMapper accountRoleMapper;
  @Resource private PermissionMapper permissionMapper;
  @Resource private PasswordEncoder passwordEncoder;
  // 普通用户角色Id
  private final Long defaultRoleId = 2L;

  @Override
  public List<AccountWithRole> listAllWithRole() {
    return this.accountMapper.listAllWithRole();
  }

  /** 重写save方法，密码加密后再存 */
  @Override
  public void save(final AccountDto accountDto) {
    Account a = this.getBy("name", accountDto.getName());
    if (a != null) {
      throw new ServiceException("用户名已存在");
    } else {
      a = this.getBy("email", accountDto.getEmail());
      if (a != null) {
        throw new ServiceException("邮箱已存在");
      } else {
        // log.info("before password : {}", account.getPassword().trim());
        accountDto.setPassword(this.passwordEncoder.encode(accountDto.getPassword().trim()));
        // log.info("after password : {}", account.getPassword());
        final Account account = new Account();
        BeanUtils.copyProperties(accountDto, account);
        this.accountMapper.insertSelective(account);
        // log.info("Account<{}> id : {}", account.getName(), account.getId());
        this.saveRole(account.getId(), accountDto.getRoleId());
      }
    }
  }

  private void saveRole(final Long accountId, Long roleId) {
    // 如果没有指定角色Id，以默认普通用户roleId保存
    if (roleId == null) {
      roleId = this.defaultRoleId;
    }
    final AccountRole accountRole = new AccountRole();
    accountRole.setAccountId(accountId);
    accountRole.setRoleId(roleId);
    this.accountRoleMapper.insertSelective(accountRole);
  }

  /** 重写update方法 */
  @Override
  public void update(final Account account) {
    // 如果修改了密码
    if (account.getPassword() != null && account.getPassword().length() >= 6) {
      // 密码修改后需要加密
      account.setPassword(this.passwordEncoder.encode(account.getPassword().trim()));
    }
    this.accountMapper.updateByPrimaryKeySelective(account);
  }

  @Override
  public List<AccountWithRole> findWithRoleBy(final Map<String, Object> params) {
    return this.accountMapper.findWithRoleBy(params);
  }

  @Override
  public AccountWithRolePermission findDetailBy(final String column, final Object params) {
    final Map<String, Object> map = new HashMap<>(1);
    map.put(column, params);
    return this.accountMapper.findDetailBy(map);
  }

  @Override
  public AccountWithRolePermission findDetailByName(final String name)
      throws UsernameNotFoundException {
    final AccountWithRolePermission account = this.findDetailBy("name", name);
    if (account == null) {
      throw new UsernameNotFoundException("没有找到该用户名");
    }
    if ("超级管理员".equals(account.getRoleName())) {
      // 超级管理员所有权限都有
      account.setPermissionCodeList(this.permissionMapper.listAllCode());
    }
    return account;
  }

  @Override
  public boolean verifyPassword(final String rawPassword, final String encodedPassword) {
    return this.passwordEncoder.matches(rawPassword, encodedPassword);
  }

  @Override
  public void updateLoginTimeByName(final String name) {
    this.accountMapper.updateLoginTimeByName(name);
  }

  @Resource
  private RoleService roleService;

  private static final String EMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

  @Override
  public void exportExcel(HttpServletResponse response) {
    try {
      List<AccountWithRole> accountList = this.accountMapper.listAllWithRole();
      List<AccountExcelVO> voList = new ArrayList<>();
      for (AccountWithRole account : accountList) {
        AccountExcelVO vo = new AccountExcelVO();
        BeanUtils.copyProperties(account, vo);
        voList.add(vo);
      }
      String[] headers = {"ID", "用户名", "邮箱", "角色", "注册时间", "上次登录时间"};
      String[] columns = {"id", "name", "email", "roleName", "registerTime", "loginTime"};
      ExcelUtils.exportExcel(response, "账户列表", headers, columns, voList, AccountExcelVO.class);
    } catch (Exception e) {
      throw new ServiceException("导出失败：" + e.getMessage());
    }
  }

  @Override
  public void exportTemplate(HttpServletResponse response) {
    try {
      String[] headers = {"用户名", "邮箱", "密码", "角色"};
      String[] columns = {"name", "email", "password", "role"};
      ExcelUtils.exportExcel(response, "账户导入模板", headers, columns, new ArrayList<>(), AccountExcelVO.class);
    } catch (Exception e) {
      throw new ServiceException("模板下载失败：" + e.getMessage());
    }
  }

  @Override
  public ImportResult<AccountExcelVO> previewAndValidate(InputStream inputStream) {
    try {
      String[] columns = {"name", "email", "password", "role"};
      List<AccountExcelVO> list = ExcelUtils.importExcel(inputStream, columns, AccountExcelVO.class);
      return validateAccountData(list);
    } catch (Exception e) {
      throw new ServiceException("解析Excel失败：" + e.getMessage());
    }
  }

  private ImportResult<AccountExcelVO> validateAccountData(List<AccountExcelVO> list) {
    List<ImportError> errors = new ArrayList<>();
    int successCount = 0;
    int failCount = 0;
    List<Role> roleList = roleService.listAll();
    Map<String, Long> roleMap = new HashMap<>();
    for (Role role : roleList) {
      roleMap.put(role.getName(), role.getId());
    }
    for (int i = 0; i < list.size(); i++) {
      int rowNum = i + 2;
      AccountExcelVO vo = list.get(i);
      boolean hasError = false;
      if (vo.getName() == null || vo.getName().trim().isEmpty()) {
        errors.add(new ImportError(rowNum, "用户名", "用户名不能为空"));
        hasError = true;
      }
      if (vo.getEmail() == null || vo.getEmail().trim().isEmpty()) {
        errors.add(new ImportError(rowNum, "邮箱", "邮箱不能为空"));
        hasError = true;
      } else if (!Pattern.matches(EMAIL_PATTERN, vo.getEmail())) {
        errors.add(new ImportError(rowNum, "邮箱", "邮箱格式不正确"));
        hasError = true;
      }
      if (vo.getRole() == null || vo.getRole().trim().isEmpty()) {
        errors.add(new ImportError(rowNum, "角色", "角色不能为空"));
        hasError = true;
      } else if (!roleMap.containsKey(vo.getRole())) {
        errors.add(new ImportError(rowNum, "角色", "角色不存在"));
        hasError = true;
      }
      if (hasError) {
        failCount++;
      } else {
        successCount++;
      }
    }
    ImportResult<AccountExcelVO> result = new ImportResult<>();
    result.setSuccessCount(successCount);
    result.setFailCount(failCount);
    result.setErrors(errors);
    result.setPreviewData(list);
    return result;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public ImportResult<AccountExcelVO> executeImport(List<AccountExcelVO> list) {
    List<ImportError> errors = new ArrayList<>();
    int successCount = 0;
    int failCount = 0;
    List<Role> roleList = roleService.listAll();
    Map<String, Long> roleMap = new HashMap<>();
    for (Role role : roleList) {
      roleMap.put(role.getName(), role.getId());
    }
    for (int i = 0; i < list.size(); i++) {
      int rowNum = i + 2;
      AccountExcelVO vo = list.get(i);
      try {
        boolean hasError = false;
        if (vo.getName() == null || vo.getName().trim().isEmpty()) {
          errors.add(new ImportError(rowNum, "用户名", "用户名不能为空"));
          hasError = true;
        }
        if (vo.getEmail() == null || vo.getEmail().trim().isEmpty()) {
          errors.add(new ImportError(rowNum, "邮箱", "邮箱不能为空"));
          hasError = true;
        } else if (!Pattern.matches(EMAIL_PATTERN, vo.getEmail())) {
          errors.add(new ImportError(rowNum, "邮箱", "邮箱格式不正确"));
          hasError = true;
        }
        if (vo.getRole() == null || vo.getRole().trim().isEmpty()) {
          errors.add(new ImportError(rowNum, "角色", "角色不能为空"));
          hasError = true;
        } else if (!roleMap.containsKey(vo.getRole())) {
          errors.add(new ImportError(rowNum, "角色", "角色不存在"));
          hasError = true;
        }
        if (hasError) {
          failCount++;
          continue;
        }
        Account existingAccount = this.getBy("name", vo.getName());
        if (existingAccount != null) {
          existingAccount.setEmail(vo.getEmail());
          if (vo.getPassword() != null && !vo.getPassword().trim().isEmpty()) {
            existingAccount.setPassword(this.passwordEncoder.encode(vo.getPassword().trim()));
          }
          this.update(existingAccount);
          AccountRole accountRole = new AccountRole();
          accountRole.setAccountId(existingAccount.getId());
          accountRole.setRoleId(roleMap.get(vo.getRole()));
          this.accountRoleMapper.delete(accountRole);
          this.accountRoleMapper.insertSelective(accountRole);
        } else {
          Account newAccount = new Account();
          newAccount.setName(vo.getName());
          newAccount.setEmail(vo.getEmail());
          if (vo.getPassword() != null && !vo.getPassword().trim().isEmpty()) {
            newAccount.setPassword(this.passwordEncoder.encode(vo.getPassword().trim()));
          } else {
            newAccount.setPassword(this.passwordEncoder.encode("123456"));
          }
          newAccount.setRegisterTime(new Timestamp(System.currentTimeMillis()));
          this.accountMapper.insertSelective(newAccount);
          AccountRole accountRole = new AccountRole();
          accountRole.setAccountId(newAccount.getId());
          accountRole.setRoleId(roleMap.get(vo.getRole()));
          this.accountRoleMapper.insertSelective(accountRole);
        }
        successCount++;
      } catch (Exception e) {
        failCount++;
        errors.add(new ImportError(rowNum, "系统错误", e.getMessage()));
      }
    }
    ImportResult<AccountExcelVO> result = new ImportResult<>();
    result.setSuccessCount(successCount);
    result.setFailCount(failCount);
    result.setErrors(errors);
    return result;
  }
}
