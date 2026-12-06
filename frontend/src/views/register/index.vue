<script setup>
import { ref } from 'vue'
import { registerApi } from '@/api/login'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()

//注册表单
const registerForm = ref({
  username: '',
  password: '',
  confirmPassword: '',
  name: '',
  gender: 1,
  phone: ''
})

const registerFormRef = ref()

//表单校验规则 (与后端校验保持一致)
const rules = ref({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度应在2到20个字符之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度应在6到20个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== registerForm.value.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 10, message: '姓名长度应在2到10个字之间', trigger: 'blur' }
  ],
  gender: [
    { required: true, message: '请选择性别', trigger: 'change' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的手机号', trigger: 'blur' }
  ]
})

//注册
const register = async () => {
  if (!registerFormRef.value) return
  registerFormRef.value.validate(async (valid) => {
    if (!valid) {
      ElMessage.error('表单校验不通过')
      return
    }
    const result = await registerApi({
      username: registerForm.value.username,
      password: registerForm.value.password,
      name: registerForm.value.name,
      gender: registerForm.value.gender,
      phone: registerForm.value.phone
    })
    if (result.code) { //注册成功
      ElMessage.success('注册成功, 请登录')
      router.push('/login')
    } else { //注册失败
      ElMessage.error(result.msg)
    }
  })
}

//重置
const clear = () => {
  if (registerFormRef.value) {
    registerFormRef.value.resetFields()
  }
  registerForm.value = {
    username: '',
    password: '',
    confirmPassword: '',
    name: '',
    gender: 1,
    phone: ''
  }
}

//返回登录
const toLogin = () => {
  router.push('/login')
}
</script>

<template>
  <div id="container">
    <div class="register-form">
      <el-form :model="registerForm" :rules="rules" ref="registerFormRef" label-width="90px">
        <p class="title">注册账号</p>

        <el-form-item label="用户名" prop="username">
          <el-input v-model="registerForm.username" placeholder="请输入用户名，2-20个字符" clearable></el-input>
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input type="password" v-model="registerForm.password" placeholder="请输入密码，6-20个字符" show-password></el-input>
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input type="password" v-model="registerForm.confirmPassword" placeholder="请再次输入密码" show-password></el-input>
        </el-form-item>

        <el-form-item label="姓名" prop="name">
          <el-input v-model="registerForm.name" placeholder="请输入真实姓名" clearable></el-input>
        </el-form-item>

        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="registerForm.gender">
            <el-radio :label="1">男</el-radio>
            <el-radio :label="2">女</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input v-model="registerForm.phone" placeholder="请输入手机号" maxlength="11" clearable></el-input>
        </el-form-item>

        <el-form-item>
          <el-button class="button" type="primary" @click="register">注 册</el-button>
          <el-button class="button" type="info" @click="clear">重 置</el-button>
        </el-form-item>

        <el-form-item label-width="0px">
          <div class="tip">
            已有账号？
            <el-link type="primary" :underline="false" @click="toLogin">返回登录</el-link>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
#container {
  padding: 5% 10%;
  min-height: 100vh;
  box-sizing: border-box;
  background-image: url('../../assets/bg-gradient.jpg');
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
  background-attachment: fixed;
}

.register-form {
  position: relative;
  overflow: hidden;
  max-width: 460px;
  padding: 30px 40px 10px 30px;
  margin: 0 auto;
  border: 2px solid transparent;
  border-radius: 14px;
  box-shadow: 0 24px 60px rgba(30, 14, 70, 0.45);
  background: linear-gradient(160deg, rgba(255, 255, 255, 0.97), rgba(248, 248, 255, 0.95)) padding-box,
    linear-gradient(135deg, #7c6cff 0%, #a06cff 35%, #f06ac1 70%, #6ec6ff 100%) border-box;
  backdrop-filter: blur(6px);
}

.register-form::before {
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
  margin-top: 10px;
  width: 120px;
}

.tip {
  width: 100%;
  text-align: center;
  font-size: 14px;
  color: #666;
}
</style>
