<script setup>
import { ref, onMounted, computed } from 'vue';
import MarkdownIt from 'markdown-it';
import {
  generatePlanApi, generateReviewApi, getReportHistoryApi, getReportApi, addTaskApi
} from '@/api/study';
import { ElMessage } from 'element-plus';

const md = new MarkdownIt({ html: false, linkify: true, breaks: false });
const render = (text) => md.render(text || '');

const pad = (n) => String(n).padStart(2, '0');
const todayStr = () => {
  const d = new Date();
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};

// ===== 生成 =====
const requirement = ref('');
const targetDate = ref(todayStr());
const autoSave = ref(false);
const generating = ref(false);

const result = ref(null);
const reportType = ref(''); // plan / review

const examples = [
  '我想两个月内系统学会 Vue3 和 Spring Boot，每天能学 3 小时',
  '准备下个月的英语四级，重点是听力和阅读，每天 2 小时',
  '算法基础薄弱，想用三周把数组、链表、双指针刷熟，每天 2.5 小时'
];

const useExample = (text) => {
  requirement.value = text;
};

const generatePlan = async () => {
  if (requirement.value.trim().length < 5) {
    ElMessage.warning('请先描述你的学习需求（至少 5 个字）');
    return;
  }
  generating.value = true;
  try {
    const res = await generatePlanApi({
      requirement: requirement.value.trim(),
      date: targetDate.value,
      autoSave: autoSave.value
    });
    if (res.code === 200) {
      result.value = res.data;
      reportType.value = 'plan';
      if (res.data.savedCount > 0) {
        ElMessage.success(`规划已生成，并导入 ${res.data.savedCount} 条任务`);
      } else {
        ElMessage.success('规划已生成');
      }
      loadHistory();
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    generating.value = false;
  }
};

const generateReview = async () => {
  generating.value = true;
  try {
    const res = await generateReviewApi();
    if (res.code === 200) {
      result.value = res.data;
      reportType.value = 'review';
      ElMessage.success('昨日复盘已生成');
      loadHistory();
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    generating.value = false;
  }
};

// ===== 导入任务 =====
const importing = ref(false);
const importTasks = async () => {
  if (!result.value || !result.value.tasks || !result.value.tasks.length) return;
  importing.value = true;
  try {
    const reqs = result.value.tasks.map((t) => addTaskApi({
      title: t.title,
      description: t.description,
      category: t.category,
      planHours: t.planHours,
      taskDate: result.value.reportDate,
      status: 0
    }));
    await Promise.all(reqs);
    ElMessage.success(`已导入 ${result.value.tasks.length} 条任务`);
    result.value.savedCount = result.value.tasks.length;
  } finally {
    importing.value = false;
  }
};

// ===== 历史报告 =====
const historyType = ref('');
const historyList = ref([]);
const historyLoading = ref(false);

const loadHistory = async () => {
  historyLoading.value = true;
  try {
    const res = await getReportHistoryApi({
      type: historyType.value || undefined,
      page: 1,
      pageSize: 10
    });
    if (res.code === 200) {
      historyList.value = res.data.rows;
    }
  } finally {
    historyLoading.value = false;
  }
};

const openHistory = async (row) => {
  const res = await getReportApi(row.id);
  if (res.code === 200) {
    result.value = {
      reportId: res.data.id,
      reportDate: res.data.reportDate,
      reportType: res.data.reportType,
      content: res.data.content,
      model: res.data.model,
      tasks: [],
      savedCount: 0
    };
    reportType.value = res.data.reportType;
  }
};

const summary = (content) => {
  if (!content) return '';
  const text = content.replace(/[#>*`|\-]/g, ' ').replace(/\s+/g, ' ').trim();
  return text.length > 46 ? text.slice(0, 46) + '…' : text;
};

const canImport = computed(() => reportType.value === 'plan'
  && result.value && result.value.tasks && result.value.tasks.length > 0
  && !result.value.savedCount);

onMounted(loadHistory);
</script>

<template>
  <h1>AI 助手</h1>

  <!-- 需求输入 -->
  <el-card class="card" shadow="never">
    <template #header>
      <span class="card-title">告诉 AI 你的学习需求</span>
      <span class="card-sub">AI 会结合你昨天的遗留任务和历史学习偏好，制定今天的计划</span>
    </template>

    <el-input v-model="requirement" type="textarea" :rows="3" maxlength="500" show-word-limit
      placeholder="例如：我想两个月内系统学会 Vue3 和 Spring Boot，每天能学 3 小时" />

    <div class="examples">
      <span class="label">试试：</span>
      <el-link v-for="e in examples" :key="e" type="primary" :underline="false" class="example"
        @click="useExample(e)">{{ e }}</el-link>
    </div>

    <div class="actions">
      <el-date-picker v-model="targetDate" type="date" value-format="YYYY-MM-DD" placeholder="规划日期"
        style="width: 150px" />
      <el-switch v-model="autoSave" active-text="生成后自动导入为任务" />
      <div class="grow"></div>
      <el-button type="primary" :loading="generating" @click="generatePlan">
        <el-icon><MagicStick /></el-icon> 生成今日规划
      </el-button>
      <el-button type="success" plain :loading="generating" @click="generateReview">
        <el-icon><Document /></el-icon> 生成昨日复盘
      </el-button>
    </div>
  </el-card>

  <el-row :gutter="16">
    <!-- 结果区 -->
    <el-col :span="16">
      <el-card class="card result-card" shadow="never" v-loading="generating">
        <template #header>
          <div class="result-head">
            <span class="card-title">
              {{ reportType === 'review' ? '学习复盘' : '学习规划' }}
              <el-tag v-if="result" size="small" type="success" effect="plain">
                AI · {{ result.model }}
              </el-tag>
            </span>
            <span v-if="result" class="card-sub">{{ result.reportDate }}</span>
          </div>
        </template>

        <el-empty v-if="!result" description="输入需求后点击「生成今日规划」，或直接生成昨日复盘" />

        <template v-else>
          <div class="markdown-body" v-html="render(result.content)"></div>

          <div v-if="result.tasks && result.tasks.length" class="task-block">
            <div class="task-block-head">
              <span>结构化任务（{{ result.tasks.length }} 条）</span>
              <el-button v-if="canImport" type="primary" size="small" :loading="importing" @click="importTasks">
                一键导入为任务
              </el-button>
              <el-tag v-else type="success" size="small" effect="plain">已导入 {{ result.savedCount }} 条</el-tag>
            </div>
            <div v-for="(t, i) in result.tasks" :key="i" class="task-item">
              <div class="task-item-head">
                <span class="idx">{{ i + 1 }}</span>
                <span class="title">{{ t.title }}</span>
                <el-tag size="small" effect="plain">{{ t.category || '未分类' }}</el-tag>
                <span class="hours">{{ t.planHours }} h</span>
              </div>
              <div class="task-item-desc">{{ (t.description || '').replace(/\n/g, '　') }}</div>
            </div>
          </div>
        </template>
      </el-card>
    </el-col>

    <!-- 历史 -->
    <el-col :span="8">
      <el-card class="card history-card" shadow="never" v-loading="historyLoading">
        <template #header>
          <div class="result-head">
            <span class="card-title">历史报告</span>
            <el-select v-model="historyType" size="small" style="width: 104px" @change="loadHistory">
              <el-option label="全部" value="" />
              <el-option label="规划" value="plan" />
              <el-option label="复盘" value="review" />
            </el-select>
          </div>
        </template>

        <el-empty v-if="!historyList.length" description="暂无报告" :image-size="80" />
        <div v-else class="history-list">
          <div v-for="h in historyList" :key="h.id" class="history-item" @click="openHistory(h)">
            <div class="history-top">
              <el-tag size="small" :type="h.reportType === 'plan' ? 'primary' : 'success'" effect="plain">
                {{ h.reportType === 'plan' ? '规划' : '复盘' }}
              </el-tag>
              <span class="date">{{ h.reportDate }}</span>
            </div>
            <div class="history-summary">{{ summary(h.content) }}</div>
          </div>
        </div>
      </el-card>
    </el-col>
  </el-row>
</template>

<style scoped>
.card {
  margin-bottom: 16px;
  border: 1px solid #ebeef5;
}
.card-title {
  font-weight: 600;
  font-size: 15px;
}
.card-sub {
  margin-left: 10px;
  color: #909399;
  font-size: 12px;
}
.examples {
  margin-top: 10px;
  font-size: 12px;
  color: #909399;
}
.example {
  margin-right: 12px;
  font-size: 12px;
}
.actions {
  margin-top: 14px;
  display: flex;
  align-items: center;
  gap: 12px;
}
.grow {
  flex: 1;
}
.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.result-card {
  min-height: 460px;
}
.history-card {
  min-height: 460px;
}
.history-list {
  max-height: 520px;
  overflow-y: auto;
}
.history-item {
  padding: 10px 6px;
  border-bottom: 1px dashed #ebeef5;
  cursor: pointer;
}
.history-item:hover {
  background: #f5f7fa;
}
.history-top {
  display: flex;
  align-items: center;
  gap: 8px;
}
.history-top .date {
  color: #909399;
  font-size: 12px;
}
.history-summary {
  margin-top: 6px;
  color: #606266;
  font-size: 12px;
  line-height: 1.5;
}
.task-block {
  margin-top: 18px;
  border-top: 1px dashed #ebeef5;
  padding-top: 14px;
}
.task-block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  font-weight: 600;
  font-size: 14px;
}
.task-item {
  padding: 10px 12px;
  margin-bottom: 8px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafcff;
}
.task-item-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.task-item-head .idx {
  width: 20px;
  height: 20px;
  line-height: 20px;
  text-align: center;
  border-radius: 50%;
  background: #409eff;
  color: #fff;
  font-size: 12px;
}
.task-item-head .title {
  font-weight: 600;
  color: #303133;
}
.task-item-head .hours {
  margin-left: auto;
  color: #e6a23c;
  font-size: 13px;
}
.task-item-desc {
  margin-top: 6px;
  margin-left: 28px;
  color: #606266;
  font-size: 12px;
  line-height: 1.6;
}

/* Markdown 渲染样式 */
.markdown-body {
  font-size: 14px;
  line-height: 1.75;
  color: #303133;
}
.markdown-body :deep(h2) {
  font-size: 19px;
  margin: 4px 0 14px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
.markdown-body :deep(h3) {
  font-size: 15px;
  margin: 18px 0 8px;
  color: #409eff;
}
.markdown-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 10px 0;
  font-size: 13px;
}
.markdown-body :deep(th),
.markdown-body :deep(td) {
  border: 1px solid #ebeef5;
  padding: 8px 10px;
  text-align: left;
}
.markdown-body :deep(th) {
  background: #f5f7fa;
  font-weight: 600;
}
.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  padding-left: 22px;
}
.markdown-body :deep(li) {
  margin: 4px 0;
}
.markdown-body :deep(blockquote) {
  margin: 14px 0 0;
  padding: 8px 12px;
  border-left: 3px solid #409eff;
  background: #f4f8ff;
  color: #606266;
}
.markdown-body :deep(p) {
  margin: 8px 0;
}
</style>
