package com.zoctan.api.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zoctan.api.core.response.Result;
import com.zoctan.api.core.response.ResultGenerator;
import com.zoctan.api.dto.ImportResult;
import com.zoctan.api.dto.RoleWithPermission;
import com.zoctan.api.dto.RoleWithResource;
import com.zoctan.api.entity.Role;
import com.zoctan.api.service.RoleService;
import com.zoctan.api.util.ExcelUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.net.URLEncoder;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Zoctan
 * @date 2018/06/09
 */
@RestController
@RequestMapping("/role")
public class RoleController {
  @Resource private RoleService roleService;

  @PreAuthorize("hasAuthority('role:add')")
  @PostMapping
  public Result add(@RequestBody final RoleWithPermission role, final Principal principal) {
    this.roleService.save(role);
    return ResultGenerator.genOkResult();
  }

  @PreAuthorize("hasAuthority('role:delete')")
  @DeleteMapping("/{id}")
  public Result delete(@PathVariable final Long id, final Principal principal) {
    final Role dbRole = this.roleService.getById(id);
    if (dbRole == null) {
      return ResultGenerator.genFailedResult("角色不存在");
    }
    this.roleService.deleteById(id);
    return ResultGenerator.genOkResult();
  }

  @PreAuthorize("hasAuthority('role:update')")
  @PutMapping
  public Result update(@RequestBody final RoleWithPermission role, final Principal principal) {
    final Role dbRole = this.roleService.getById(role.getId());
    if (dbRole == null) {
      return ResultGenerator.genFailedResult("角色不存在");
    }
    this.roleService.update(role);
    return ResultGenerator.genOkResult();
  }

  @PreAuthorize("hasAuthority('role:list')")
  @GetMapping("/permission")
  public Result listWithPermission(
      @RequestParam(defaultValue = "0") final Integer page,
      @RequestParam(defaultValue = "0") final Integer size) {
    PageHelper.startPage(page, size);
    final List<RoleWithResource> list = this.roleService.listRoleWithPermission();
    final PageInfo<RoleWithResource> pageInfo = new PageInfo<>(list);
    return ResultGenerator.genOkResult(pageInfo);
  }

  @GetMapping
  public Result list(
      @RequestParam(defaultValue = "0") final Integer page,
      @RequestParam(defaultValue = "0") final Integer size) {
    PageHelper.startPage(page, size);
    final List<Role> list = this.roleService.listAll();
    final PageInfo<Role> pageInfo = new PageInfo<>(list);
    return ResultGenerator.genOkResult(pageInfo);
  }

  @PreAuthorize("hasAuthority('role:export')")
  @GetMapping("/export")
  public ResponseEntity<byte[]> exportRoles() {
    try {
      byte[] excelData = this.roleService.exportRoles();
      String fileName = URLEncoder.encode("角色列表.xlsx", "UTF-8");
      return ResponseEntity.ok()
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
          .contentType(MediaType.APPLICATION_OCTET_STREAM)
          .body(excelData);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  @PreAuthorize("hasAuthority('role:import')")
  @PostMapping("/import")
  public Result importRoles(@RequestParam("file") MultipartFile file) {
    try {
      if (file.isEmpty()) {
        return ResultGenerator.genFailedResult("文件不能为空");
      }
      ImportResult result = this.roleService.importRoles(file);
      return ResultGenerator.genOkResult(result);
    } catch (Exception e) {
      return ResultGenerator.genFailedResult("导入失败: " + e.getMessage());
    }
  }

  @GetMapping("/template")
  public ResponseEntity<byte[]> downloadTemplate() {
    try {
      String[] headers = {"ID", "角色名", "创建时间"};
      byte[] template = ExcelUtils.createExcel("角色列表", headers, new ArrayList<>());
      String fileName = URLEncoder.encode("角色导入模板.xlsx", "UTF-8");
      return ResponseEntity.ok()
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
          .contentType(MediaType.APPLICATION_OCTET_STREAM)
          .body(template);
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }
}
