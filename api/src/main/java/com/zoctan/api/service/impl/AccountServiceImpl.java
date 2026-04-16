package com.zoctan.api.service.impl;

import com.zoctan.api.core.exception.ServiceException;
import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.dto.AccountDto;
import com.zoctan.api.dto.AccountImportDto;
import com.zoctan.api.dto.AccountWithRole;
import com.zoctan.api.dto.AccountWithRolePermission;
import com.zoctan.api.dto.ImportResult;
import com.zoctan.api.entity.Account;
import com.zoctan.api.entity.AccountRole;
import com.zoctan.api.entity.Role;
import com.zoctan.api.mapper.*;
import com.zoctan.api.service.AccountService;
import com.zoctan.api.util.ExcelUtils;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tk.mybatis.mapper.entity.Condition;

import javax.annotation.Resource;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.*;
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
  @Resource private RoleMapper roleMapper;
  @Resource private PermissionMapper permissionMapper;
  @Resource private PasswordEncoder passwordEncoder;
  private final Long defaultRoleId = 2L;
  private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

  @Override
  public List<AccountWithRole> listAllWithRole() {
    return this.accountMapper.listAllWithRole();
  }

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
        accountDto.setPassword(this.passwordEncoder.encode(accountDto.getPassword().trim()));
        final Account account = new Account();
        BeanUtils.copyProperties(accountDto, account);
        this.accountMapper.insertSelective(account);
        this.saveRole(account.getId(), accountDto.getRoleId());
      }
    }
  }

  private void saveRole(final Long accountId, Long roleId) {
    if (roleId == null) {
      roleId = this.defaultRoleId;
    }
    final AccountRole accountRole = new AccountRole();
    accountRole.setAccountId(accountId);
    accountRole.setRoleId(roleId);
    this.accountRoleMapper.insertSelective(accountRole);
  }

  @Override
  public void update(final Account account) {
    if (account.getPassword() != null && account.getPassword().length() >= 6) {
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

  @Override
  public byte[] exportAccounts() throws Exception {
    List<AccountWithRole> accountList = this.listAllWithRole();
    String[] headers = {"ID", "用户名", "邮箱", "角色", "注册时间", "上次登录时间"};
    List<List<Object>> dataList = new ArrayList<>();
    for (AccountWithRole account : accountList) {
      List<Object> row = new ArrayList<>();
      row.add(account.getId());
      row.add(account.getName());
      row.add(account.getEmail());
      row.add(account.getRoleName() != null ? account.getRoleName() : "");
      row.add(account.getRegisterTime() != null ? account.getRegisterTime().toString() : "");
      row.add(account.getLoginTime() != null ? account.getLoginTime().toString() : "从未登录");
      dataList.add(row);
    }
    return ExcelUtils.createExcel("账户列表", headers, dataList);
  }

  @Override
  public ImportResult importAccounts(MultipartFile file) throws Exception {
    ImportResult result = new ImportResult();
    List<AccountImportDto> validAccounts = new ArrayList<>();
    
    try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
      Sheet sheet = workbook.getSheetAt(0);
      int rowCount = 0;
      for (Row row : sheet) {
        rowCount++;
        if (rowCount == 1) {
          continue;
        }
        
        String username = getCellValue(row.getCell(1));
        String email = getCellValue(row.getCell(2));
        String roleName = getCellValue(row.getCell(3));
        
        if (username == null || username.trim().isEmpty()) {
          result.addError(rowCount, "用户名不能为空");
          continue;
        }
        
        if (email == null || email.trim().isEmpty() || !EMAIL_PATTERN.matcher(email).matches()) {
          result.addError(rowCount, "邮箱格式不正确");
          continue;
        }
        
        Role role = null;
        if (roleName != null && !roleName.trim().isEmpty()) {
          Condition roleCondition = new Condition(Role.class);
          roleCondition.createCriteria().andEqualTo("name", roleName);
          List<Role> roles = roleMapper.selectByCondition(roleCondition);
          if (roles.isEmpty()) {
            result.addError(rowCount, "角色不存在: " + roleName);
            continue;
          }
          role = roles.get(0);
        }
        
        AccountImportDto dto = new AccountImportDto();
        dto.setUsername(username.trim());
        dto.setEmail(email.trim());
        dto.setRoleName(roleName != null ? roleName.trim() : null);
        dto.setPassword("123456");
        validAccounts.add(dto);
        result.incrementSuccess();
      }
    }
    
    if (!validAccounts.isEmpty()) {
      saveOrUpdateBatch(validAccounts);
    }
    
    return result;
  }

  @Override
  public void saveOrUpdateBatch(List<AccountImportDto> accountList) {
    for (AccountImportDto dto : accountList) {
      Account existingAccount = this.getBy("name", dto.getUsername());
      
      if (existingAccount != null) {
        existingAccount.setEmail(dto.getEmail());
        this.accountMapper.updateByPrimaryKeySelective(existingAccount);
        
        Condition condition = new Condition(AccountRole.class);
        condition.createCriteria().andEqualTo("accountId", existingAccount.getId());
        this.accountRoleMapper.deleteByCondition(condition);
        
        Long roleId = defaultRoleId;
        if (dto.getRoleName() != null && !dto.getRoleName().isEmpty()) {
          Condition roleCondition = new Condition(Role.class);
          roleCondition.createCriteria().andEqualTo("name", dto.getRoleName());
          List<Role> roles = roleMapper.selectByCondition(roleCondition);
          if (!roles.isEmpty()) {
            roleId = roles.get(0).getId();
          }
        }
        AccountRole accountRole = new AccountRole();
        accountRole.setAccountId(existingAccount.getId());
        accountRole.setRoleId(roleId);
        this.accountRoleMapper.insertSelective(accountRole);
      } else {
        Account newAccount = new Account();
        newAccount.setName(dto.getUsername());
        newAccount.setEmail(dto.getEmail());
        newAccount.setPassword(this.passwordEncoder.encode(dto.getPassword()));
        newAccount.setRegisterTime(new Timestamp(System.currentTimeMillis()));
        this.accountMapper.insertSelective(newAccount);
        
        Long roleId = defaultRoleId;
        if (dto.getRoleName() != null && !dto.getRoleName().isEmpty()) {
          Condition roleCondition = new Condition(Role.class);
          roleCondition.createCriteria().andEqualTo("name", dto.getRoleName());
          List<Role> roles = roleMapper.selectByCondition(roleCondition);
          if (!roles.isEmpty()) {
            roleId = roles.get(0).getId();
          }
        }
        AccountRole accountRole = new AccountRole();
        accountRole.setAccountId(newAccount.getId());
        accountRole.setRoleId(roleId);
        this.accountRoleMapper.insertSelective(accountRole);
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
