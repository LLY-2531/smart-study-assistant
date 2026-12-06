<script setup>
import { ref } from 'vue'
import { loginApi} from '@/api/login'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const loginForm = ref({username:'', password:''})
const router = useRouter();

// 登录
const login = async () => {
  const result = await loginApi(loginForm.value);
  if(result.code){ //成功
    //1. 提示信息
    ElMessage.success('登录成功');
    //2. 存储当前登录员工信息
    localStorage.setItem('loginUser',JSON.stringify(result.data));
    //3. 跳转页面 - 首页
    router.push('/index');
  }else { //失败
    ElMessage.error(result.msg);
  }
}

// 重置
const clear = () => {
  loginForm.value = {username:'', password:''};
}

// 去注册
const toRegister = () => {
  router.push('/register');
}
</script>

<template>
  <div id="container">
    <div class="login-form">
      <el-form label-width="80px">
        <p class="title">SE智能学习辅助系统</p>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="loginForm.username" placeholder="请输入用户名"></el-input>
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input type="password" v-model="loginForm.password" placeholder="请输入密码"></el-input>
        </el-form-item>

        <el-form-item>
          <el-button class="button" type="primary" @click="login">登 录</el-button>
          <el-button class="button" type="info" @click="clear">重 置</el-button>
        </el-form-item>

        <el-form-item label-width="0px">
          <div class="tip">
            还没有账号？
            <el-link type="primary" :underline="false" @click="toRegister">立即注册</el-link>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
#container {
  padding: 8% 10%;
  min-height: 100vh;
  box-sizing: border-box;
  background-image: url('../../assets/bg-gradient.jpg');
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
  background-attachment: fixed;
}

.login-form {
  position: relative;
  overflow: hidden;
  max-width: 400px;
  padding: 30px;
  margin: 0 auto;
  border: 2px solid transparent;
  border-radius: 14px;
  box-shadow: 0 24px 60px rgba(30, 14, 70, 0.45);
  background: linear-gradient(160deg, rgba(255, 255, 255, 0.97), rgba(248, 248, 255, 0.95)) padding-box,
    linear-gradient(135deg, #7c6cff 0%, #a06cff 35%, #f06ac1 70%, #6ec6ff 100%) border-box;
  backdrop-filter: blur(6px);
}

.login-form::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, #6a5cff 0%, #b45cff 32%, #ff6ac1 66%, #56c8ff 100%);
}

.title {
  font-size: 30px;
  font-family: '楷体';
  text-align: center;
  margin-bottom: 30px;
  font-weight: bold;
}

.button {
  margin-top: 30px;
  width: 120px;
}

.tip {
  width: 100%;
  text-align: center;
  font-size: 14px;
  color: #666;
}
</style>