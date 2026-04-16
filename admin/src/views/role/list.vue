<template>
  <div class="app-container">
    <div class="filter-container">
      <el-form :inline="true">
        <el-form-item>
          <el-button
            type="success"
            size="mini"
            icon="el-icon-refresh"
            v-if="hasPermission('role:list')"
            @click.native.prevent="getRoleList"
          >刷新</el-button>
          <el-button
            type="primary"
            size="mini"
            icon="el-icon-plus"
            v-if="hasPermission('role:add')"
            @click.native.prevent="showAddRoleDialog"
          >添加角色</el-button>
          <el-button
            type="warning"
            size="mini"
            icon="el-icon-download"
            v-if="hasPermission('role:export')"
            @click.native.prevent="handleExport"
            :loading="exportLoading"
          >导出</el-button>
          <el-button
            type="info"
            size="mini"
            icon="el-icon-upload2"
            v-if="hasPermission('role:import')"
            @click.native.prevent="importDialogVisible = true"
          >导入</el-button>
        </el-form-item>
      </el-form>
    </div>
    <el-table
      :data="roleList"
      v-loading.body="listLoading"
      element-loading-text="loading"
      border
      fit
      highlight-current-row
    >
      <el-table-column label="#" align="center" width="80">
        <template slot-scope="scope">
          <span v-text="getTableIndex(scope.$index)"></span>
        </template>
      </el-table-column>
      <el-table-column label="角色名" align="center" prop="name" />
      <el-table-column label="创建时间" align="center" prop="createTime">
        <template slot-scope="scope">{{ unix2CurrentTime(scope.row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="修改时间" align="center" prop="updateTime">
        <template slot-scope="scope">{{ unix2CurrentTime(scope.row.updateTime) }}</template>
      </el-table-column>
      <el-table-column
        label="管理"
        align="center"
        v-if="hasPermission('role:detail') || hasPermission('role:update') || hasPermission('role:delete')"
      >
        <template slot-scope="scope">
          <el-button
            type="info"
            size="mini"
            v-if="hasPermission('role:detail')"
            @click.native.prevent="showRoleDialog(scope.$index)"
          >查看</el-button>
          <el-button
            type="warning"
            size="mini"
            v-if="hasPermission('role:update') && scope.row.name !== '超级管理员'"
            @click.native.prevent="showUpdateRoleDialog(scope.$index)"
          >修改</el-button>
          <el-button
            type="danger"
            size="mini"
            v-if="hasPermission('role:delete') && scope.row.name !== '超级管理员'"
            @click.native.prevent="removeRole(scope.$index)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
      :current-page="listQuery.page"
      :page-size="listQuery.size"
      :total="total"
      :page-sizes="[9, 18, 36, 72]"
      layout="total, sizes, prev, pager, next, jumper"
    ></el-pagination>

    <el-dialog :title="textMap[dialogStatus]" :visible.sync="dialogFormVisible">
      <el-form
        status-icon
        class="small-space"
        label-position="left"
        label-width="100px"
        style="width: 500px; margin-left:50px;"
        :model="tempRole"
        :rules="createRules"
        ref="tempRole"
      >
        <el-form-item label="角色名" prop="name" required>
          <el-input
            :disabled="dialogStatus === 'show'"
            type="text"
            prefix-icon="el-icon-edit"
            auto-complete="off"
            v-model="tempRole.name"
          ></el-input>
        </el-form-item>
        <el-form-item label="权限" required>
          <div v-for="(permission, index) in permissionList" :key="index">
            <el-button
              :disabled="dialogStatus === 'show'"
              size="mini"
              :type="isMenuNone(index) ? '' : (isMenuAll(index) ? 'success' : 'primary')"
              @click.native.prevent="checkAll(index)"
            >{{ permission.resource }}</el-button>
            <!-- https://element.eleme.cn/#/zh-CN/component/checkbox#indeterminate-zhuang-tai -->
            <el-checkbox-group v-model="tempRole.permissionIdList">
              <el-checkbox
                :disabled="dialogStatus === 'show'"
                v-for="item in permission.handleList"
                :key="item.id"
                :label="item.id"
                @change="handleChecked(item, _index)"
              >
                <span>{{ item.handle }}</span>
              </el-checkbox>
            </el-checkbox-group>
          </div>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click.native.prevent="dialogFormVisible = false">取消</el-button>
        <el-button
          v-if="dialogStatus === 'add'"
          type="success"
          :loading="btnLoading"
          @click.native.prevent="addRole"
        >添加</el-button>
        <el-button
          v-if="dialogStatus === 'update'"
          type="primary"
          :loading="btnLoading"
          @click.native.prevent="updateRole"
        >更新</el-button>
      </div>
    </el-dialog>

    <el-dialog title="导入角色" :visible.sync="importDialogVisible" width="70%">
      <el-upload
        class="upload-demo"
        action=""
        :auto-upload="false"
        :show-file-list="false"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
        style="display: inline-block;margin-right: 10px;"
      >
        <el-button size="small" type="primary">选择文件</el-button>
      </el-upload>
      <el-button size="small" @click="handleDownloadTemplate">下载模板</el-button>
      <div v-if="importFileName" style="margin: 10px 0;color: #409EFF;">
        已选择文件：{{ importFileName }}
      </div>

      <div v-if="importPreviewData.length > 0" style="margin-top: 20px;">
        <el-alert
          :title="'校验完成，共 ' + importResult.successCount + ' 条有效数据，' + importResult.failCount + ' 条错误数据'"
          :type="importResult.failCount > 0 ? 'warning' : 'success'"
          show-icon
          style="margin-bottom: 15px;"
        >
        </el-alert>

        <el-table
          :data="importPreviewData"
          border
          size="small"
          max-height="300"
        >
          <el-table-column label="行号" align="center" width="80">
            <template slot-scope="scope">{{ scope.$index + 2 }}</template>
          </el-table-column>
          <el-table-column label="角色名" align="center" prop="name" />
          <el-table-column label="描述" align="center" prop="description" />
          <el-table-column label="状态" align="center" width="100">
            <template slot-scope="scope">
              <span v-if="getRowError(scope.$index + 2)">
                <el-tag type="danger" size="mini">错误</el-tag>
              </span>
              <span v-else>
                <el-tag type="success" size="mini">正常</el-tag>
              </span>
            </template>
          </el-table-column>
        </el-table>

        <div v-if="importResult.errors.length > 0" style="margin-top: 15px;">
          <el-alert title="错误详情" type="error">
            <div v-for="(error, index) in importResult.errors" :key="index">
              第{{ error.rowNum }}行 {{ error.field }}：{{ error.message }}
            </div>
          </el-alert>
        </div>
      </div>

      <div slot="footer" class="dialog-footer">
        <el-button @click.native.prevent="importDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="importLoading"
          @click.native.prevent="handleExecuteImport"
          :disabled="importPreviewData.length === 0"
        >确认导入</el-button>
      </div>
    </el-dialog>
  </div>
</template>
<script>
import {
  listRoleWithPermission,
  listResourcePermission,
  add as addRole,
  update as updateRole,
  remove,
  exportExcel,
  exportTemplate,
  importPreview,
  executeImport
} from '@/api/role'
import { unix2CurrentTime, downloadBlob } from '@/utils'
import { mapGetters } from 'vuex'

export default {
  created() {
    if (this.hasPermission('role:update')) {
      this.getPermissionList()
    }
    if (this.hasPermission('role:list')) {
      this.getRoleList()
    }
  },
  data() {
    /**
     * 验证角色名
     * @param rule 规则
     * @param value 角色名
     * @param callback 回调
     */
    const validateRoleName = (rule, value, callback) => {
      if (value === '') {
        callback(new Error('角色名不能为空'))
      } else {
        callback()
      }
    }
    return {
      roleList: [],
      permissionList: [],
      listLoading: false,
      total: 0,
      listQuery: {
        page: 1,
        size: 9
      },
      dialogStatus: 'add',
      dialogFormVisible: false,
      textMap: {
        update: '修改角色',
        add: '添加角色'
      },
      btnLoading: false,
      tempRole: {
        id: '',
        name: '',
        permissionIdList: []
      },
      createRules: {
        name: [{ required: true, trigger: 'blur', validator: validateRoleName }]
      },
      exportLoading: false,
      importLoading: false,
      importDialogVisible: false,
      importFileName: '',
      importFile: null,
      importPreviewData: [],
      importResult: {
        successCount: 0,
        failCount: 0,
        errors: []
      }
    }
  },
  computed: {
    ...mapGetters(['roleName'])
  },
  methods: {
    unix2CurrentTime,
    /**
     * 获取所有角色权限
     */
    getPermissionList() {
      listResourcePermission().then(response => {
        this.permissionList = response.data.list
      }).catch(res => {
        this.$message.error('加载权限列表失败')
      })
    },
    /**
     * 获取角色列表
     */
    getRoleList() {
      this.listLoading = true
      listRoleWithPermission(this.listQuery).then(response => {
        this.roleList = response.data.list
        this.total = response.data.total
        this.listLoading = false
      }).catch(res => {
        this.$message.error('加载角色列表失败')
      })
    },
    /**
     * 改变每页数量
     * @param size 页大小
     */
    handleSizeChange(size) {
      this.listQuery.page = 1
      this.listQuery.size = size
      this.getRoleList()
    },
    /**
     * 改变页码
     * @param page 页号
     */
    handleCurrentChange(page) {
      this.listQuery.page = page
      this.getRoleList()
    },
    /**
     * 表格序号
     * @param index 数据下标
     * @returns 表格序号
     */
    getTableIndex(index) {
      return (this.listQuery.page - 1) * this.listQuery.size + index + 1
    },
    /**
     * 显示新增角色对话框
     */
    showAddRoleDialog() {
      this.dialogFormVisible = true
      this.dialogStatus = 'add'
      this.tempRole.name = ''
      this.tempRole.id = ''
      this.tempRole.permissionIdList = []
    },
    /**
     * 显示更新角色的对话框
     * @param index 角色下标
     */
    showUpdateRoleDialog(index) {
      this.dialogFormVisible = true
      this.dialogStatus = 'update'
      const role = this.roleList[index]
      this.tempRole.name = role.name
      this.tempRole.id = role.id
      this.tempRole.permissionIdList = []
      for (let i = 0; i < role.resourceList.length; i++) {
        const handleList = role.resourceList[i].handleList
        for (let j = 0; j < handleList.length; j++) {
          const handle = handleList[j]
          this.tempRole.permissionIdList.push(handle.id)
        }
      }
    },
    /**
     * 显示角色权限的对话框
     * @param index 角色下标
     */
    showRoleDialog(index) {
      this.dialogFormVisible = true
      this.dialogStatus = 'show'
      const role = this.roleList[index]
      this.tempRole.name = role.name
      this.tempRole.id = role.id
      this.tempRole.permissionIdList = []
      let resourceList = []
      if (role.name === '超级管理员') {
        resourceList = this.permissionList
      } else {
        resourceList = role.resourceList
      }
      for (let i = 0; i < resourceList.length; i++) {
        const handleList = resourceList[i].handleList
        for (let j = 0; j < handleList.length; j++) {
          const handle = handleList[j]
          this.tempRole.permissionIdList.push(handle.id)
        }
      }
    },
    /**
     * 添加新角色
     */
    addRole() {
      this.$refs.tempRole.validate(valid => {
        if (
          valid &&
          this.isRoleNameUnique(this.tempRole.id, this.tempRole.name)
        ) {
          this.btnLoading = true
          addRole(this.tempRole).then(() => {
            this.$message.success('添加成功')
            this.getRoleList()
            this.dialogFormVisible = false
            this.btnLoading = false
          }).catch(res => {
            this.$message.error('添加角色失败')
          })
        } else {
          console.log('表单无效')
        }
      })
    },
    /**
     * 修改角色
     */
    updateRole() {
      this.$refs.tempRole.validate(valid => {
        if (
          valid &&
          this.isRoleNameUnique(this.tempRole.id, this.tempRole.name)
        ) {
          this.btnLoading = true
          updateRole(this.tempRole).then(() => {
            this.$message.success('更新成功')
            this.getRoleList()
            this.dialogFormVisible = false
            this.btnLoading = false
          }).catch(res => {
            this.$message.error('更新角色失败')
          })
        } else {
          console.log('表单无效')
        }
      })
    },
    /**
     * 校验角色名是否已经存在
     * @param id 角色id
     * @param name 角色名
     * @returns {boolean}
     */
    isRoleNameUnique(id, name) {
      for (let i = 0; i < this.roleList.length; i++) {
        if (this.roleList[i].id !== id && this.roleList[i].name === name) {
          this.$message.error('角色名已存在')
          return false
        }
      }
      return true
    },
    /**
     * 移除角色
     * @param index 角色下标
     * @returns {boolean}
     */
    removeRole(index) {
      this.$confirm('删除该角色？', '警告', {
        confirmButtonText: '是',
        cancelButtonText: '否',
        type: 'warning'
      }).then(() => {
        const roleId = this.roleList[index].id
        remove(roleId).then(() => {
          this.$message.success('删除成功')
          this.getRoleList()
        }).catch(() => {
          this.$message.error('删除失败')
        })
      }).catch(() => {
        this.$message.info('已取消删除')
      })
    },
    /**
     * 判断角色菜单内的权限是否一个都没选
     * @param index 下标
     * @returns {boolean}
     */
    isMenuNone(index) {
      const handleList = this.permissionList[index].handleList
      for (let i = 0; i < handleList.length; i++) {
        if (this.tempRole.permissionIdList.indexOf(handleList[i].id) > -1) {
          return false
        }
      }
      return true
    },
    /**
     * 判断角色菜单内的权限是否全选了
     * @param index 下标
     * @returns {boolean}
     */
    isMenuAll(index) {
      const handleList = this.permissionList[index].handleList
      for (let i = 0; i < handleList.length; i++) {
        if (this.tempRole.permissionIdList.indexOf(handleList[i].id) < 0) {
          return false
        }
      }
      return true
    },
    /**
     * 根据菜单状态check所有checkbox
     * @param index 下标
     */
    checkAll(index) {
      if (this.isMenuAll(index)) {
        // 如果已经全选了,则全部取消
        this.cancelAll(index)
      } else {
        // 如果尚未全选,则全选
        this.selectAll(index)
      }
    },
    /**
     * checkbox全部选中
     * @param index 下标
     */
    selectAll(index) {
      const handleList = this.permissionList[index].handleList
      for (let i = 0; i < handleList.length; i++) {
        this.addUnique(handleList[i].id, this.tempRole.permissionIdList)
      }
    },
    /**
     * checkbox全部取消选中
     * @param index 下标
     */
    cancelAll(index) {
      const handleList = this.permissionList[index].handleList
      for (let i = 0; i < handleList.length; i++) {
        const idIndex = this.tempRole.permissionIdList.indexOf(handleList[i].id)
        if (idIndex > -1) {
          this.tempRole.permissionIdList.splice(idIndex, 1)
        }
      }
    },
    /**
     * 本方法会在勾选状态改变之后触发
     * @param item 选项
     * @param index 对应下标
     */
    handleChecked(item, index) {
      if (this.tempRole.permissionIdList.indexOf(item.id) > -1) {
        // 选中事件
        // 如果之前未勾选本权限,现在勾选完之后,tempRole里就会包含本id
        // 那么就要将必选的权限勾上
        this.makePermissionChecked(index)
      } else {
        // 取消选中事件
        this.cancelAll(index)
      }
    },
    /**
     * 将角色菜单必选的权限勾上（这里并没有做必选的数据库字段）
     * @param index 权限对应下标
     */
    makePermissionChecked(index) {
      const handleList = this.permissionList[index].handleList
      for (let i = 0; i < handleList.length; i++) {
        this.addUnique(handleList[i].id, this.tempRole.permissionIdList)
      }
    },
    /**
     * 数组内防重复地添加元素
     * @param val 值
     * @param arr 数组
     */
    addUnique(val, arr) {
      const _index = arr.indexOf(val)
      if (_index < 0) {
        arr.push(val)
      }
    },
    handleExport() {
      this.exportLoading = true
      exportExcel().then(response => {
        downloadBlob(response, '角色列表.xlsx')
        this.$message.success('导出成功')
        this.exportLoading = false
      }).catch(() => {
        this.$message.error('导出失败')
        this.exportLoading = false
      })
    },
    handleDownloadTemplate() {
      exportTemplate().then(response => {
        downloadBlob(response, '角色导入模板.xlsx')
        this.$message.success('模板下载成功')
      }).catch(() => {
        this.$message.error('模板下载失败')
      })
    },
    handleFileChange(file) {
      this.importFile = file.raw
      this.importFileName = file.name
      this.importLoading = true
      importPreview(this.importFile).then(response => {
        this.importPreviewData = response.data.previewData
        this.importResult.successCount = response.data.successCount
        this.importResult.failCount = response.data.failCount
        this.importResult.errors = response.data.errors
        this.importLoading = false
      }).catch(() => {
        this.$message.error('文件解析失败')
        this.importLoading = false
      })
    },
    getRowError(rowNum) {
      return this.importResult.errors.find(e => e.rowNum === rowNum)
    },
    handleExecuteImport() {
      this.$confirm('确认导入数据？重复角色名将执行更新操作', '提示', {
        confirmButtonText: '确认',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.importLoading = true
        executeImport(this.importPreviewData).then(response => {
          this.$message.success('导入完成，成功 ' + response.data.successCount + ' 条，失败 ' + response.data.failCount + ' 条')
          this.importDialogVisible = false
          this.importPreviewData = []
          this.importFileName = ''
          this.importFile = null
          this.getRoleList()
          this.importLoading = false
        }).catch(() => {
          this.$message.error('导入失败')
          this.importLoading = false
        })
      }).catch(() => {
        this.$message.info('已取消导入')
      })
    }
  }
}
</script>
