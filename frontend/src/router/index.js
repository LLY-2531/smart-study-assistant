import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

import IndexView from '@/views/index/index.vue'
import DeptView from '@/views/dept/index.vue'
import EmpView from '@/views/emp/index.vue'
import LogView from '@/views/log/index.vue'
import EmpReportView from '@/views/report/emp/index.vue'
import LayoutView from '@/views/layout/index.vue'
import LoginView from '@/views/login/index.vue'
import RegisterView from '@/views/register/index.vue'
import StudyTaskView from '@/views/study/task/index.vue'
import StudyAiView from '@/views/study/ai/index.vue'
import StudyChatView from '@/views/study/chat/index.vue'
import StudyCheckinView from '@/views/study/checkin/index.vue'
import StudyDiaryView from '@/views/study/diary/index.vue'
import StudyProfileView from '@/views/study/profile/index.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
     path: '/', 
     name: '',
     component: LayoutView,
     redirect: '/index', //重定向
     children: [
      {path: 'index', name: 'index', component: IndexView},
      {path: 'study/ai', name: 'studyAi', component: StudyAiView},
      {path: 'study/chat', name: 'studyChat', component: StudyChatView},
      {path: 'study/task', name: 'studyTask', component: StudyTaskView},
      {path: 'study/checkin', name: 'studyCheckin', component: StudyCheckinView},
      {path: 'study/diary', name: 'studyDiary', component: StudyDiaryView},
      {path: 'study/profile', name: 'studyProfile', component: StudyProfileView},
      {path: 'dept', name: 'dept', component: DeptView},
      {path: 'emp', name: 'emp', component: EmpView},
      {path: 'log', name: 'log', component: LogView},
      {path: 'empReport', name: 'empReport', component: EmpReportView}
     ]
    },
    {path: '/login', name: 'login', component: LoginView},
    {path: '/register', name: 'register', component: RegisterView}
  ]
})

// 管理员专属页面：系统信息管理 / 数据统计管理
const ADMIN_ONLY = ['/dept', '/emp', '/log', '/empReport']

router.beforeEach((to) => {
  const loginUser = JSON.parse(localStorage.getItem('loginUser') || '{}')
  const isPublic = to.path === '/login' || to.path === '/register'

  // 未登录只能进登录/注册页
  if (!loginUser.token && !isPublic) {
    return '/login'
  }
  // 已登录不再回到登录页
  if (loginUser.token && isPublic) {
    return '/index'
  }
  // 普通用户访问管理员页面直接拦回首页
  if (ADMIN_ONLY.includes(to.path) && loginUser.role !== 'ADMIN') {
    ElMessage.warning('该功能仅管理员可访问')
    return '/index'
  }
  return true
})

export default router
