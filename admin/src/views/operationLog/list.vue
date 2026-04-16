<template>
  <div class="app-container">
    <div class="filter-container">
      <el-form :inline="true">
        <el-form-item>
          <el-button
            type="success"
            size="mini"
            icon="el-icon-refresh"
            v-if="hasPermission('operation-log:list')"
            @click.native.prevent="getLogList"
          >刷新</el-button>
        </el-form-item>

        <span v-if="hasPermission('operation-log:list')">
          <el-form-item>
            <el-input v-model="search.operator" placeholder="操作用户" clearable></el-input>
          </el-form-item>
          <el-form-item>
            <el-select v-model="search.operationType" placeholder="操作类型" clearable>
              <el-option label="请选择" value="" />
              <el-option label="登录" value="LOGIN" />
              <el-option label="登出" value="LOGOUT" />
              <el-option label="账户" value="ACCOUNT" />
              <el-option label="角色" value="ROLE" />
              <el-option label="菜单" value="MENU" />
            </el-select>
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
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="searchBy" :loading="btnLoading">查询</el-button>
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
      <el-table-column label="操作用户" align="center" prop="operator" width="120" />
      <el-table-column label="操作类型" align="center" prop="operationType" width="100">
        <template slot-scope="scope">
          <el-tag :type="getOperationTypeTag(scope.row.operationType)">
            {{ getOperationTypeLabel(scope.row.operationType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作描述" align="center" prop="operationDesc" min-width="200" />
      <el-table-column label="操作IP" align="center" prop="ip" width="140" />
      <el-table-column label="请求参数" align="center" width="100">
        <template slot-scope="scope">
          <el-button
            v-if="scope.row.requestParams"
            type="text"
            size="mini"
            @click="showParams(scope.row.requestParams)"
          >查看</el-button>
          <span v-else>-</span>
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
    <el-dialog title="请求参数" :visible.sync="paramsDialogVisible" width="600px">
      <pre class="params-content">{{ currentParams }}</pre>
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
    if (this.hasPermission('operation-log:list')) {
      this.getLogList()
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
        page: null,
        size: null,
        operator: null,
        operationType: null,
        dateRange: null
      },
      btnLoading: false,
      paramsDialogVisible: false,
      currentParams: ''
    }
  },
  methods: {
    unix2CurrentTime,
    getLogList() {
      this.listLoading = true
      list(this.listQuery).then(response => {
        this.logList = response.data.list
        this.total = response.data.total
        this.listLoading = false
      }).catch(res => {
        this.$message.error('加载操作日志列表失败')
        this.listLoading = false
      })
    },
    searchBy() {
      this.btnLoading = true
      this.listLoading = true
      const params = {
        page: this.listQuery.page,
        size: this.listQuery.size,
        operator: this.search.operator,
        operationType: this.search.operationType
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
      }).catch(res => {
        this.$message.error('搜索失败')
        this.listLoading = false
        this.btnLoading = false
      })
    },
    handleSizeChange(size) {
      this.listQuery.size = size
      this.listQuery.page = 1
      if (this.search.operator || this.search.operationType || this.search.dateRange) {
        this.searchBy()
      } else {
        this.getLogList()
      }
    },
    handleCurrentChange(page) {
      this.listQuery.page = page
      if (this.search.operator || this.search.operationType || this.search.dateRange) {
        this.searchBy()
      } else {
        this.getLogList()
      }
    },
    getIndex(index) {
      return (this.listQuery.page - 1) * this.listQuery.size + index + 1
    },
    getOperationTypeTag(type) {
      const typeMap = {
        'LOGIN': 'success',
        'LOGOUT': 'info',
        'ACCOUNT': 'primary',
        'ROLE': 'warning',
        'MENU': 'danger'
      }
      return typeMap[type] || 'info'
    },
    getOperationTypeLabel(type) {
      const labelMap = {
        'LOGIN': '登录',
        'LOGOUT': '登出',
        'ACCOUNT': '账户',
        'ROLE': '角色',
        'MENU': '菜单'
      }
      return labelMap[type] || type
    },
    showParams(params) {
      try {
        this.currentParams = JSON.stringify(JSON.parse(params), null, 2)
      } catch (e) {
        this.currentParams = params
      }
      this.paramsDialogVisible = true
    }
  }
}
</script>

<style scoped>
.params-content {
  background-color: #f5f5f5;
  padding: 15px;
  border-radius: 4px;
  overflow-x: auto;
  max-height: 400px;
  white-space: pre-wrap;
  word-wrap: break-word;
}
</style>
