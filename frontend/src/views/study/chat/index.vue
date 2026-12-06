<script setup>
import { ref, onMounted, nextTick, h } from 'vue';
import MarkdownIt from 'markdown-it';
import { useRouter } from 'vue-router';
import {
  chatApi, getChatSessionsApi, getChatMessagesApi, deleteChatSessionApi,
  getAiStatusApi, testAiApi
} from '@/api/study';
import { ElMessage, ElMessageBox } from 'element-plus';

const router = useRouter();
const md = new MarkdownIt({ html: false, linkify: true, breaks: true });
const render = (text) => md.render(text || '');

const sessions = ref([]);
const currentSessionId = ref(null);
const messages = ref([]);
const input = ref('');
const sending = ref(false);
const loadingMessages = ref(false);
const scrollRef = ref(null);

const aiStatus = ref({ available: false, model: '' });
const testing = ref(false);

const examples = [
  '今天先做哪个任务比较好？',
  '我的学习进度怎么样？',
  'Vue3 响应式原理该怎么理解？',
  '帮我安排今晚 2 小时怎么学'
];

onMounted(() => {
  loadStatus();
  loadSessions();
});

const loadStatus = async () => {
  const res = await getAiStatusApi();
  if (res.code === 200) aiStatus.value = res.data;
};

const testConnection = async () => {
  testing.value = true;
  try {
    const res = await testAiApi();
    if (res.code !== 200) {
      ElMessage.error(res.msg);
      return;
    }
    const d = res.data;
    if (d.success) {
      ElMessage.success(`大模型连接正常（${d.model}，${d.costMs}ms）`);
    } else {
      // 用 VNode 渲染，避免把上游返回的文本当 HTML 解析
      ElMessageBox.alert(
        h('div', { style: 'line-height:1.9;font-size:13px;word-break:break-all' }, [
          h('div', [h('b', '模型：'), d.model || '-']),
          h('div', [h('b', 'HTTP：'), d.httpStatus ? String(d.httpStatus) : '未发出请求']),
          h('div', [h('b', '原因：'), d.message || '-'])
        ]),
        '连接失败',
        { confirmButtonText: '知道了' }
      );
    }
    loadStatus();
  } finally {
    testing.value = false;
  }
};

const loadSessions = async () => {
  const res = await getChatSessionsApi();
  if (res.code === 200) sessions.value = res.data;
};

const loadMessages = async (id) => {
  loadingMessages.value = true;
  try {
    const res = await getChatMessagesApi(id);
    if (res.code === 200) {
      currentSessionId.value = id;
      messages.value = res.data.map((m) => ({
        role: m.role,
        content: m.content,
        model: m.model
      }));
      scrollBottom();
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    loadingMessages.value = false;
  }
};

const newChat = () => {
  currentSessionId.value = null;
  messages.value = [];
  input.value = '';
};

const removeSession = (s) => {
  ElMessageBox.confirm(`确认删除会话「${s.title}」吗?`, '提示', {
    confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    const res = await deleteChatSessionApi(s.id);
    if (res.code === 200) {
      ElMessage.success('已删除');
      if (currentSessionId.value === s.id) newChat();
      loadSessions();
    } else {
      ElMessage.error(res.msg);
    }
  }).catch(() => {});
};

const send = async () => {
  const q = input.value.trim();
  if (!q) return;
  if (q.length < 2) {
    ElMessage.warning('问题太短了，多说一点');
    return;
  }

  messages.value.push({ role: 'user', content: q });
  input.value = '';
  sending.value = true;
  scrollBottom();

  try {
    const res = await chatApi({ sessionId: currentSessionId.value, question: q });
    if (res.code === 200) {
      currentSessionId.value = res.data.sessionId;
      messages.value.push({
        role: 'assistant',
        content: res.data.answer,
        model: res.data.model,
        fromAi: res.data.fromAi,
        suggestPlan: res.data.suggestPlan
      });
      loadSessions();
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    sending.value = false;
    scrollBottom();
  }
};

// Enter 发送，Shift + Enter 换行
const onKeydown = (e) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault();
    if (!sending.value) send();
  }
};

const useExample = (q) => {
  input.value = q;
};

const goPlan = () => router.push('/study/ai');

const scrollBottom = () => {
  nextTick(() => {
    if (scrollRef.value) scrollRef.value.scrollTop = scrollRef.value.scrollHeight;
  });
};
</script>

<template>
  <h1>AI 答疑</h1>

  <!-- 接入状态 -->
  <div class="status-bar">
    <div class="status-left">
      <el-tag :type="aiStatus.available ? 'success' : 'warning'" effect="dark" size="small">
        {{ aiStatus.available ? '大模型已接入' : '未接入' }}
      </el-tag>
      <span class="status-text">当前模型：{{ aiStatus.model || '-' }}</span>
    </div>
    <el-button size="small" :loading="testing" @click="testConnection">检测连接</el-button>
  </div>

  <div class="chat-body">
    <!-- 会话列表 -->
    <div class="session-panel">
      <el-button type="primary" plain class="new-btn" @click="newChat">
        <el-icon><Plus /></el-icon> 新建对话
      </el-button>
      <div class="session-list">
        <div v-if="!sessions.length" class="session-empty">暂无历史会话</div>
        <div v-for="s in sessions" :key="s.id" class="session-item"
          :class="{ active: s.id === currentSessionId }" @click="loadMessages(s.id)">
          <div class="session-main">
            <div class="session-title">{{ s.title }}</div>
            <div class="session-sub">{{ s.lastMessage || '' }}</div>
          </div>
          <el-icon class="session-del" @click.stop="removeSession(s)"><Delete /></el-icon>
        </div>
      </div>
    </div>

    <!-- 对话区 -->
    <div class="main-panel">
      <div class="messages" ref="scrollRef" v-loading="loadingMessages">
        <div v-if="!messages.length" class="welcome">
          <div class="welcome-title">有什么想问的？</div>
          <div class="welcome-sub">
            我会结合你今天的任务、完成率和最近的复盘来回答，不是通用聊天机器人。
          </div>
          <div class="examples">
            <div v-for="e in examples" :key="e" class="example" @click="useExample(e)">{{ e }}</div>
          </div>
        </div>

        <div v-for="(m, i) in messages" :key="i" class="msg" :class="m.role">
          <div class="avatar">{{ m.role === 'user' ? '我' : 'AI' }}</div>
          <div class="bubble">
            <div v-if="m.role === 'assistant'" class="markdown-body" v-html="render(m.content)"></div>
            <div v-else class="plain">{{ m.content }}</div>

            <div v-if="m.role === 'assistant' && m.suggestPlan" class="msg-actions">
              <el-button type="primary" size="small" plain @click="goPlan">去生成今日规划</el-button>
            </div>
          </div>
        </div>

        <div v-if="sending" class="msg assistant">
          <div class="avatar">AI</div>
          <div class="bubble thinking">
            <span class="dot"></span><span class="dot"></span><span class="dot"></span>
          </div>
        </div>
      </div>

      <div class="composer">
        <el-input v-model="input" type="textarea" :rows="2" resize="none" maxlength="1000"
          placeholder="问点什么…（Enter 发送，Shift + Enter 换行）" @keydown="onKeydown" />
        <el-button type="primary" :loading="sending" @click="send">发送</el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.status-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 14px;
  margin-bottom: 12px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafcff;
}
.status-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.status-text {
  font-size: 12px;
  color: #909399;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.chat-body {
  display: flex;
  gap: 12px;
  height: calc(100vh - 240px);
  min-height: 460px;
}
.session-panel {
  width: 236px;
  flex: 0 0 236px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  padding: 10px;
  background: #fff;
}
.new-btn {
  width: 100%;
  margin-bottom: 10px;
}
.session-list {
  flex: 1;
  overflow-y: auto;
}
.session-empty {
  color: #c0c4cc;
  font-size: 12px;
  text-align: center;
  margin-top: 20px;
}
.session-item {
  display: flex;
  align-items: center;
  padding: 9px 10px;
  border-radius: 6px;
  cursor: pointer;
  margin-bottom: 4px;
}
.session-item:hover {
  background: #f5f7fa;
}
.session-item.active {
  background: #ecf5ff;
}
.session-main {
  flex: 1;
  min-width: 0;
}
.session-title {
  font-size: 13px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.session-sub {
  font-size: 11px;
  color: #c0c4cc;
  margin-top: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.session-del {
  color: #c0c4cc;
  font-size: 14px;
}
.session-del:hover {
  color: #f56c6c;
}
.main-panel {
  flex: 1;
  min-width: 0;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  background: #fff;
}
.messages {
  flex: 1;
  overflow-y: auto;
  padding: 18px 20px;
}
.welcome {
  text-align: center;
  padding-top: 60px;
}
.welcome-title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}
.welcome-sub {
  color: #909399;
  font-size: 13px;
  margin-top: 8px;
}
.examples {
  margin-top: 22px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}
.example {
  padding: 8px 14px;
  border: 1px solid #dcdfe6;
  border-radius: 16px;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
}
.example:hover {
  border-color: #409eff;
  color: #409eff;
  background: #f4f8ff;
}
.msg {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;
}
.msg.user {
  flex-direction: row-reverse;
}
.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  flex: 0 0 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #fff;
  background: #409eff;
}
.msg.user .avatar {
  background: #67c23a;
}
.bubble {
  max-width: 76%;
  padding: 10px 14px;
  border-radius: 8px;
  background: #f5f7fa;
  font-size: 14px;
  line-height: 1.7;
  color: #303133;
}
.msg.user .bubble {
  background: #ecf5ff;
}
.plain {
  white-space: pre-wrap;
}
.msg-actions {
  margin-top: 10px;
}
.thinking {
  display: flex;
  gap: 5px;
  align-items: center;
  padding: 14px 16px;
}
.thinking .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c0c4cc;
  animation: blink 1.2s infinite;
}
.thinking .dot:nth-child(2) {
  animation-delay: 0.2s;
}
.thinking .dot:nth-child(3) {
  animation-delay: 0.4s;
}
@keyframes blink {
  0%, 100% { opacity: 0.3; }
  50% { opacity: 1; }
}
.composer {
  border-top: 1px solid #ebeef5;
  padding: 12px;
  display: flex;
  gap: 10px;
  align-items: flex-end;
}
.composer .el-button {
  height: 54px;
  width: 80px;
}

/* Markdown */
.markdown-body :deep(h2) {
  font-size: 16px;
  margin: 6px 0 10px;
}
.markdown-body :deep(h3) {
  font-size: 14px;
  margin: 12px 0 6px;
  color: #409eff;
}
.markdown-body :deep(p) {
  margin: 6px 0;
}
.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  padding-left: 20px;
  margin: 6px 0;
}
.markdown-body :deep(li) {
  margin: 3px 0;
}
.markdown-body :deep(code) {
  background: #eef2f7;
  padding: 1px 5px;
  border-radius: 3px;
  font-size: 12px;
}
.markdown-body :deep(blockquote) {
  margin: 10px 0 0;
  padding: 6px 10px;
  border-left: 3px solid #409eff;
  background: #f4f8ff;
  color: #606266;
}
</style>
