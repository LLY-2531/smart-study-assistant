import request from "@/utils/request";

// ==================== 学习任务 ====================

//条件分页查询
export const queryTaskPageApi = (params) => request.get('/tasks', { params });

//每日任务指标
export const getTaskStatsApi = (date) => request.get('/tasks/stats', { params: { date } });

//近 N 天完成趋势
export const getTrendApi = (days = 7) => request.get('/tasks/trend', { params: { days } });

//任务详情
export const getTaskApi = (id) => request.get(`/tasks/${id}`);

//新增任务
export const addTaskApi = (data) => request.post('/tasks', data);

//修改任务
export const updateTaskApi = (id, data) => request.put(`/tasks/${id}`, data);

//修改状态 0待完成 1已完成 2放弃
export const updateTaskStatusApi = (id, status) =>
  request.put(`/tasks/${id}/status`, null, { params: { status } });

//删除任务
export const deleteTaskApi = (id) => request.delete(`/tasks/${id}`);

//批量删除
export const batchDeleteTaskApi = (ids) => request.post('/tasks/batch-delete', ids);

// ==================== 每日打卡 ====================

export const checkinApi = (note) => request.post('/checkins', { note });
export const getCheckinStatusApi = () => request.get('/checkins/today');
export const getCheckinMonthApi = (month) => request.get('/checkins/month', { params: { month } });

// ==================== AI Agent ====================

//生成今日规划（autoSave=true 时自动落地为任务）
export const generatePlanApi = (data) => request.post('/ai/generate-plan', data);

//生成昨日复盘，date 可选（默认昨天）
export const generateReviewApi = (date) => request.post('/ai/generate-review', null, { params: { date } });

//历史报告
export const getReportHistoryApi = (params) => request.get('/ai/report/history', { params });

//报告详情
export const getReportApi = (id) => request.get(`/ai/report/${id}`);

//大模型接入状态（不返回密钥）
export const getAiStatusApi = () => request.get('/ai/status');

//连通性自测
export const testAiApi = () => request.post('/ai/test');

// ==================== AI 答疑（多轮对话） ====================

//提问，sessionId 为空表示新建会话
export const chatApi = (data) => request.post('/ai/chat', data);

//我的会话列表
export const getChatSessionsApi = () => request.get('/ai/chat/sessions');

//会话历史消息
export const getChatMessagesApi = (sessionId) => request.get(`/ai/chat/sessions/${sessionId}/messages`);

//删除会话
export const deleteChatSessionApi = (sessionId) => request.delete(`/ai/chat/sessions/${sessionId}`);

// ==================== 学习日记 ====================

//保存 / 更新当天日记（同一天重复提交为覆盖更新）
export const saveDiaryApi = (data) => request.post('/diaries', data);

//查某天日记
export const getDiaryByDateApi = (date) => request.get('/diaries/date', { params: { date } });

//某月写过日记的日期
export const getDiaryMonthApi = (month) => request.get('/diaries/month', { params: { month } });

//历史日记分页
export const getDiaryPageApi = (params) => request.get('/diaries', { params });

//删除日记
export const deleteDiaryApi = (id) => request.delete(`/diaries/${id}`);

// ==================== 个人中心 ====================

export const getProfileApi = () => request.get('/user/profile');
//修改信息（姓名/性别/手机号/学历/学院/头像）
export const updateProfileApi = (data) => request.put('/user/profile', data);
//学院下拉（个人中心用）
export const getCollegesApi = () => request.get('/user/colleges');
export const updatePasswordApi = (data) => request.put('/user/password', data);
