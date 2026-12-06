<script setup>
import { ref, onMounted } from 'vue';
import { queryPageApi } from '@/api/log';
import { formatDateTime } from '@/utils/format';

//日志列表
const logList = ref([]);

//分页
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);

//钩子函数
onMounted(() => {
  search();
});

//查询日志
const search = async () => {
  const result = await queryPageApi(currentPage.value, pageSize.value);
  if (result.code) {
    logList.value = result.data.rows;
    total.value = result.data.total;
  }
};

//每页记录数变化
const handleSizeChange = () => {
  search();
};
//页码变化
const handleCurrentChange = () => {
  search();
};

//时间格式化 yyyy-MM-dd HH:mm:ss
const formatTime = (time) => formatDateTime(time);
</script>

<template>
  <h1>日志信息</h1>

  <div class="container">
    <el-table :data="logList" border style="width: 100%">
      <el-table-column type="index" label="序号" width="70" align="center" />
      <el-table-column prop="operateEmpName" label="操作人" width="110" align="center" />
      <el-table-column label="操作时间" width="180" align="center">
        <template #default="scope">
          {{ formatTime(scope.row.operateTime) }}
        </template>
      </el-table-column>
      <el-table-column prop="className" label="操作类名" width="200" align="center" show-overflow-tooltip />
      <el-table-column prop="methodName" label="操作方法" width="120" align="center" />
      <el-table-column prop="methodParams" label="操作参数" min-width="180" align="center" show-overflow-tooltip />
      <el-table-column prop="returnValue" label="返回值" min-width="200" align="center" show-overflow-tooltip />
      <el-table-column label="耗时" width="100" align="center">
        <template #default="scope">
          {{ scope.row.costTime }} ms
        </template>
      </el-table-column>
    </el-table>
  </div>

  <!-- 分页条 -->
  <div class="container">
    <el-pagination
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :page-sizes="[5, 10, 20, 30, 50]"
      background
      layout="total, sizes, prev, pager, next, jumper"
      :total="total"
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
    />
  </div>
</template>

<style scoped>
.container {
  margin: 10px 0px;
}
</style>
