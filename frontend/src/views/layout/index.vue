<script setup>
import {ref, onMounted} from 'vue';
import {ElMessageBox, ElMessage} from 'element-plus';
import { useRouter } from 'vue-router';

//当前登录员工
const loginName = ref('');
const isAdmin = ref(false);
const router = useRouter();

//钩子函数
onMounted(() => {
  const loginUser = JSON.parse(localStorage.getItem('loginUser') || '{}');
  if(loginUser && loginUser.name){
    loginName.value = loginUser.name;
  }
  //只有管理员能看到班级学员管理、系统信息管理、数据统计管理
  isAdmin.value = loginUser.role === 'ADMIN';
})

//退出登录
const logout = () => {
  //弹出确认框
  ElMessageBox.confirm('您确认退出登录吗?','提示',
    { confirmButtonText: '确认',cancelButtonText: '取消',type: 'warning'}
  ).then(async () => { //确认
    ElMessage.success('退出成功');
    localStorage.removeItem('loginUser');
    //跳转页面-登录
    router.push('/login');
  }).catch(() => { //取消
    ElMessage.info('您已取消退出');
  })
}
</script>

<template>
  <div class="common-layout">
    <el-container>
      <!-- Header 区域 -->
      <el-header class="header">
        <span class="title">SE智能学习辅助系统</span>
        <span class="right_tool">
          <a href="javascript:;" @click="router.push('/study/profile')">
            <el-icon><User /></el-icon> 个人中心 &nbsp;&nbsp;&nbsp; |  &nbsp;&nbsp;&nbsp;
          </a>
          <a href="javascript:;" @click="logout">
            <el-icon><SwitchButton /></el-icon> 退出登录 【{{loginName}}】
          </a>
        </span>
      </el-header>
      
      <el-container>
        <!-- 左侧菜单 -->
        <el-aside width="200px" class="aside">
          <!-- 左侧菜单栏 -->
          <el-menu router :default-active="$route.path" :default-openeds="['/study']">
            <!-- 首页菜单 -->
            <el-menu-item index="/index">
              <el-icon><Promotion /></el-icon> 首页
            </el-menu-item>

            <!-- 学习助手 -->
            <el-sub-menu index="/study">
              <template #title>
                <el-icon><Reading /></el-icon> 学习助手
              </template>
              <el-menu-item index="/study/ai">
                <el-icon><MagicStick /></el-icon>AI 助手
              </el-menu-item>
              <el-menu-item index="/study/chat">
                <el-icon><ChatDotRound /></el-icon>AI 答疑
              </el-menu-item>
              <el-menu-item index="/study/task">
                <el-icon><List /></el-icon>任务管理
              </el-menu-item>
              <el-menu-item index="/study/checkin">
                <el-icon><Calendar /></el-icon>每日打卡
              </el-menu-item>
              <el-menu-item index="/study/diary">
                <el-icon><Notebook /></el-icon>学习日记
              </el-menu-item>
            </el-sub-menu>
            
            <!-- 系统信息管理（仅管理员） -->
            <el-sub-menu v-if="isAdmin" index="/system">
              <template #title>
                <el-icon><Tools /></el-icon>系统信息管理
              </template>
              <el-menu-item index="/dept">
                <el-icon><HelpFilled /></el-icon>学院管理
              </el-menu-item>
              <el-menu-item index="/emp">
                <el-icon><Avatar /></el-icon>学员管理
              </el-menu-item>
            </el-sub-menu>

            <!-- 数据统计管理（仅管理员） -->
            <el-sub-menu v-if="isAdmin" index="/report">
              <template #title>
                <el-icon><Histogram /></el-icon>数据统计管理
              </template>
              <el-menu-item index="/empReport">
                <el-icon><InfoFilled /></el-icon>学员信息统计
              </el-menu-item>
              <el-menu-item index="/log">
                <el-icon><Document /></el-icon>日志信息统计
              </el-menu-item>
            </el-sub-menu>
          </el-menu>
        </el-aside>
        
        <el-main>
          <router-view></router-view>
        </el-main>
      </el-container>
      
    </el-container>
  </div>
</template>

<style scoped>
.header {
  background-image: linear-gradient(to right, #00547d, #007fa4, #00aaa0, #00d072, #a8eb12);
}

.title {
  color: white;
  font-size: 40px;
  font-family: 楷体;
  line-height: 60px;
  font-weight: bolder;
}

.right_tool{
  float: right;
  line-height: 60px;
}

a {
  color: white;
  text-decoration: none;
}

.aside {
  width: 220px;
  border-right: 1px solid #ccc;
  height: 730px;
}
</style>
