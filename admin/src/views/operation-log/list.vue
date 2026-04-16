<template>
  <div class="app-container">
    <div class="filter-container">
      <el-form :inline="true">
        <el-form-item>
          <el-button
            type="success"
            size="mini"
            icon="el-icon-refresh"
            v-if="hasPermission('operation_log:list')"
            @click.native.prevent="getList"
          >刷新</el-button>
        </el-form-item>

        <span v-if="hasPermission('operation_log:search')">
          <el-form-item>
            <el-select v-model="search.operationType" placeholder="操作类型" clearable>
              <el-option label="全部类型" value="" />
              <el-option label="登录" value="LOGIN" />
              <el-option label="登出" value="LOGOUT" />
              <el-option label="账户操作" value="ACCOUNT" />
              <el-option label="角色操作" value="ROLE" />
              <el-option label="菜单/权限操作" value="PERMISSION" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-input v-model="search.username" placeholder="操作用户" clearable></el-input>
          </el-form-item>
          <el-form-item>
            <el-date-picker
              v-model="search.dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="yyyy-MM-dd HH:mm:ss"
              :default-time="['00:00:00', '23:59:59']"
            ></el-date-picker>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="searchBy" :loading="btnLoading">查询</el-button>
            <el-button @click="resetSearch">重置</el-button>
          </el-form-item>
        </span>
      </el-form>
    </div>

    <el-table
      :data="logList"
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
      <el-table-column label="操作时间" align="center" prop="operationTime" width="180">
        <template slot-scope="scope">{{ unix2CurrentTime(scope.row.operationTime) }}</template>
      </el-table-column>
      <el-table-column label="操作用户" align="center" prop="username" width="150" />
      <el-table-column label="操作类型" align="center" prop="operationType" width="120">
        <template slot-scope="scope">
          <el-tag :type="getOperationTypeTag(scope.row.operationType)">
            {{ getOperationTypeText(scope.row.operationType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作描述" align="center" prop="description" min-width="150" />
      <el-table-column label="操作IP" align="center" prop="ipAddress" width="150" />
      <el-table-column label="请求参数" align="center" width="100">
        <template slot-scope="scope">
          <el-button
            type="text"
            size="mini"
            @click="showParamsDialog(scope.row)"
          >查看</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
      :current-page="listQuery.page"
      :page-size="listQuery.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
    ></el-pagination>

    <!-- 请求参数详情对话框 -->
    <el-dialog title="请求参数详情" :visible.sync="paramsDialogVisible" width="60%">
      <pre style="background-color: #f5f5f5; padding: 15px; border-radius: 4px; overflow-x: auto;">{{ formatParams(currentParams) }}</pre>
      <div slot="footer" class="dialog-footer">
        <el-button @click="paramsDialogVisible = false">关闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { list, search } from '@/api/operationLog'
import { unix2CurrentTime } from '@/utils'

export default {
  created() {
    if (this.hasPermission('operation_log:list')) {
      this.getList()
    }
  },
  data() {
    return {
      logList: [],
      listLoading: false,
      total: 0,
      listQuery: {
        page: 1,
        size: 10
      },
      search: {
        operationType: '',
        username: '',
        dateRange: []
      },
      btnLoading: false,
      paramsDialogVisible: false,
      currentParams: ''
    }
  },
  methods: {
    unix2CurrentTime,
    /**
     * 获取日志列表
     */
    getList() {
      this.listLoading = true
      list(this.listQuery).then(response => {
        this.logList = response.data.list
        this.total = response.data.total
        this.listLoading = false
      }).catch(() => {
        this.$message.error('加载操作日志失败')
        this.listLoading = false
      })
    },
    /**
     * 搜索日志
     */
    searchBy() {
      this.btnLoading = true
      this.listLoading = true
      const params = {
        page: this.listQuery.page,
        size: this.listQuery.size,
        operationType: this.search.operationType,
        username: this.search.username
      }
      if (this.search.dateRange && this.search.dateRange.length === 2) {
        params.startTime = this.search.dateRange[0]
        params.endTime = this.search.dateRange[1]
      }
      search(params).then(response => {
        this.logList = response.data.list
        this.total = response.data.total
        this.listLoading = false
        this.btnLoading = false
      }).catch(() => {
        this.$message.error('搜索失败')
        this.listLoading = false
        this.btnLoading = false
      })
    },
    /**
     * 重置搜索条件
     */
    resetSearch() {
      this.search = {
        operationType: '',
        username: '',
        dateRange: []
      }
      this.listQuery.page = 1
      this.getList()
    },
    /**
     * 改变每页数量
     */
    handleSizeChange(size) {
      this.listQuery.size = size
      this.listQuery.page = 1
      this.getList()
    },
    /**
     * 改变页码
     */
    handleCurrentChange(page) {
      this.listQuery.page = page
      this.getList()
    },
    /**
     * 表格序号
     */
    getIndex(index) {
      return (this.listQuery.page - 1) * this.listQuery.size + index + 1
    },
    /**
     * 获取操作类型标签样式
     */
    getOperationTypeTag(type) {
      const typeMap = {
        'LOGIN': 'success',
        'LOGOUT': 'info',
        'ACCOUNT': 'warning',
        'ROLE': 'primary',
        'PERMISSION': 'danger'
      }
      return typeMap[type] || ''
    },
    /**
     * 获取操作类型显示文本
     */
    getOperationTypeText(type) {
      const textMap = {
        'LOGIN': '登录',
        'LOGOUT': '登出',
        'ACCOUNT': '账户操作',
        'ROLE': '角色操作',
        'PERMISSION': '菜单/权限操作'
      }
      return textMap[type] || type
    },
    /**
     * 显示请求参数对话框
     */
    showParamsDialog(row) {
      this.currentParams = row.requestParams || '无参数'
      this.paramsDialogVisible = true
    },
    /**
     * 格式化参数显示
     */
    formatParams(params) {
      try {
        const obj = JSON.parse(params)
        return JSON.stringify(obj, null, 2)
      } catch (e) {
        return params
      }
    }
  }
}
</script>
