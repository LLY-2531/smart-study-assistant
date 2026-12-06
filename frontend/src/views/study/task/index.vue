<script setup>
import { ref, onMounted } from 'vue';
import {
  queryTaskPageApi, addTaskApi, updateTaskApi,
  updateTaskStatusApi, deleteTaskApi, batchDeleteTaskApi
} from '@/api/study';
import { ElMessage, ElMessageBox } from 'element-plus';

const pad = (n) => String(n).padStart(2, '0');
const todayStr = () => {
  const d = new Date();
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};

const categories = ['前端', '后端', '算法', '英语', '复盘', '其他'];

const list = ref([]);
const total = ref(0);
const currentPage = ref(1);
const pageSize = ref(10);
const loading = ref(false);

const query = ref({ date: todayStr(), status: '', category: '', keyword: '' });

onMounted(() => {
  search();
});

const search = async () => {
  loading.value = true;
  try {
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value,
      date: query.value.date || undefined,
      status: query.value.status === '' ? undefined : query.value.status,
      category: query.value.category || undefined,
      keyword: query.value.keyword || undefined
    };
    const res = await queryTaskPageApi(params);
    if (res.code === 200) {
      list.value = res.data.rows;
      total.value = res.data.total;
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    loading.value = false;
  }
};

const clear = () => {
  query.value = { date: '', status: '', category: '', keyword: '' };
  currentPage.value = 1;
  search();
};

const handleSizeChange = () => search();
const handleCurrentChange = () => search();

// ===== 新增 / 编辑 =====
const dialogVisible = ref(false);
const dialogTitle = ref('新增任务');
const formRef = ref();
const form = ref({});
const rules = {
  title: [
    { required: true, message: '请输入任务名称', trigger: 'blur' },
    { max: 120, message: '任务名称不能超过120个字符', trigger: 'blur' }
  ],
  taskDate: [{ required: true, message: '请选择计划日期', trigger: 'change' }],
  planHours: [{ required: true, message: '请填写计划时长', trigger: 'change' }]
};

const addTask = () => {
  dialogTitle.value = '新增任务';
  form.value = { title: '', category: '前端', taskDate: query.value.date || todayStr(), planHours: 1, deadline: '', description: '', status: 0 };
  dialogVisible.value = true;
  if (formRef.value) formRef.value.clearValidate();
};

const editTask = (row) => {
  dialogTitle.value = '编辑任务';
  form.value = { ...row };
  dialogVisible.value = true;
  if (formRef.value) formRef.value.clearValidate();
};

const save = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    const payload = { ...form.value, deadline: form.value.deadline || null };
    const res = form.value.id
      ? await updateTaskApi(form.value.id, payload)
      : await addTaskApi(payload);
    if (res.code === 200) {
      ElMessage.success('保存成功');
      dialogVisible.value = false;
      search();
    } else {
      ElMessage.error(res.msg);
    }
  });
};

// ===== 状态 =====
const changeStatus = async (row, status) => {
  const res = await updateTaskStatusApi(row.id, status);
  if (res.code === 200) {
    ElMessage.success(status === 1 ? '已标记完成' : (status === 2 ? '已放弃' : '已重置为待完成'));
    search();
  } else {
    ElMessage.error(res.msg);
  }
};

// ===== 删除 =====
const removeRow = (row) => {
  ElMessageBox.confirm(`确认删除任务「${row.title}」吗?`, '提示', {
    confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    const res = await deleteTaskApi(row.id);
    if (res.code === 200) {
      ElMessage.success('删除成功');
      if (list.value.length === 1 && currentPage.value > 1) currentPage.value--;
      search();
    } else {
      ElMessage.error(res.msg);
    }
  }).catch(() => {});
};

const selectedIds = ref([]);
const handleSelectionChange = (rows) => {
  selectedIds.value = rows.map(r => r.id);
};

const removeBatch = () => {
  if (!selectedIds.value.length) {
    ElMessage.info('请先选择要删除的任务');
    return;
  }
  ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 条任务吗?`, '提示', {
    confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    const res = await batchDeleteTaskApi(selectedIds.value);
    if (res.code === 200) {
      ElMessage.success('删除成功');
      search();
    } else {
      ElMessage.error(res.msg);
    }
  }).catch(() => {});
};

const statusType = (s) => (s === 1 ? 'success' : (s === 2 ? 'warning' : 'info'));
const statusText = (s) => (s === 1 ? '已完成' : (s === 2 ? '已放弃' : '待完成'));
</script>

<template>
  <h1>学习任务</h1>

  <!-- 搜索栏 -->
  <div class="container">
    <el-form :inline="true" :model="query">
      <el-form-item label="计划日期">
        <el-date-picker v-model="query.date" type="date" placeholder="不限" value-format="YYYY-MM-DD"
          style="width: 150px" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
          <el-option label="待完成" :value="0" />
          <el-option label="已完成" :value="1" />
          <el-option label="已放弃" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="分类">
        <el-select v-model="query.category" placeholder="全部" clearable style="width: 120px">
          <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键词">
        <el-input v-model="query.keyword" placeholder="任务名称/备注" clearable style="width: 180px"
          @keyup.enter="search" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button type="info" @click="clear">清空</el-button>
      </el-form-item>
    </el-form>
  </div>

  <!-- 操作按钮 -->
  <div class="container">
    <el-button type="primary" @click="addTask">+ 新增任务</el-button>
    <el-button type="danger" @click="removeBatch">- 批量删除</el-button>
  </div>

  <!-- 表格 -->
  <div class="container">
    <el-table v-loading="loading" :data="list" border style="width: 100%" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column prop="title" label="任务名称" min-width="220" show-overflow-tooltip />
      <el-table-column prop="category" label="分类" width="100" align="center">
        <template #default="scope">
          <el-tag v-if="scope.row.category" size="small" effect="plain">{{ scope.row.category }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="planHours" label="时长" width="90" align="center">
        <template #default="scope">
          {{ scope.row.planHours ? scope.row.planHours + ' h' : '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="taskDate" label="计划日期" width="120" align="center" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="scope">
          <el-tag :type="statusType(scope.row.status)" size="small">{{ statusText(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="备注" min-width="200" show-overflow-tooltip>
        <template #default="scope">
          <span class="desc">{{ (scope.row.description || '').replace(/\n/g, ' / ') || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="290" align="center">
        <template #default="scope">
          <el-button v-if="scope.row.status !== 1" type="success" size="small" link @click="changeStatus(scope.row, 1)">
            完成
          </el-button>
          <el-button v-else type="info" size="small" link @click="changeStatus(scope.row, 0)">撤回</el-button>
          <el-button v-if="scope.row.status === 0" type="warning" size="small" link @click="changeStatus(scope.row, 2)">
            放弃
          </el-button>
          <el-button type="primary" size="small" link @click="editTask(scope.row)">编辑</el-button>
          <el-button type="danger" size="small" link @click="removeRow(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>

  <!-- 分页 -->
  <div class="container">
    <el-pagination v-model:current-page="currentPage" v-model:page-size="pageSize"
      :page-sizes="[5, 10, 20, 50]" background layout="total, sizes, prev, pager, next, jumper"
      :total="total" @size-change="handleSizeChange" @current-change="handleCurrentChange" />
  </div>

  <!-- 新增/编辑 -->
  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600">
    <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
      <el-form-item label="任务名称" prop="title">
        <el-input v-model="form.title" placeholder="例如：完成 Vue3 组件通信练习" maxlength="120" show-word-limit />
      </el-form-item>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="分类">
            <el-select v-model="form.category" allow-create filterable placeholder="选择或输入" style="width: 100%">
              <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="计划日期" prop="taskDate">
            <el-date-picker v-model="form.taskDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="计划时长" prop="planHours">
            <el-input-number v-model="form.planHours" :min="0.5" :max="24" :step="0.5" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="截止时间">
            <el-date-picker v-model="form.deadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="可选" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="备注">
        <el-input v-model="form.description" type="textarea" :rows="3" placeholder="学习目标、资料链接等" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.container {
  margin: 10px 0;
}
.desc {
  color: #606266;
  font-size: 13px;
}
</style>
