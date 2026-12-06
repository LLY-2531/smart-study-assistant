<script setup>
import { ref, computed, onMounted } from 'vue';
import { checkinApi, getCheckinStatusApi, getCheckinMonthApi, getTaskStatsApi } from '@/api/study';
import { ElMessage } from 'element-plus';

const pad = (n) => String(n).padStart(2, '0');
const todayStr = () => {
  const d = new Date();
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};

const status = ref({ checkedIn: false, streak: 0, totalDays: 0, checkinTime: '' });
const note = ref('');
const submitting = ref(false);

// 当前显示月份
const cursor = ref(new Date());
const monthDates = ref([]);
const monthLoading = ref(false);

const stats = ref({ total: 0, finished: 0, rate: 0 });

const monthLabel = computed(() => `${cursor.value.getFullYear()} 年 ${cursor.value.getMonth() + 1} 月`);

// 月历单元格
const cells = computed(() => {
  const y = cursor.value.getFullYear();
  const m = cursor.value.getMonth();
  const startWeekday = new Date(y, m, 1).getDay();
  const daysInMonth = new Date(y, m + 1, 0).getDate();
  const today = todayStr();

  const arr = [];
  for (let i = 0; i < startWeekday; i++) arr.push(null);
  for (let d = 1; d <= daysInMonth; d++) {
    const date = `${y}-${pad(m + 1)}-${pad(d)}`;
    arr.push({
      day: d,
      date,
      checked: monthDates.value.includes(date),
      isToday: date === today,
      future: date > today
    });
  }
  return arr;
});

const loadStatus = async () => {
  const res = await getCheckinStatusApi();
  if (res.code === 200) status.value = res.data;
};

const loadMonth = async () => {
  monthLoading.value = true;
  try {
    const m = `${cursor.value.getFullYear()}-${pad(cursor.value.getMonth() + 1)}`;
    const res = await getCheckinMonthApi(m);
    if (res.code === 200) monthDates.value = res.data.dates;
  } finally {
    monthLoading.value = false;
  }
};

const loadStats = async () => {
  const res = await getTaskStatsApi(todayStr());
  if (res.code === 200) stats.value = res.data;
};

onMounted(() => {
  loadStatus();
  loadMonth();
  loadStats();
});

const changeMonth = (offset) => {
  cursor.value = new Date(cursor.value.getFullYear(), cursor.value.getMonth() + offset, 1);
  loadMonth();
};

const doCheckin = async () => {
  if (status.value.checkedIn) return;
  submitting.value = true;
  try {
    const res = await checkinApi(note.value);
    if (res.code === 200) {
      status.value = res.data;
      note.value = '';
      ElMessage.success(`打卡成功，已连续 ${res.data.streak} 天`);
      loadMonth();
      loadStats();
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    submitting.value = false;
  }
};
</script>

<template>
  <h1>每日打卡</h1>

  <el-row :gutter="16">
    <!-- 今日打卡 -->
    <el-col :span="10">
      <el-card class="card today-card" shadow="never">
        <div class="today-head">
          <div>
            <div class="today-title">{{ status.checkedIn ? '今天已经打过卡了' : '今天还没打卡' }}</div>
            <div class="today-date">{{ todayStr() }}</div>
          </div>
          <div class="streak">
            <div class="streak-num">{{ status.streak }}</div>
            <div class="streak-label">连续天数</div>
          </div>
        </div>

        <div class="today-body">
          <el-input v-model="note" placeholder="写一句今天的学习目标（可选）" maxlength="200" :disabled="status.checkedIn"
            @keyup.enter="doCheckin" />
          <el-button type="primary" size="large" class="checkin-btn" :loading="submitting"
            :disabled="status.checkedIn" @click="doCheckin">
            {{ status.checkedIn ? '已完成今日打卡' : '立即打卡' }}
          </el-button>
          <div v-if="status.checkedIn" class="checkin-time">
            打卡时间：{{ status.checkinTime }}
          </div>
        </div>

        <div class="today-stats">
          <div class="stat">
            <div class="num">{{ status.totalDays }}</div>
            <div class="label">累计打卡</div>
          </div>
          <div class="stat">
            <div class="num">{{ monthDates.length }}</div>
            <div class="label">本月打卡</div>
          </div>
          <div class="stat">
            <div class="num">{{ stats.finished }}/{{ stats.total }}</div>
            <div class="label">今日任务</div>
          </div>
        </div>
      </el-card>
    </el-col>

    <!-- 打卡日历 -->
    <el-col :span="14">
      <el-card class="card" shadow="never" v-loading="monthLoading">
        <template #header>
          <div class="calendar-head">
            <span class="card-title">打卡日历</span>
            <div class="month-switch">
              <el-button size="small" circle @click="changeMonth(-1)">
                <el-icon><ArrowLeft /></el-icon>
              </el-button>
              <span class="month-label">{{ monthLabel }}</span>
              <el-button size="small" circle @click="changeMonth(1)">
                <el-icon><ArrowRight /></el-icon>
              </el-button>
            </div>
          </div>
        </template>

        <div class="weekdays">
          <span v-for="w in ['日', '一', '二', '三', '四', '五', '六']" :key="w">{{ w }}</span>
        </div>
        <div class="days">
          <div v-for="(c, i) in cells" :key="i" class="day-cell">
            <template v-if="c">
              <div class="day" :class="{ checked: c.checked, today: c.isToday, future: c.future }">
                <span>{{ c.day }}</span>
                <i v-if="c.checked" class="dot"></i>
              </div>
            </template>
          </div>
        </div>

        <div class="legend">
          <span><i class="dot inline"></i> 已打卡</span>
          <span><i class="today-mark inline"></i> 今天</span>
        </div>
      </el-card>
    </el-col>
  </el-row>

  <el-card class="card tip-card" shadow="never">
    <div class="tip-title">打卡小贴士</div>
    <ul class="tip-list">
      <li>每天打卡一次即可，重复打卡不会重复计数（数据库唯一索引保证）。</li>
      <li>连续天数从今天或昨天开始往前计算，中断一天会重新计数。</li>
      <li>打卡和任务完成情况会一起体现在首页仪表盘里。</li>
    </ul>
  </el-card>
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
.today-card {
  min-height: 330px;
}
.today-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}
.today-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.today-date {
  color: #909399;
  font-size: 13px;
  margin-top: 4px;
}
.streak {
  text-align: center;
  background: #f4f8ff;
  border-radius: 8px;
  padding: 6px 14px;
}
.streak-num {
  font-size: 26px;
  font-weight: 700;
  color: #409eff;
  line-height: 1.2;
}
.streak-label {
  font-size: 12px;
  color: #909399;
}
.today-body {
  margin-top: 18px;
}
.checkin-btn {
  width: 100%;
  margin-top: 14px;
}
.checkin-time {
  margin-top: 10px;
  font-size: 12px;
  color: #67c23a;
  text-align: center;
}
.today-stats {
  display: flex;
  margin-top: 20px;
  border-top: 1px dashed #ebeef5;
  padding-top: 14px;
}
.today-stats .stat {
  flex: 1;
  text-align: center;
}
.today-stats .num {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.today-stats .label {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
.calendar-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.month-switch {
  display: flex;
  align-items: center;
  gap: 10px;
}
.month-label {
  font-size: 14px;
  color: #303133;
  min-width: 96px;
  text-align: center;
}
.weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  text-align: center;
  color: #909399;
  font-size: 12px;
  margin-bottom: 6px;
}
.days {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 4px;
}
.day-cell {
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.day {
  position: relative;
  width: 38px;
  height: 38px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: #606266;
}
.day.today {
  border: 1px solid #409eff;
  color: #409eff;
  font-weight: 600;
}
.day.checked {
  background: #409eff;
  color: #fff;
}
.day.future {
  color: #c0c4cc;
}
.day .dot {
  position: absolute;
  bottom: 3px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #fff;
}
.legend {
  margin-top: 14px;
  color: #909399;
  font-size: 12px;
  display: flex;
  gap: 18px;
  align-items: center;
}
.legend .inline {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  vertical-align: middle;
  margin-right: 4px;
}
.legend .dot.inline {
  background: #409eff;
}
.legend .today-mark.inline {
  border: 1px solid #409eff;
}
.tip-card {
  border: 1px solid #ebeef5;
}
.tip-title {
  font-weight: 600;
  margin-bottom: 8px;
}
.tip-list {
  margin: 0;
  padding-left: 20px;
  color: #606266;
  font-size: 13px;
  line-height: 1.9;
}
</style>
