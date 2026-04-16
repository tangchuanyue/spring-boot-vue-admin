package com.zoctan.api.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zoctan.api.core.jwt.JwtUtil;
import com.zoctan.api.core.response.Result;
import com.zoctan.api.core.response.ResultGenerator;
import com.zoctan.api.dto.AccountDto;
import com.zoctan.api.dto.AccountWithRole;
import com.zoctan.api.dto.ImportResult;
import com.zoctan.api.entity.Account;
import com.zoctan.api.service.AccountService;
import com.zoctan.api.service.impl.AccountDetailsServiceImpl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.net.URLEncoder;
import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * @author Zoctan
 * @date 2018/06/09
 */
@RestController
@RequestMapping("/account")
@Validated
public class AccountController {
  @Resource private AccountService accountService;
  @Resource private AccountDetailsServiceImpl userDetailsService;
  @Resource private JwtUtil jwtUtil;

  @PostMapping
  public Result register(
      @RequestBody @Valid final AccountDto account, final BindingResult bindingResult) {
    if (bindingResult.hasErrors()) {
      final String msg = bindingResult.getFieldError().getDefaultMessage();
      return ResultGenerator.genFailedResult(msg);
    } else {
      this.accountService.save(account);
      return this.getToken(account.getName());
    }
  }

  @PreAuthorize("hasAuthority('account:delete')")
  @DeleteMapping("/{id}")
  public Result delete(@PathVariable final Long id, final Principal principal) {
    final Account dbAccount = this.accountService.getById(id);
    if (dbAccount == null) {
      return ResultGenerator.genFailedResult("用户不存在");
    }
    this.accountService.deleteById(id);
    return ResultGenerator.genOkResult();
  }

  @PostMapping("/password")
  public Result validatePassword(@RequestBody final Account account) {
    final Account dbAccount = this.accountService.getById(account.getId());
    final boolean isValidate =
        this.accountService.verifyPassword(account.getPassword(), dbAccount.getPassword());
    return ResultGenerator.genOkResult(isValidate);
  }

  @PreAuthorize("hasAuthority('account:update')")
  @PutMapping("/{id}")
  public Result updateOthers(
      @PathVariable final Long id, @RequestBody final Account account, final Principal principal) {
    final Account dbAccount = this.accountService.getById(id);
    if (dbAccount == null) {
      return ResultGenerator.genFailedResult("用户不存在");
    }
    this.accountService.update(account);
    return ResultGenerator.genOkResult();
  }

  @PutMapping("/detail")
  public Result updateMe(@RequestBody final Account account) {
    this.accountService.update(account);
    final Account dbAccount = this.accountService.getById(account.getId());
    return this.getToken(dbAccount.getName());
  }

  @PreAuthorize("hasAuthority('account:detail')")
  @GetMapping("/{id}")
  public Result detail(@PathVariable final Long id) {
    final Account dbAccount = this.accountService.getById(id);
    return ResultGenerator.genOkResult(dbAccount);
  }

  @GetMapping("/detail")
  public Result detail(final Principal principal) {
    final Account dbAccount = this.accountService.findDetailByName(principal.getName());
    return ResultGenerator.genOkResult(dbAccount);
  }

  @PreAuthorize("hasAuthority('account:list')")
  @GetMapping
  public Result list(
      @RequestParam(defaultValue = "0") final Integer page,
      @RequestParam(defaultValue = "0") final Integer size) {
    PageHelper.startPage(page, size);
    final List<AccountWithRole> list = this.accountService.listAllWithRole();
    final PageInfo<AccountWithRole> pageInfo = new PageInfo<>(list);
    return ResultGenerator.genOkResult(pageInfo);
  }

  @PreAuthorize("hasAuthority('account:search')")
  @PostMapping("/search")
  public Result search(@RequestBody final Map<String, Object> param) {
    PageHelper.startPage((Integer) param.get("page"), (Integer) param.get("size"));
    final List<AccountWithRole> list = this.accountService.findWithRoleBy(param);
    final PageInfo<AccountWithRole> pageInfo = new PageInfo<>(list);
    return ResultGenerator.genOkResult(pageInfo);
  }

  @PostMapping("/token")
  public Result login(@RequestBody final Account account) {
    if (account.getName() == null && account.getEmail() == null) {
      return ResultGenerator.genFailedResult("用户名或邮箱为空");
    }
    if (account.getPassword() == null) {
      return ResultGenerator.genFailedResult("密码为空");
    }
    Account dbAccount = null;
    if (account.getName() != null) {
      dbAccount = this.accountService.getBy("name", account.getName());
      if (dbAccount == null) {
        return ResultGenerator.genFailedResult("用户名错误");
      }
    }
    if (account.getEmail() != null) {
      dbAccount = this.accountService.getBy("email", account.getEmail());
      if (dbAccount == null) {
        return ResultGenerator.genFailedResult("邮箱错误");
      }
      account.setName(dbAccount.getName());
    }
    if (!this.accountService.verifyPassword(account.getPassword(), dbAccount.getPassword())) {
      return ResultGenerator.genFailedResult("密码错误");
    }
    this.accountService.updateLoginTimeByName(account.getName());
    return this.getToken(account.getName());
  }

  @DeleteMapping("/token")
  public Result logout(final Principal principal) {
    this.jwtUtil.invalidRedisToken(principal.getName());
    return ResultGenerator.genOkResult();
  }

  @PreAuthorize("hasAuthority('account:export')")
  @GetMapping("/export")
  public ResponseEntity<byte[]> exportAccounts() {
    try {
      byte[] excelData = this.accountService.exportAccounts();
      String fileName = URLEncoder.encode("账户列表.xlsx", "UTF-8");
      return ResponseEntity.ok()
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
          .contentType(MediaType.APPLICATION_OCTET_STREAM)
          .body(excelData);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  @PreAuthorize("hasAuthority('account:import')")
  @PostMapping("/import")
  public Result importAccounts(@RequestParam("file") MultipartFile file) {
    try {
      if (file.isEmpty()) {
        return ResultGenerator.genFailedResult("文件不能为空");
      }
      ImportResult result = this.accountService.importAccounts(file);
      return ResultGenerator.genOkResult(result);
    } catch (Exception e) {
      return ResultGenerator.genFailedResult("导入失败: " + e.getMessage());
    }
  }

  @GetMapping("/template")
  public ResponseEntity<byte[]> downloadTemplate() {
    try {
      String[] headers = {"ID", "用户名", "邮箱", "角色", "注册时间", "上次登录时间"};
      byte[] template = com.zoctan.api.util.ExcelUtils.createExcel("账户列表", headers, new java.util.ArrayList<>());
      String fileName = URLEncoder.encode("账户导入模板.xlsx", "UTF-8");
      return ResponseEntity.ok()
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
          .contentType(MediaType.APPLICATION_OCTET_STREAM)
          .body(template);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  private Result getToken(final String name) {
    final UserDetails accountDetails = this.userDetailsService.loadUserByUsername(name);
    final String token = this.jwtUtil.sign(name, accountDetails.getAuthorities(), true);
    return ResultGenerator.genOkResult(token);
  }
}
