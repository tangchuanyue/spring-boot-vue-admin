package com.zoctan.api.service.impl;

import com.zoctan.api.core.exception.ServiceException;
import com.zoctan.api.core.service.AbstractService;
import com.zoctan.api.dto.AccountDto;
import com.zoctan.api.dto.AccountImportDto;
import com.zoctan.api.dto.AccountWithRole;
import com.zoctan.api.dto.AccountWithRolePermission;
import com.zoctan.api.dto.ImportResultDto;
import com.zoctan.api.entity.Account;
import com.zoctan.api.entity.AccountRole;
import com.zoctan.api.entity.Role;
import com.zoctan.api.mapper.*;
import com.zoctan.api.service.AccountService;
import com.zoctan.api.util.ExcelUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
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
  @Resource private RoleMapper roleMapper;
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

  // Excel表头
  private static final String[] ACCOUNT_HEADERS = {"ID", "用户名", "邮箱", "角色", "注册时间", "上次登录时间"};
  private static final String[] IMPORT_HEADERS = {"用户名", "邮箱", "角色", "密码（可选）"};
  private static final String DEFAULT_PASSWORD = "123456";
  private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

  @Override
  public void exportAllToExcel(HttpServletResponse response) throws IOException {
    List<AccountWithRole> accountList = this.listAllWithRole();

    Workbook workbook = ExcelUtils.createWorkbook("账户列表", ACCOUNT_HEADERS);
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
    for (AccountWithRole account : accountList) {
      Row row = sheet.createRow(rowNum++);

      Cell cell0 = row.createCell(0);
      cell0.setCellValue(account.getId());
      cell0.setCellStyle(dataStyle);

      Cell cell1 = row.createCell(1);
      cell1.setCellValue(account.getName());
      cell1.setCellStyle(dataStyle);

      Cell cell2 = row.createCell(2);
      cell2.setCellValue(account.getEmail());
      cell2.setCellStyle(dataStyle);

      Cell cell3 = row.createCell(3);
      cell3.setCellValue(account.getRoleName() != null ? account.getRoleName() : "");
      cell3.setCellStyle(dataStyle);

      Cell cell4 = row.createCell(4);
      cell4.setCellValue(account.getRegisterTime() != null ? dateFormat.format(account.getRegisterTime()) : "");
      cell4.setCellStyle(dataStyle);

      Cell cell5 = row.createCell(5);
      cell5.setCellValue(account.getLoginTime() != null ? dateFormat.format(account.getLoginTime()) : "从未登录");
      cell5.setCellStyle(dataStyle);
    }

    // 自动调整列宽
    for (int i = 0; i < ACCOUNT_HEADERS.length; i++) {
      sheet.autoSizeColumn(i);
    }

    ExcelUtils.setResponseHeader(response, "账户列表.xlsx");
    workbook.write(response.getOutputStream());
    workbook.close();
  }

  @Override
  public void downloadImportTemplate(HttpServletResponse response) throws IOException {
    Workbook workbook = ExcelUtils.createWorkbook("账户导入模板", IMPORT_HEADERS);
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
    exampleRow.createCell(0).setCellValue("zhangsan");
    exampleRow.createCell(1).setCellValue("zhangsan@example.com");
    exampleRow.createCell(2).setCellValue("普通用户");
    exampleRow.createCell(3).setCellValue("（可选，为空则使用默认密码）");

    for (int i = 0; i < IMPORT_HEADERS.length; i++) {
      exampleRow.getCell(i).setCellStyle(exampleStyle);
    }

    // 自动调整列宽
    for (int i = 0; i < IMPORT_HEADERS.length; i++) {
      sheet.autoSizeColumn(i);
    }

    ExcelUtils.setResponseHeader(response, "账户导入模板.xlsx");
    workbook.write(response.getOutputStream());
    workbook.close();
  }

  @Override
  public ImportResultDto<AccountImportDto> importFromExcel(InputStream inputStream) {
    ImportResultDto<AccountImportDto> result = new ImportResultDto<>();

    try (Workbook workbook = ExcelUtils.readExcel(inputStream)) {
      Sheet sheet = workbook.getSheetAt(0);

      // 验证表头
      Row headerRow = sheet.getRow(0);
      if (!ExcelUtils.validateHeaders(headerRow, IMPORT_HEADERS)) {
        result.addError(0, "模板格式不正确，请使用系统提供的模板");
        return result;
      }

      // 获取所有角色用于验证
      List<Role> allRoles = this.roleMapper.selectAll();
      Map<String, Long> roleNameToIdMap = new HashMap<>();
      for (Role role : allRoles) {
        roleNameToIdMap.put(role.getName(), role.getId());
      }

      // 从第二行开始读取数据
      for (int i = 1; i <= sheet.getLastRowNum(); i++) {
        Row row = sheet.getRow(i);
        if (row == null) {
          continue;
        }

        AccountImportDto importDto = new AccountImportDto();
        importDto.setRowNum(i + 1);

        // 读取用户名
        String name = ExcelUtils.getCellStringValue(row.getCell(0));
        importDto.setName(name);

        // 读取邮箱
        String email = ExcelUtils.getCellStringValue(row.getCell(1));
        importDto.setEmail(email);

        // 读取角色
        String roleName = ExcelUtils.getCellStringValue(row.getCell(2));
        importDto.setRoleName(roleName);

        // 读取密码（可选）
        String password = ExcelUtils.getCellStringValue(row.getCell(3));
        importDto.setPassword(password);

        result.setTotalCount(result.getTotalCount() + 1);

        // 验证数据
        StringBuilder errorMsg = new StringBuilder();

        if (!StringUtils.hasText(name)) {
          errorMsg.append("用户名不能为空；");
        }

        if (!StringUtils.hasText(email)) {
          errorMsg.append("邮箱不能为空；");
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
          errorMsg.append("邮箱格式不正确；");
        }

        if (!StringUtils.hasText(roleName)) {
          errorMsg.append("角色不能为空；");
        } else if (!roleNameToIdMap.containsKey(roleName)) {
          errorMsg.append("角色不存在；");
        }

        if (errorMsg.length() > 0) {
          result.addError(i + 1, errorMsg.toString());
          continue;
        }

        try {
          // 检查用户名是否已存在
          Account existingAccount = this.getBy("name", name);

          AccountDto accountDto = new AccountDto();
          accountDto.setName(name);
          accountDto.setEmail(email);
          accountDto.setRoleId(roleNameToIdMap.get(roleName));

          if (StringUtils.hasText(password)) {
            accountDto.setPassword(password);
          } else {
            accountDto.setPassword(DEFAULT_PASSWORD);
          }

          if (existingAccount != null) {
            // 更新已有账户
            existingAccount.setEmail(email);
            if (StringUtils.hasText(password)) {
              existingAccount.setPassword(password);
            }
            this.update(existingAccount);

            // 更新角色关联
            AccountRole accountRole = new AccountRole();
            accountRole.setAccountId(existingAccount.getId());
            accountRole.setRoleId(roleNameToIdMap.get(roleName));
            // 先删除旧的角色关联
            this.accountRoleMapper.delete(accountRole);
            // 添加新的角色关联
            this.accountRoleMapper.insertSelective(accountRole);
          } else {
            // 创建新账户
            this.save(accountDto);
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
