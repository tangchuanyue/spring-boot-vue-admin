<template>
  <div class="app-container">
    <div class="filter-container">
      <el-form :inline="true">
        <el-form-item>
          <el-button
            type="success"
            size="mini"
            icon="el-icon-refresh"
            v-if="hasPermission('account:list')"
            @click.native.prevent="getAccountList"
          >刷新</el-button>
          <el-button
            type="primary"
            size="mini"
            icon="el-icon-plus"
            v-if="hasPermission('account:add')"
            @click.native.prevent="showAddAccountDialog"
          >添加账号</el-button>
          <el-button
            type="warning"
            size="mini"
            icon="el-icon-download"
            v-if="hasPermission('account:export')"
            @click.native.prevent="handleExport"
            :loading="exportLoading"
          >导出</el-button>
          <el-button
            type="info"
            size="mini"
            icon="el-icon-upload2"
            v-if="hasPermission('account:import')"
            @click.native.prevent="showImportDialog"
          >导入</el-button>
        </el-form-item>

        <span v-if="hasPermission('account:search')">
          <el-form-item>
            <el-input v-model="search.accountName" placeholder="账户名"></el-input>
          </el-form-item>
          <el-form-item>
            <el-select v-model="search.roleName" placeholder="角色">
              <el-option label="请选择" value />
              <div v-for="(role, index) in roleList" :key="index">
                <el-option :label="role.name" :value="role.name"/>
              </div>
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="searchBy" :loading="btnLoading">查询</el-button>
          </el-form-item>
        </span>
      </el-form>
    </div>
    <el-table
      :data="accountList"
      v-loading.body="listLoading"
      element-loading-text="loading"
      border
      fit
      highlight-current-row
    >
      <el-table-column label="#" align="center" width="80">
        <template slot-scope="scope">
          <span v-text="getIndex(scope.$index)"></span>
        </template>
      </el-table-column>
      <el-table-column label="账户名" align="center" prop="name" width="180" />
      <el-table-column label="邮箱" align="center" prop="email" width="200" />
      <el-table-column label="注册时间" align="center" prop="registerTime" width="160">
        <template slot-scope="scope">{{ unix2CurrentTime(scope.row.registerTime) }}</template>
      </el-table-column>
      <el-table-column label="最后登录时间" align="center" prop="loginTime" width="160">
        <template slot-scope="scope">{{ scope.row.loginTime ? unix2CurrentTime(scope.row.loginTime) : '从未登录' }}</template>
      </el-table-column>
      <el-table-column label="角色" align="center" prop="roleName" width="120" />
      <el-table-column label="管理" align="center"
        v-if="hasPermission('role:update') || hasPermission('account:update') || hasPermission('account:delete')">
        <template slot-scope="scope">
          <el-button
            type="warning"
            size="mini"
            v-if="hasPermission('role:update') && scope.row.id !== accountId"
            @click.native.prevent="showUpdateAccountDialog(scope.$index)"
          >账户</el-button>
          <el-button
            type="warning"
            size="mini"
            v-if="hasPermission('account:update') && scope.row.id !== accountId"
            @click.native.prevent="showUpdateAccountRoleDialog(scope.$index)"
          >角色</el-button>
          <el-button
            type="danger"
            size="mini"
            v-if="hasPermission('account:delete') && scope.row.id !== accountId"
            @click.native.prevent="removeAccount(scope.$index)"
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
        label-width="75px"
        style="width: 300px; margin-left:50px;"
        :model="tmpAccount"
        :rules="createRules"
        ref="tmpAccount"
      >
        <el-form-item label="账户名" prop="name" required>
          <el-input
            type="text"
            prefix-icon="el-icon-edit"
            auto-complete="off"
            :disabled="dialogStatus === 'updateRole'"
            v-model="tmpAccount.name"
          />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input
            type="text"
            prefix-icon="el-icon-message"
            auto-complete="off"
            :disabled="dialogStatus === 'updateRole'"
            v-model="tmpAccount.email"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password" required
        v-if="dialogStatus !== 'updateRole'">
          <el-input
            type="password"
            prefix-icon="el-icon-edit"
            auto-complete="off"
            v-model="tmpAccount.password"
            v-if="dialogStatus !== 'updateRole'"
          />
        </el-form-item>
        <el-form-item label="角色"
          v-if="dialogStatus === 'updateRole'">
          <el-select placeholder="请选择" v-model="tmpAccount.roleId">
            <el-option v-for="item in roleList" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click.native.prevent="dialogFormVisible = false">取消</el-button>
        <el-button
          type="danger"
          v-if="dialogStatus === 'add'"
          @click.native.prevent="$refs['tmpAccount'].resetFields()"
        >重置</el-button>
        <el-button
          type="success"
          v-if="dialogStatus === 'add'"
          :loading="btnLoading"
          @click.native.prevent="addAccount"
        >添加</el-button>
        <el-button
          type="primary"
          v-if="dialogStatus === 'update'"
          :loading="btnLoading"
          @click.native.prevent="updateAccount"
        >更新资料</el-button>
        <el-button
          type="primary"
          v-if="dialogStatus === 'updateRole'"
          :loading="btnLoading"
          @click.native.prevent="updateAccountRole"
        >更新角色</el-button>
      </div>
    </el-dialog>

    <el-dialog title="导入账户" :visible.sync="importDialogVisible" width="600px">
      <el-upload
        ref="upload"
        action="#"
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        :on-change="handleFileChange"
        :file-list="fileList"
      >
        <el-button size="small" type="primary">选择文件</el-button>
        <div slot="tip" class="el-upload__tip">只能上传xlsx/xls文件</div>
      </el-upload>
      <div style="margin-top: 10px;">
        <el-button size="small" @click="handleDownloadTemplate">下载模板</el-button>
      </div>
      <div v-if="importResult" style="margin-top: 20px;">
        <el-alert
          :title="'导入完成：成功 ' + importResult.successCount + ' 条，失败 ' + importResult.failCount + ' 条'"
          :type="importResult.failCount > 0 ? 'warning' : 'success'"
          :closable="false"
          show-icon
        />
        <div v-if="importResult.errors && importResult.errors.length > 0" style="margin-top: 10px;">
          <el-table :data="importResult.errors" border size="small" max-height="200">
            <el-table-column prop="row" label="行号" width="80" />
            <el-table-column prop="reason" label="错误原因" />
          </el-table>
        </div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button @click.native.prevent="importDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="importLoading" @click.native.prevent="handleImport">确认导入</el-button>
      </div>
    </el-dialog>
  </div>
</template>
<script>
import { list as getAccountList, search, register, remove, update as updateAccount, exportAccounts, importAccounts, downloadTemplate } from '@/api/account'
import { list as getRoleList, updateAccountRole } from '@/api/role'
import { isValidateEmail } from '@/utils/validate'
import { unix2CurrentTime } from '@/utils'
import { mapGetters } from 'vuex'

export default {
  created() {
    if (this.hasPermission('role:update')) {
      this.getRoleList()
    }
    if (this.hasPermission('account:list')) {
      this.getAccountList()
    }
  },
  data() {
    const validateEmail = (rule, value, callback) => {
      if (!isValidateEmail(value)) {
        callback(new Error('邮箱格式错误'))
      } else {
        callback()
      }
    }
    const validateName = (rule, value, callback) => {
      if (value.length < 3) {
        callback(new Error('账户名长度必须 ≥ 3'))
      } else {
        callback()
      }
    }
    const validatePassword = (rule, value, callback) => {
      if (value.length < 6) {
        callback(new Error('密码长度必须 ≥ 6'))
      } else {
        callback()
      }
    }
    return {
      accountList: [],
      roleList: [],
      filterRoleNameList: [],
      listLoading: false,
      total: 0,
      listQuery: {
        page: 1,
        size: 9
      },
      dialogStatus: 'add',
      dialogFormVisible: false,
      textMap: {
        updateRole: '修改账号角色',
        update: '修改账号',
        add: '添加账号'
      },
      btnLoading: false,
      tmpAccount: {
        accountId: '',
        email: '',
        name: '',
        password: '',
        roleId: 2
      },
      search: {
        page: null,
        size: null,
        accountName: null,
        roleName: null
      },
      createRules: {
        email: [{ required: true, trigger: 'blur', validator: validateEmail }],
        name: [{ required: true, trigger: 'blur', validator: validateName }],
        password: [
          { required: true, trigger: 'blur', validator: validatePassword }
        ]
      },
      exportLoading: false,
      importDialogVisible: false,
      importLoading: false,
      fileList: [],
      selectedFile: null,
      importResult: null
    }
  },
  computed: {
    ...mapGetters(['accountId'])
  },
  methods: {
    unix2CurrentTime,
    getRoleList() {
      getRoleList().then(response => {
        this.roleList = response.data.list
      }).catch(res => {
        this.$message.error('加载角色失败')
      })
    },
    getAccountList() {
      this.listLoading = true
      getAccountList(this.listQuery).then(response => {
        this.accountList = response.data.list
        this.total = response.data.total
        for (let i = 0; i < this.accountList.length; i++) {
          const filterObject = {}
          filterObject.text = this.accountList[i].roleName
          filterObject.value = this.accountList[i].roleName
          this.filterRoleNameList.push(filterObject)
        }
        this.listLoading = false
      }).catch(res => {
        this.$message.error('加载账户列表失败')
      })
    },
    searchBy() {
      this.btnLoading = true
      this.listLoading = true
      this.search.page = this.listQuery.page
      this.search.size = this.listQuery.size
      search(this.search).then(response => {
        this.accountList = response.data.list
        this.total = response.data.total
        this.listLoading = false
        this.btnLoading = false
      }).catch(res => {
        this.$message.error('搜索失败')
      })
    },
    handleSizeChange(size) {
      this.listQuery.size = size
      this.listQuery.page = 1
      this.getAccountList()
    },
    handleCurrentChange(page) {
      this.listQuery.page = page
      this.getAccountList()
    },
    getIndex(index) {
      return (this.listQuery.page - 1) * this.listQuery.size + index + 1
    },
    showAddAccountDialog() {
      this.dialogFormVisible = true
      this.dialogStatus = 'add'
      this.tmpAccount.email = ''
      this.tmpAccount.name = ''
      this.tmpAccount.password = ''
    },
    addAccount() {
      this.$refs.tmpAccount.validate(valid => {
        if (valid && this.isUniqueDetail(this.tmpAccount)) {
          this.btnLoading = true
          register(this.tmpAccount).then(() => {
            this.$message.success('添加成功')
            this.getAccountList()
            this.dialogFormVisible = false
            this.btnLoading = false
          }).catch(res => {
            this.$message.error('添加账户失败')
            this.btnLoading = false
          })
        }
      })
    },
    showUpdateAccountDialog(index) {
      this.dialogFormVisible = true
      this.dialogStatus = 'update'
      this.tmpAccount.accountId = this.accountList[index].id
      this.tmpAccount.email = this.accountList[index].email
      this.tmpAccount.name = this.accountList[index].name
      this.tmpAccount.password = ''
      this.tmpAccount.roleId = this.accountList[index].roleId
    },
    updateAccount() {
      updateAccount(this.tmpAccount).then(() => {
        this.$message.success('更新成功')
        this.getAccountList()
        this.dialogFormVisible = false
      }).catch(res => {
        this.$message.error('更新失败')
      })
    },
    showUpdateAccountRoleDialog(index) {
      this.dialogFormVisible = true
      this.dialogStatus = 'updateRole'
      this.tmpAccount.accountId = this.accountList[index].id
      this.tmpAccount.email = this.accountList[index].email
      this.tmpAccount.name = this.accountList[index].name
      this.tmpAccount.password = ''
      this.tmpAccount.roleId = this.accountList[index].roleId
    },
    updateAccountRole() {
      updateAccountRole(this.tmpAccount).then(() => {
        this.$message.success('更新成功')
        this.getAccountList()
        this.dialogFormVisible = false
      }).catch(res => {
        this.$message.error('更新失败')
      })
    },
    isUniqueDetail(account) {
      for (let i = 0; i < this.accountList.length; i++) {
        if (this.accountList[i].name === account.name) {
          this.$message.error('账户名已存在')
          return false
        }
        if (this.accountList[i].email === account.email) {
          this.$message.error('邮箱已存在')
          return false
        }
      }
      return true
    },
    removeAccount(index) {
      this.$confirm('删除该账户？', '警告', {
        confirmButtonText: '是',
        cancelButtonText: '否',
        type: 'warning'
      }).then(() => {
        const id = this.accountList[index].id
        remove(id).then(() => {
          this.$message.success('删除成功')
          this.getAccountList()
        })
      }).catch(() => {
        this.$message.info('已取消删除')
      })
    },
    handleExport() {
      this.exportLoading = true
      exportAccounts().then(response => {
        const blob = new Blob([response], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
        const link = document.createElement('a')
        link.href = window.URL.createObjectURL(blob)
        link.download = '账户列表.xlsx'
        link.click()
        window.URL.revokeObjectURL(link.href)
        this.exportLoading = false
      }).catch(() => {
        this.$message.error('导出失败')
        this.exportLoading = false
      })
    },
    showImportDialog() {
      this.importDialogVisible = true
      this.fileList = []
      this.selectedFile = null
      this.importResult = null
    },
    handleFileChange(file) {
      this.selectedFile = file.raw
    },
    handleDownloadTemplate() {
      downloadTemplate().then(response => {
        const blob = new Blob([response], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
        const link = document.createElement('a')
        link.href = window.URL.createObjectURL(blob)
        link.download = '账户导入模板.xlsx'
        link.click()
        window.URL.revokeObjectURL(link.href)
      }).catch(() => {
        this.$message.error('下载模板失败')
      })
    },
    handleImport() {
      if (!this.selectedFile) {
        this.$message.warning('请先选择文件')
        return
      }
      this.importLoading = true
      importAccounts(this.selectedFile).then(response => {
        this.importResult = response.data
        this.importLoading = false
        if (this.importResult.successCount > 0) {
          this.getAccountList()
        }
      }).catch(() => {
        this.$message.error('导入失败')
        this.importLoading = false
      })
    }
  }
}
</script>
