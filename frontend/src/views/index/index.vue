<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue';
import * as echarts from 'echarts';
import { useRouter } from 'vue-router';
import { getTaskStatsApi, queryTaskPageApi, getTrendApi, checkinApi, updateTaskStatusApi } from '@/api/study';
import { ElMessage } from 'element-plus';

const router = useRouter();
const loginUser = JSON.parse(localStorage.getItem('loginUser') || '{}');

const pad = (n) => String(n).padStart(2, '0');
const now = new Date();
const today = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
const weekdays = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'];
const dateLabel = `${now.getFullYear()} 年 ${now.getMonth() + 1} 月 ${now.getDate()} 日 ${weekdays[now.getDay()]}`;

const greeting = (() => {
  const h = now.getHours();
  if (h < 6) return '夜深了';
  if (h < 12) return '早上好';
  if (h < 14) return '中午好';
  if (h < 18) return '下午好';
  return '晚上好';
})();

const stats = ref({ total: 0, finished: 0, pending: 0, rate: 0, planHours: 0, checkedIn: false, streak: 0, totalCheckinDays: 0 });
const tasks = ref([]);
const loading = ref(false);
const checkinLoading = ref(false);

const trendRef = ref(null);
let trendChart = null;

const loadAll = async () => {
  loading.value = true;
  try {
    const [s, t, tr] = await Promise.all([
      getTaskStatsApi(today),
      queryTaskPageApi({ date: today, page: 1, pageSize: 8 }),
      getTrendApi(7)
    ]);
    if (s.code === 200) stats.value = s.data;
    if (t.code === 200) tasks.value = t.data.rows;
    if (tr.code === 200) {
      await nextTick();
      renderTrend(tr.data);
    }
  } finally {
    loading.value = false;
  }
};

const renderTrend = (data) => {
  if (!trendRef.value) return;
  if (!trendChart) trendChart = echarts.init(trendRef.value);
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['计划任务', '已完成', '完成率'], bottom: 0, itemWidth: 12, itemHeight: 8 },
    grid: { left: 40, right: 44, top: 20, bottom: 42 },
    xAxis: {
      type: 'category',
      data: data.map(d => d.date.slice(5)),
      axisLine: { lineStyle: { color: '#dcdfe6' } },
      axisLabel: { color: '#909399' }
    },
    yAxis: [
      { type: 'value', name: '任务', minInterval: 1, axisLabel: { color: '#909399' }, splitLine: { lineStyle: { color: '#f0f2f5' } } },
      { type: 'value', name: '完成率', max: 100, axisLabel: { color: '#909399', formatter: '{value}%' }, splitLine: { show: false } }
    ],
    series: [
      { name: '计划任务', type: 'bar', barWidth: 10, itemStyle: { color: '#c6e2ff', borderRadius: [3, 3, 0, 0] }, data: data.map(d => d.total) },
      { name: '已完成', type: 'bar', barWidth: 10, itemStyle: { color: '#409eff', borderRadius: [3, 3, 0, 0] }, data: data.map(d => d.finished) },
      { name: '完成率', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, itemStyle: { color: '#67c23a' }, lineStyle: { width: 2 }, data: data.map(d => d.rate) }
    ]
  });
};

const handleResize = () => trendChart && trendChart.resize();

onMounted(() => {
  loadAll();
  window.addEventListener('resize', handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize);
  trendChart && trendChart.dispose();
  trendChart = null;
});

const doCheckin = async () => {
  if (stats.value.checkedIn) return;
  checkinLoading.value = true;
  try {
    const res = await checkinApi('来自首页打卡');
    if (res.code === 200) {
      stats.value.checkedIn = true;
      stats.value.streak = res.data.streak;
      stats.value.totalCheckinDays = res.data.totalDays;
      ElMessage.success(`打卡成功，已连续 ${res.data.streak} 天`);
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    checkinLoading.value = false;
  }
};

const finish = async (row) => {
  const res = await updateTaskStatusApi(row.id, 1);
  if (res.code === 200) {
    ElMessage.success('已完成，继续保持');
    loadAll();
  } else {
    ElMessage.error(res.msg);
  }
};

const go = (path) => router.push(path);
</script>

<template>
  <div v-loading="loading">
    <!-- 欢迎条 -->
    <div class="hero">
      <div>
        <div class="hero-title">{{ greeting }}，{{ loginUser.name || loginUser.username }}</div>
        <div class="hero-sub">{{ dateLabel }}　·　今天也把计划往前推一点</div>
      </div>
      <div class="hero-right">
        <el-tag v-if="stats.checkedIn" type="success" effect="dark" size="large">
          今日已打卡 · 连续 {{ stats.streak }} 天
        </el-tag>
        <el-button v-else type="primary" size="large" :loading="checkinLoading" @click="doCheckin">
          立即打卡
        </el-button>
      </div>
    </div>

    <!-- 每日指标 -->
    <el-row :gutter="16" class="metric-row">
      <el-col :span="6">
        <el-card class="metric" shadow="never">
          <div class="metric-label">今日任务</div>
          <div class="metric-value">{{ stats.total }} <span class="unit">项</span></div>
          <div class="metric-foot">待完成 {{ stats.pending }} 项</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="metric" shadow="never">
          <div class="metric-label">已完成</div>
          <div class="metric-value">{{ stats.finished }} <span class="unit">项</span></div>
          <div class="metric-foot">已放弃 {{ stats.abandoned || 0 }} 项</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="metric" shadow="never">
          <div class="metric-label">完成率</div>
          <div class="metric-value">{{ stats.rate }}<span class="unit">%</span></div>
          <el-progress :percentage="Number(stats.rate) || 0" :show-text="false" :stroke-width="6" class="metric-progress" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="metric" shadow="never">
          <div class="metric-label">计划时长</div>
          <div class="metric-value">{{ stats.planHours || 0 }} <span class="unit">小时</span></div>
          <div class="metric-foot">累计打卡 {{ stats.totalCheckinDays }} 天</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <!-- 今日任务 -->
      <el-col :span="14">
        <el-card class="panel" shadow="never">
          <template #header>
            <div class="panel-head">
              <span class="panel-title">今日任务</span>
              <el-button type="primary" link @click="go('/study/task')">全部任务 →</el-button>
            </div>
          </template>

          <el-empty v-if="!tasks.length" description="今天还没有任务，让 AI 帮你规划一下" :image-size="80">
            <el-button type="primary" @click="go('/study/ai')">生成今日规划</el-button>
          </el-empty>

          <div v-else class="task-list">
            <div v-for="t in tasks" :key="t.id" class="task" :class="{ done: t.status === 1 }">
              <el-checkbox :model-value="t.status === 1" :disabled="t.status !== 0" @change="finish(t)" />
              <div class="task-main">
                <div class="task-title">{{ t.title }}</div>
                <div class="task-desc">{{ (t.description || '').split('\n')[0] }}</div>
              </div>
              <el-tag size="small" effect="plain">{{ t.category || '未分类' }}</el-tag>
              <span class="task-hours">{{ t.planHours }}h</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 趋势 -->
      <el-col :span="10">
        <el-card class="panel" shadow="never">
          <template #header>
            <div class="panel-head">
              <span class="panel-title">近 7 天完成趋势</span>
              <el-button type="primary" link @click="go('/study/checkin')">去打卡 →</el-button>
            </div>
          </template>
          <div ref="trendRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 快捷入口 -->
    <el-card class="panel" shadow="never">
      <template #header><span class="panel-title">快捷入口</span></template>
      <div class="quick">
        <div class="quick-item" @click="go('/study/ai')">
          <el-icon class="quick-icon"><MagicStick /></el-icon>
          <div>
            <div class="quick-title">AI 生成规划</div>
            <div class="quick-sub">输入需求，自动拆成今日任务</div>
          </div>
        </div>
        <div class="quick-item" @click="go('/study/ai')">
          <el-icon class="quick-icon"><Document /></el-icon>
          <div>
            <div class="quick-title">昨日复盘</div>
            <div class="quick-sub">看看昨天哪些没做到</div>
          </div>
        </div>
        <div class="quick-item" @click="go('/study/task')">
          <el-icon class="quick-icon"><List /></el-icon>
          <div>
            <div class="quick-title">任务管理</div>
            <div class="quick-sub">新增 / 编辑 / 勾选完成</div>
          </div>
        </div>
        <div class="quick-item" @click="go('/study/profile')">
          <el-icon class="quick-icon"><User /></el-icon>
          <div>
            <div class="quick-title">个人中心</div>
            <div class="quick-sub">昵称、密码与学习统计</div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.hero {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18px 22px;
  margin-bottom: 16px;
  border-radius: 8px;
  background: linear-gradient(120deg, #e8f3ff, #f2fbf3);
}
.hero-title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}
.hero-sub {
  margin-top: 6px;
  color: #606266;
  font-size: 13px;
}
.metric-row {
  margin-bottom: 0;
}
.metric {
  border: 1px solid #ebeef5;
  margin-bottom: 16px;
}
.metric-label {
  color: #909399;
  font-size: 13px;
}
.metric-value {
  font-size: 26px;
  font-weight: 700;
  color: #303133;
  margin-top: 6px;
}
.metric-value .unit {
  font-size: 13px;
  font-weight: 400;
  color: #909399;
  margin-left: 2px;
}
.metric-foot {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
}
.metric-progress {
  margin-top: 10px;
}
.panel {
  border: 1px solid #ebeef5;
  margin-bottom: 16px;
}
.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.panel-title {
  font-weight: 600;
  font-size: 15px;
}
.task-list {
  max-height: 360px;
  overflow-y: auto;
}
.task {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px dashed #ebeef5;
}
.task:last-child {
  border-bottom: none;
}
.task.done .task-title {
  color: #a8abb2;
  text-decoration: line-through;
}
.task-main {
  flex: 1;
  min-width: 0;
}
.task-title {
  font-size: 14px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.task-desc {
  font-size: 12px;
  color: #909399;
  margin-top: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.task-hours {
  color: #e6a23c;
  font-size: 13px;
  min-width: 32px;
  text-align: right;
}
.chart {
  width: 100%;
  height: 300px;
}
.quick {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.quick-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}
.quick-item:hover {
  border-color: #409eff;
  background: #f4f8ff;
}
.quick-icon {
  font-size: 22px;
  color: #409eff;
}
.quick-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.quick-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 3px;
}
</style>
