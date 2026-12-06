<script setup>
import { ref, computed, onMounted } from 'vue';
import { getProfileApi, updateProfileApi, getCollegesApi, updatePasswordApi } from '@/api/study';
import { ElMessage } from 'element-plus';

const profile = ref({});
const colleges = ref([]);
const loading = ref(false);
const saving = ref(false);
const token = ref('');

const educations = [
  { label: '本科生', value: 1 },
  { label: '研究生', value: 2 },
  { label: '博士研究生', value: 3 }
];

const form = ref({ name: '', gender: 1, phone: '', job: 1, deptId: null, image: '' });

const pwdForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' });
const pwdSaving = ref(false);

// 头像地址失效时回退到首字母
const avatarError = ref(false);
const uploadError = ref(false);

const jobText = (v) => {
  const item = educations.find((e) => e.value === v);
  return item ? item.label : '-';
};

const avatarText = computed(() => (form.value.name || profile.value.username || '?').slice(0, 1));

const load = async () => {
  loading.value = true;
  try {
    const loginUser = JSON.parse(localStorage.getItem('loginUser') || '{}');
    token.value = loginUser.token || '';

    const [p, c] = await Promise.all([getProfileApi(), getCollegesApi()]);
    if (p.code === 200) {
      profile.value = p.data;
      form.value = {
        name: p.data.name || '',
        gender: p.data.gender || 1,
        phone: p.data.phone || '',
        job: p.data.job || 1,
        deptId: p.data.deptId || null,
        image: p.data.image || ''
      };
    } else {
      ElMessage.error(p.msg);
    }
    if (c.code === 200) {
      colleges.value = c.data || [];
    }
  } finally {
    loading.value = false;
  }
};

onMounted(load);

// 头像上传
const handleAvatarSuccess = (response) => {
  if (response && response.data) {
    form.value.image = response.data;
    ElMessage.success('头像已上传，记得保存');
  } else {
    ElMessage.error('上传失败');
  }
};

const beforeAvatarUpload = (rawFile) => {
  if (rawFile.type !== 'image/jpeg' && rawFile.type !== 'image/png') {
    ElMessage.error('只支持 JPG / PNG 图片');
    return false;
  }
  if (rawFile.size / 1024 / 1024 > 5) {
    ElMessage.error('图片不能超过 5MB');
    return false;
  }
  return true;
};

const save = async () => {
  const f = form.value;
  if (!f.name || f.name.trim().length < 2 || f.name.trim().length > 10) {
    ElMessage.warning('姓名长度需为 2-10 个字符');
    return;
  }
  if (!/^\d{11}$/.test(f.phone || '')) {
    ElMessage.warning('请输入 11 位手机号');
    return;
  }
  if (!f.deptId) {
    ElMessage.warning('请选择所属学院');
    return;
  }
  if (!f.job) {
    ElMessage.warning('请选择学历');
    return;
  }

  saving.value = true;
  try {
    const res = await updateProfileApi({
      name: f.name.trim(),
      gender: f.gender,
      phone: f.phone,
      job: f.job,
      deptId: f.deptId,
      image: f.image
    });
    if (res.code === 200) {
      ElMessage.success('信息已更新');
      const loginUser = JSON.parse(localStorage.getItem('loginUser') || '{}');
      loginUser.name = f.name.trim();
      localStorage.setItem('loginUser', JSON.stringify(loginUser));
      await load();
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    saving.value = false;
  }
};

const savePassword = async () => {
  const f = pwdForm.value;
  if (!f.oldPassword) {
    ElMessage.warning('请输入原密码');
    return;
  }
  if (!f.newPassword || f.newPassword.length < 6 || f.newPassword.length > 20) {
    ElMessage.warning('新密码长度需为 6-20 个字符');
    return;
  }
  if (f.newPassword !== f.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致');
    return;
  }
  pwdSaving.value = true;
  try {
    const res = await updatePasswordApi({ oldPassword: f.oldPassword, newPassword: f.newPassword });
    if (res.code === 200) {
      ElMessage.success('密码修改成功');
      pwdForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' };
    } else {
      ElMessage.error(res.msg);
    }
  } finally {
    pwdSaving.value = false;
  }
};
</script>

<template>
  <h1>个人中心</h1>

  <el-row :gutter="16" v-loading="loading">
    <!-- 基本信息 -->
    <el-col :span="9">
      <el-card class="card" shadow="never">
        <div class="profile-head">
          <img v-if="profile.image && !avatarError" :src="profile.image" class="avatar-img" @error="avatarError = true" />
          <div v-else class="avatar">{{ avatarText }}</div>
          <div class="meta">
            <div class="nick">{{ profile.name || '-' }}</div>
            <div class="sub">@{{ profile.username }}</div>
          </div>
        </div>

        <el-descriptions :column="1" class="info">
          <el-descriptions-item label="手机号">{{ profile.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ profile.gender === 1 ? '男' : (profile.gender === 2 ? '女' : '-') }}</el-descriptions-item>
          <el-descriptions-item label="学历">{{ jobText(profile.job) }}</el-descriptions-item>
          <el-descriptions-item label="所属学院">{{ profile.deptName || '未分配' }}</el-descriptions-item>
          <el-descriptions-item label="加入时间">{{ (profile.createTime || '').slice(0, 10) || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div class="stat-row">
          <div class="stat">
            <div class="num">{{ profile.totalTasks || 0 }}</div>
            <div class="label">累计任务</div>
          </div>
          <div class="stat">
            <div class="num">{{ profile.finishedTasks || 0 }}</div>
            <div class="label">已完成</div>
          </div>
          <div class="stat">
            <div class="num">{{ profile.checkinDays || 0 }}</div>
            <div class="label">打卡天数</div>
          </div>
        </div>
      </el-card>
    </el-col>

    <!-- 修改信息 + 修改密码 -->
    <el-col :span="15">
      <el-card class="card" shadow="never">
        <template #header><span class="card-title">修改信息</span></template>

        <el-form label-width="90px">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="用户名">
                <el-input :model-value="profile.username" disabled placeholder="登录账号不可修改" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="姓名" required>
                <el-input v-model="form.name" maxlength="10" show-word-limit placeholder="2-10 个字符" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="性别" required>
                <el-select v-model="form.gender" style="width: 100%">
                  <el-option label="男" :value="1" />
                  <el-option label="女" :value="2" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="手机号" required>
                <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="学历" required>
                <el-select v-model="form.job" style="width: 100%">
                  <el-option v-for="e in educations" :key="e.value" :label="e.label" :value="e.value" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="所属学院" required>
                <el-select v-model="form.deptId" placeholder="请选择学院" style="width: 100%">
                  <el-option v-for="d in colleges" :key="d.id" :label="d.name" :value="d.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="头像">
            <el-upload class="avatar-uploader" action="/api/upload" :headers="{ token }" :show-file-list="false"
              :on-success="handleAvatarSuccess" :before-upload="beforeAvatarUpload">
              <img v-if="form.image && !uploadError" :src="form.image" class="upload-img" @error="uploadError = true" />
              <el-icon v-else class="upload-icon"><Plus /></el-icon>
            </el-upload>
            <span class="upload-tip">支持 JPG / PNG，5MB 以内，保存后生效</span>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
            <el-button @click="load">重置</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card class="card" shadow="never">
        <template #header><span class="card-title">修改密码</span></template>
        <el-form label-width="90px">
          <el-form-item label="原密码">
            <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-20 个字符" />
          </el-form-item>
          <el-form-item label="确认密码">
            <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="pwdSaving" @click="savePassword">修改密码</el-button>
          </el-form-item>
        </el-form>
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
.profile-head {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-bottom: 16px;
  border-bottom: 1px dashed #ebeef5;
}
.avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #409eff, #67c23a);
  color: #fff;
  font-size: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.avatar-img {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  object-fit: cover;
}
.nick {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.sub {
  color: #909399;
  font-size: 13px;
  margin-top: 2px;
}
.info {
  margin-top: 14px;
}
.stat-row {
  display: flex;
  margin-top: 8px;
  padding-top: 14px;
  border-top: 1px dashed #ebeef5;
}
.stat-row .stat {
  flex: 1;
  text-align: center;
}
.stat-row .num {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}
.stat-row .label {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
.avatar-uploader :deep(.el-upload) {
  width: 78px;
  height: 78px;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  overflow: hidden;
}
.avatar-uploader :deep(.el-upload:hover) {
  border-color: #409eff;
}
.upload-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.upload-icon {
  font-size: 22px;
  color: #8c939d;
}
.upload-tip {
  margin-left: 12px;
  font-size: 12px;
  color: #c0c4cc;
}
</style>
