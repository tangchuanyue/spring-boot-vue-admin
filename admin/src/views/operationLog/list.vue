<template>
  <div class="app-container">
    <div class="filter-container">
      <el-form :inline="true">
        <el-form-item>
          <el-button
            type="success"
            size="mini"
            icon="el-icon-refresh"
            @click.native.prevent="getLogList"
          >刷新</el-button>
        </el-form-item>

        <el-form-item>
          <el-select v-model="search.operationType" placeholder="操作类型">
            <el-option label="全部" value="" />
            <el-option label="登录" value="登录" />
            <el-option label="登出" value="登出" />
            <el-option label="账户" value="账户" />
            <el-option label="角色" value="角色" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-input v-model="search.username" placeholder="操作用户"></el-input>
        </el-form-item>
        <el-form-item>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="yyyy-MM-dd HH:mm:ss">
          </el-date-picker>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchBy" :loading="btnLoading">查询</el-button>
        </el-form-item>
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
      <el-table-column label="操作用户" align="center" prop="username" width="120" />
      <el-table-column label="操作类型" align="center" prop="operationType" width="100">
        <template slot-scope="scope">
          <el-tag :type="getTagType(scope.row.operationType)" size="small">{{ scope.row.operationType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作描述" align="center" prop="description" min-width="200" />
      <el-table-column label="操作IP" align="center" prop="ip" width="140" />
      <el-table-column label="请求参数" align="center" prop="requestParams" min-width="150">
        <template slot-scope="scope">
          <el-popover placement="top-start" title="请求参数详情" width="400" trigger="hover">
            <pre style="white-space: pre-wrap; word-break: break-all;">{{ scope.row.requestParams }}</pre>
            <span slot="reference" class="params-text">{{ scope.row.requestParams && scope.row.requestParams.length > 20 ? scope.row.requestParams.substring(0, 20) + '...' : scope.row.requestParams }}</span>
          </el-popover>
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
  </div>
</template>
<script>
import { list as getLogList, search } from '@/api/operationLog'
import { unix2CurrentTime } from '@/utils'

export default {
  created() {
    this.getLogList()
  },
  data() {
    return {
      logList: [],
      accountList: [],
      listLoading: false,
      total: 0,
      listQuery: {
        page: 1,
        size: 10
      },
      btnLoading: false,
      dateRange: [],
      search: {
        page: null,
        size: null,
        operationType: '',
        username: '',
        startDate: '',
        endDate: ''
      }
    }
  },
  methods: {
    unix2CurrentTime,
    getTagType(type) {
      const typeMap = {
        '登录': 'success',
        '登出': 'info',
        '账户': 'warning',
        '角色': 'primary',
        '菜单': 'danger'
      }
      return typeMap[type] || 'info'
    },
    getLogList() {
      this.listLoading = true
      getLogList(this.listQuery).then(response => {
        this.logList = response.data.list
        this.total = response.data.total
        this.listLoading = false
      }).catch(res => {
        this.$message.error('加载日志列表失败')
        this.listLoading = false
      })
    },
    searchBy() {
      this.btnLoading = true
      this.listLoading = true
      this.search.page = this.listQuery.page
      this.search.size = this.listQuery.size
      if (this.dateRange && this.dateRange.length === 2) {
        this.search.startDate = this.dateRange[0]
        this.search.endDate = this.dateRange[1]
      } else {
        this.search.startDate = ''
        this.search.endDate = ''
      }
      search(this.search).then(response => {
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
      this.searchBy()
    },
    handleCurrentChange(page) {
      this.listQuery.page = page
      this.searchBy()
    },
    getIndex(index) {
      return (this.listQuery.page - 1) * this.listQuery.size + index + 1
    }
  }
}
</script>
<style>
.params-text {
  color: #409EFF;
  cursor: pointer;
}
.params-text:hover {
  text-decoration: underline;
}
</style>
