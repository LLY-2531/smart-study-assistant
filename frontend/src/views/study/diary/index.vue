<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue';
import {
  saveDiaryApi, getDiaryByDateApi, getDiaryMonthApi, getDiaryPageApi, deleteDiaryApi,
  getTaskStatsApi
} from '@/api/study';
import { ElMessage, ElMessageBox } from 'element-plus';

const pad = (n) => String(n).padStart(2, '0');
const fmt = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const today = fmt(new Date());

const date = ref(today);
const lastLoaded = ref(today);
const content = ref('');
const mood = ref('');
const saveLabel = ref('');
const exists = ref(false);
const dirty = ref(false);
const saving = ref(false);
const loading = ref(false);

const stats = ref({ total: 0, finished: 0, rate: 0 });

// 历史列表
const history = ref([]);
const total = ref(0);
const page = ref(1);
const pageSize = ref(8);
const keyword = ref('');
const historyLoading = ref(false);

// 本月统计
const monthDays = ref([]);

const wordCount = computed(() => (content.value || '').replace(/\s/g, '').length);
const monthWordCount = computed(() => monthDays.value.reduce((sum, d) => sum + (d.wordCount || 0), 0));

const moods = [
  { label: '顺利', value: '顺利', type: 'success' },
  { label: '一般', value: '一般', type: 'info' },
  { label: '吃力', value: '吃力', type: 'warning' }
];

const loadDate = async (d) => {
  loading.value = true;
  try {
    const [diaryRes, statsRes] = await Promise.all([
      getDiaryByDateApi(d),
      getTaskStatsApi(d)
    ]);
    if (diaryRes.code === 200) {
      const data = diaryRes.data;
      content.value = data ? data.content : '';
      mood.value = data ? (data.mood || '') : '';
      exists.value = !!data;
      saveLabel.value = data ? `上次保存于 ${data.updatedAt}` : '';
      dirty.value = false;
    }
    if (statsRes.code === 200) {
      stats.value = statsRes.data;
    }
  } finally {
    loading.value = false;
  }
};

const loadHistory = async () => {
  historyLoading.value = true;
  try {
    const res = await getDiaryPageApi({
      page: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined
    });
    if (res.code === 200) {
      history.value = res.data.rows;
      total.value = res.data.total;
    }
  } finally {
    historyLoading.value = false;
  }
};

const loadMonth = async () => {
  const month = date.value.slice(0, 7);
  const res = await getDiaryMonthApi(month);
  if (res.code === 200) {
    monthDays.value = res.data;
  }
};

onMounted(async () => {
  await loadDate(date.value);
  await Promise.all([loadHistory(), loadMonth()]);
});

// 切换日期：有未保存内容先确认
const onDateChange = async (val) => {
  if (!val) {
    date.value = lastLoaded.value;
    return;
  }
  if (dirty.value && content.value.trim()) {
    try {
      await ElMessageBox.confirm('当前内容还没保存，切换后会被覆盖，确定切换吗？', '提示', {
        confirmButtonText: '切换', cancelButtonText: '留下', type: 'warning'
      });
    } catch (e) {
      date.value = lastLoaded.value;
      return;
    }
  }
  lastLoaded.value = val;
  await loadDate(val);
  loadMonth();
};

const save = async () => {
  if (!content.value.trim()) {
    ElMessage.warning('先写点内容再保存');
    return;
  }
  saving.value = true;
  try {
    const res = await saveDiaryApi({
      diaryDate: date.value,
      content: content.value,
      mood: mood.value || null
    });
    if (res.code === 200) {
      ElMessage.success(res.data.created ? '日记已保存' : '日记已更新');
      exists.value = true;
      saveLabel.value = `上次保存于 ${res.data.diary.updatedAt}`;
      dirty.value = false;
      await Promise.all([loadHistory(), loadMonth()]);
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    saving.value = false;
  }
};

const openHistory = async (row) => {
  if (row.diaryDate === date.value) return;
  if (dirty.value && content.value.trim()) {
    try {
      await ElMessageBox.confirm('当前内容还没保存，切换后会被覆盖，确定吗？', '提示', {
        confirmButtonText: '切换', cancelButtonText: '取消', type: 'warning'
      });
    } catch (e) {
      return;
    }
  }
  date.value = row.diaryDate;
  lastLoaded.value = row.diaryDate;
  await loadDate(row.diaryDate);
  loadMonth();
};

const remove = (row) => {
  ElMessageBox.confirm(`确认删除 ${row.diaryDate} 的日记吗？`, '提示', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    const res = await deleteDiaryApi(row.id);
    if (res.code === 200) {
      ElMessage.success('已删除');
      if (row.diaryDate === date.value) {
        content.value = '';
        mood.value = '';
        exists.value = false;
        saveLabel.value = '';
      }
      await Promise.all([loadHistory(), loadMonth()]);
    } else {
      ElMessage.error(res.msg);
    }
  }).catch(() => {});
};

const search = () => {
  page.value = 1;
  loadHistory();
};

// Ctrl + S 保存
const onKeydown = (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') {
    e.preventDefault();
    if (!saving.value) save();
  }
};

onMounted(() => window.addEventListener('keydown', onKeydown));
onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown));

const disableFuture = (d) => d.getTime() > Date.now();
</script>

<template>
  <h1>学习日记</h1>

  <el-row :gutter="16">
    <!-- 写作区 -->
    <el-col :span="15">
      <el-card class="card" shadow="never" v-loading="loading">
        <template #header>
          <div class="head">
            <div class="head-left">
              <el-date-picker v-model="date" type="date" value-format="YYYY-MM-DD" :disabled-date="disableFuture"
                :clearable="false" style="width: 150px" @change="onDateChange" />
              <div class="moods">
                <span class="mood-label">今天状态</span>
                <el-tag v-for="m in moods" :key="m.value" :type="m.type" effect="plain" size="small"
                  class="mood" :class="{ active: mood === m.value }" @click="mood = mood === m.value ? '' : m.value">
                  {{ m.label }}
                </el-tag>
              </div>
            </div>
            <div class="head-right">
              <span class="count">{{ wordCount }} 字</span>
              <el-button type="primary" :loading="saving" @click="save">保存日记</el-button>
            </div>
          </div>
        </template>

        <div class="context-tip">
          <span>当天任务：{{ stats.total }} 项，已完成 {{ stats.finished }} 项（{{ stats.rate }}%）</span>
          <el-tag v-if="exists" size="small" type="success" effect="plain">当天已有日记，保存将覆盖更新</el-tag>
          <el-tag v-else size="small" type="info" effect="plain">还没有记录</el-tag>
        </div>

        <el-input v-model="content" type="textarea" :rows="16" resize="none" maxlength="5000" show-word-limit
          class="editor" placeholder="今天学了什么？写下来会更牢：
· 掌握了哪些知识点
· 卡在哪里、怎么解决的
· 明天的第一步"
          @input="dirty = true" />

        <div class="foot">
          <span class="save-label">{{ saveLabel }}</span>
          <span class="hint">Ctrl + S 快速保存</span>
        </div>
      </el-card>
    </el-col>

    <!-- 历史 -->
    <el-col :span="9">
      <el-card class="card" shadow="never">
        <template #header>
          <div class="head">
            <span class="card-title">往期日记</span>
            <span class="month-stat">本月 {{ monthDays.length }} 篇 · {{ monthWordCount }} 字</span>
          </div>
        </template>

        <el-input v-model="keyword" placeholder="搜索日记内容" clearable size="small" class="search"
          @keyup.enter="search" @clear="search">
          <template #append>
            <el-button @click="search">搜索</el-button>
          </template>
        </el-input>

        <div v-loading="historyLoading" class="history">
          <el-empty v-if="!history.length" description="还没有写过日记" :image-size="70" />
          <div v-for="h in history" :key="h.id" class="item" :class="{ active: h.diaryDate === date }"
            @click="openHistory(h)">
            <div class="item-head">
              <span class="day">{{ h.diaryDate }}</span>
              <el-tag v-if="h.mood" size="small" effect="plain"
                :type="h.mood === '顺利' ? 'success' : (h.mood === '吃力' ? 'warning' : 'info')">
                {{ h.mood }}
              </el-tag>
              <span class="words">{{ h.wordCount }} 字</span>
              <el-icon class="del" @click.stop="remove(h)"><Delete /></el-icon>
            </div>
            <div class="item-text">{{ (h.content || '').replace(/\n/g, ' ').slice(0, 54) }}</div>
          </div>
        </div>

        <el-pagination v-if="total > pageSize" v-model:current-page="page" :page-size="pageSize" small
          layout="prev, pager, next" :total="total" class="pager" @current-change="loadHistory" />
      </el-card>
    </el-col>
  </el-row>
</template>

<style scoped>
.card {
  border: 1px solid #ebeef5;
  margin-bottom: 16px;
}
.card-title {
  font-weight: 600;
  font-size: 15px;
}
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
.head-left {
  display: flex;
  align-items: center;
  gap: 14px;
}
.head-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.moods {
  display: flex;
  align-items: center;
  gap: 6px;
}
.mood-label {
  font-size: 12px;
  color: #909399;
}
.mood {
  cursor: pointer;
  opacity: 0.65;
}
.mood.active {
  opacity: 1;
  border-color: #409eff;
  color: #409eff;
}
.count {
  font-size: 12px;
  color: #909399;
}
.context-tip {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
  padding: 8px 10px;
  background: #fafcff;
  border: 1px solid #f0f2f5;
  border-radius: 4px;
}
.editor :deep(.el-textarea__inner) {
  font-size: 14px;
  line-height: 1.9;
  padding: 12px 14px;
  box-shadow: none;
  border: 1px solid #ebeef5;
  background: #fffefb;
}
.editor :deep(.el-textarea__inner:focus) {
  border-color: #409eff;
}
.foot {
  display: flex;
  justify-content: space-between;
  margin-top: 10px;
  font-size: 12px;
  color: #c0c4cc;
}
.search {
  margin-bottom: 10px;
}
.history {
  max-height: 460px;
  overflow-y: auto;
}
.item {
  padding: 9px 10px;
  border-radius: 6px;
  cursor: pointer;
  border: 1px solid transparent;
}
.item:hover {
  background: #f5f7fa;
}
.item.active {
  background: #ecf5ff;
  border-color: #d9ecff;
}
.item-head {
  display: flex;
  align-items: center;
  gap: 8px;
}
.day {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}
.words {
  font-size: 11px;
  color: #c0c4cc;
  margin-left: auto;
}
.del {
  font-size: 13px;
  color: #c0c4cc;
}
.del:hover {
  color: #f56c6c;
}
.item-text {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pager {
  margin-top: 10px;
  justify-content: center;
}
.month-stat {
  font-size: 12px;
  color: #909399;
}
</style>
