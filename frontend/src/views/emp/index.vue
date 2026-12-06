<script setup>
import { ref, watch, onMounted } from 'vue';
import { queryPageApi, addApi, queryInfoApi, updateApi, deleteApi,
         updateExprStatusApi, deleteExprApi } from '@/api/emp';
import { queryAllApi as queryAllDeptApi } from '@/api/dept';
import { formatDateTime } from '@/utils/format';
import { ElMessage, ElMessageBox } from 'element-plus'

//token
const token = ref('');

//元数据
//学历列表数据
const educations = ref([{ name: '本科生', value: 1 }, { name: '研究生', value: 2 }, { name: '博士研究生', value: 3 }])
//性别列表数据
const genders = ref([{ name: '男', value: 1 }, { name: '女', value: 2 }])
//学院列表数据
const depts = ref([])


//搜索表单对象
const searchEmp = ref({name: '', gender: ''})

//watch侦听 ------------------------- 演示 ---------------------
/*// 1. 侦听一个响应式数据
const a = ref('');
watch(a, (newVal, oldVal) => {
  console.log(`变化后的值: ${newVal}, 变化前的值: ${oldVal}`);
})

// 2. 侦听一个对象(侦听对象的全部属性)
const user = ref({name: '', age: 10});
watch(user, (newVal, oldVal) => {
  console.log(newVal);
}, {deep: true}) //深度侦听

// 3. 侦听对象中的某一个属性
const user2 = ref({name: '', age: 10});
watch(() => user2.value.age, (newVal, oldVal) => {
  console.log(`变化后的值: ${newVal}, 变化前的值: ${oldVal}`);
}) */
//watch侦听 ------------------------- 演示 ---------------------

//侦听searchEmp的date属性（入职日期字段已删除，此处不再需要）

//钩子函数
onMounted(() => {
  search(); //查询学员列表数据
  queryAllDepts();//查询所有部门列表数据
  getToken(); //获取token
})

//获取token
const getToken = () => {
  const loginUser = JSON.parse(localStorage.getItem('loginUser'));
  if(loginUser && loginUser.token){
    token.value = loginUser.token;
  }
}

//查询所有部门数据
const queryAllDepts = async () => {
  const result = await queryAllDeptApi();
  if(result.code){
    depts.value = result.data;
  }
}

//查询学员列表
const search = async () => {
  const result = await queryPageApi(searchEmp.value.name, searchEmp.value.gender,
                         currentPage.value, pageSize.value);
  if(result.code){
    empList.value = result.data.rows;
    total.value = result.data.total;
  }
}

//清空
const clear = () => {
  searchEmp.value = {name: '', gender: ''};
  search();
}

//学员列表数据
const empList = ref([])

//分页
const currentPage = ref(1); //页码
const pageSize = ref(10); //每页展示记录数
const background = ref(true); //背景色
const total = ref(0); //总记录数

//每页展示记录数变化
const handleSizeChange = (val) => {
  search();
}
//页码变化时触发
const handleCurrentChange = (val) => {
  search();
}


//新增学员
const addEmp = () => {
  dialogVisible.value = true;
  dialogTitle.value = '新增学员';
  employee.value = {
    username: '',
    name: '',
    gender: '',
    phone: '',
    job: '',
    deptId: '',
    image: '',
    exprList: []
  }

  //重置表单的校验规则-提示信息
  if (empFormRef.value){
    empFormRef.value.resetFields();
  }
}

//新增/修改表单
const employee = ref({
  username: '',
  name: '',
  gender: '',
  phone: '',
  job: '',
  deptId: '',
  image: '',
  exprList: []
})

// 控制弹窗
const dialogVisible = ref(false)
const dialogTitle = ref('新增学员')

// 文件上传
// 图片上传成功后触发
const handleAvatarSuccess = (response) => {
  employee.value.image = response.data;
}
// 文件上传之前触发
const beforeAvatarUpload = (rawFile) => {
  if (rawFile.type !== 'image/jpeg' && rawFile.type !== 'image/png') {
    ElMessage.error('只支持上传图片')
    return false
  } else if (rawFile.size / 1024 / 1024 > 10) {
    ElMessage.error('只能上传10M以内图片')
    return false
  }
  return true
}

//添加学习任务
const addExprItem = () => {
  employee.value.exprList.push({taskName: '', status: 0, begin: '', end: '', exprDate: []});
}
//删除学习任务（未保存的行直接移除）
const delExprItem = (index) => {
  const expr = employee.value.exprList[index];
  if (expr && expr.id) {
    removeExpr(expr);
    return;
  }
  employee.value.exprList.splice(index,1);
}

//已学完 / 已放弃 / 删除：直接操作数据库中的这一行
const finishExpr = async (expr) => {
  const result = await updateExprStatusApi(expr.id, 1);
  if (result.code) {
    expr.status = 1;
    ElMessage.success('已标记为已学完');
  } else {
    ElMessage.error(result.msg);
  }
}

const abandonExpr = async (expr) => {
  const result = await updateExprStatusApi(expr.id, 2);
  if (result.code) {
    expr.status = 2;
    ElMessage.success('已标记为已放弃');
  } else {
    ElMessage.error(result.msg);
  }
}

const removeExpr = (expr) => {
  ElMessageBox.confirm(`确认删除学习任务「${expr.taskName}」吗？`, '提示', {
    confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    const result = await deleteExprApi(expr.id);
    if (result.code) {
      const index = employee.value.exprList.findIndex(e => e.id === expr.id);
      if (index > -1) {
        employee.value.exprList.splice(index, 1);
      }
      ElMessage.success('已删除');
    } else {
      ElMessage.error(result.msg);
    }
  }).catch(() => {});
}
//侦听-employee学员对象中的学习任务信息
watch(() => employee.value.exprList, (newVal, oldVal) => {
  if(employee.value.exprList && employee.value.exprList.length > 0){
    employee.value.exprList.forEach((expr) => {
      expr.begin = expr.exprDate[0];
      expr.end = expr.exprDate[1];
    })
  }
}, {deep: true}) //深度侦听


//保存员工
const save = async () => {
  //表单校验
  if(!empFormRef.value) return;
  empFormRef.value.validate(async (valid) => { //valid 表示是否校验通过: true 通过 / false  不通过
    if(valid){ //通过

      let result;
      if(employee.value.id){ //修改
        result = await updateApi(employee.value);
      }else { //新增
        result = await addApi(employee.value);
      }
      
      if(result.code) {//成功
        ElMessage.success('保存成功');
        dialogVisible.value = false;
        search();
      }else { //失败了
        ElMessage.error(result.msg);
      }
    }else { //不通过
      ElMessage.error('表单校验不通过');
    }
  })
}
//表单引用
const empFormRef = ref();

//表单校验规则
const rules = ref({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度应在2到20个字符之间', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 10, message: '姓名长度应在2到10个字符之间', trigger: 'blur' }
  ],
  gender: [
    { required: true, message: '请选择性别', trigger: 'change' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    /**
     * 正则表达式: / ..... / ;  ^ : 以...开始 ;  $ : 以 ... 结束
     * [3-9] : 范围 3-9 之间
     * \d : 数字, [0-9]
     * {9} : 量词
     */
    { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的手机号', trigger: 'blur' }
  ]
});


//编辑
const edit = async (id) => {
  const result = await queryInfoApi(id);
  if(result.code){
    dialogVisible.value = true;
    dialogTitle.value = '修改学员';
    employee.value = result.data;

    //对学习任务进行处理
    let exprList = employee.value.exprList;
    if(exprList && exprList.length > 0){
      exprList.forEach((expr) => {
        expr.exprDate = [expr.begin, expr.end];
      })
    }
  }
}

//删除员工
const deleteById = (id) => {
  //弹出确认框
  ElMessageBox.confirm('您确认删除该学员吗?','提示',
    { confirmButtonText: '确认',cancelButtonText: '取消',type: 'warning'}
  ).then(async () => { //确认
    const result = await deleteApi(id);
    if(result.code){
      ElMessage.success('删除成功');
      search();
    }else{
      ElMessage.error(result.msg);
    }
  }).catch(() => { //取消
    ElMessage.info('您已取消删除');
  })
}
//记录勾选的学员的id
const selectedIds = ref([]);
//复选框勾选发生变化时触发 - selection: 当前选中的记录 (数组)
const handleSelectionChange = (selection) => {
  selectedIds.value = selection.map( item => item.id);
}

//批量删除
const deleteByIds = () => {
  //弹出确认框
  ElMessageBox.confirm('您确认删除该学员吗?','提示',
    { confirmButtonText: '确认',cancelButtonText: '取消',type: 'warning'}
  ).then(async () => { //确认
    if(selectedIds.value && selectedIds.value.length > 0){
      const result = await deleteApi(selectedIds.value);
      if(result.code){
        ElMessage.success('删除成功');
        search();
      }else{
        ElMessage.error(result.msg);
      }
    }else {
      ElMessage.info('您没有选择任何要删除的数据');
    }
  }).catch(() => { //取消
    ElMessage.info('您已取消删除');
  })
}

</script>

<template>
  <h1>学员管理</h1>

  <!-- 搜索栏 -->
  <div class="container">
    <el-form :inline="true" :model="searchEmp" class="demo-form-inline">
      <el-form-item label="姓名">
        <el-input v-model="searchEmp.name" placeholder="请输入学员姓名" />
      </el-form-item>

      <el-form-item label="性别">
        <el-select v-model="searchEmp.gender" placeholder="请选择">
          <el-option label="男" value="1" />
          <el-option label="女" value="2" />
        </el-select>
      </el-form-item>

      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button type="info" @click="clear">清空</el-button>
      </el-form-item>
    </el-form>
  </div>
  
  <!-- 功能按钮 -->
  <div class="container">
    <el-button type="primary" @click="addEmp">+ 新增学员</el-button>
    <el-button type="danger" @click="deleteByIds">- 批量删除</el-button>
  </div>

  <!-- 数据展示表格 -->
  <div class="container">
    <el-table :data="empList" border style="width: 100%" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column prop="name" label="姓名" width="120" align="center"/>
      <el-table-column label="性别" width="120"  align="center">
        <template #default="scope">
          {{ scope.row.gender == 1 ? '男' : '女' }}
        </template>
      </el-table-column>
      <el-table-column label="头像" width="120"  align="center">
        <template #default="scope">
          <img :src="scope.row.image" height="30px">
        </template>
      </el-table-column>
      <el-table-column prop="deptName" label="所属学院" width="140"  align="center"/>
      <el-table-column prop="job" label="学历" width="120"  align="center">
        <template #default="scope">
          <span v-if="scope.row.job == 1">本科生</span>
          <span v-else-if="scope.row.job == 2">研究生</span>
          <span v-else-if="scope.row.job == 3">博士研究生</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="最后操作时间" width="200"  align="center">
        <template #default="scope">
          {{ formatDateTime(scope.row.updateTime) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center">
        <template #default="scope">
          <el-button type="primary" size="small" @click="edit(scope.row.id)"><el-icon><EditPen /></el-icon> 编辑</el-button>
          <el-button type="danger" size="small" @click="deleteById(scope.row.id)"><el-icon><Delete /></el-icon> 删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>

  <!-- 分页条 -->
  <div class="container">
    <el-pagination
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :page-sizes="[5, 10, 20, 30, 50, 75, 100]"
      :background="background"
      layout="total, sizes, prev, pager, next, jumper"
      :total="total"
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
    />
  </div>
  
  <!-- 新增学员/修改学员的对话框 -->
  <el-dialog v-model="dialogVisible" :title="dialogTitle">
    <el-form :model="employee" :rules="rules" ref="empFormRef" label-width="80px">
      <!-- 基本信息 -->
      <!-- 第一行 -->
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="employee.username" placeholder="请输入学员用户名，2-20个字"></el-input>
          </el-form-item>
        </el-col>
        
        <el-col :span="12">
          <el-form-item label="姓名" prop="name">
            <el-input v-model="employee.name" placeholder="请输入学员姓名，2-10个字"></el-input>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 第二行 -->
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="性别"  prop="gender">
            <el-select v-model="employee.gender" placeholder="请选择性别" style="width: 100%;">
              <el-option v-for="g in genders" :key="g.value" :label="g.name" :value="g.value"></el-option>
            </el-select>
          </el-form-item>
        </el-col>

        <el-col :span="12">
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="employee.phone" placeholder="请输入学员手机号"></el-input>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 第三行：学历 + 所属学院 -->
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="学历">
            <el-select v-model="employee.job" placeholder="请选择学历" style="width: 100%;">
              <el-option v-for="e in educations" :key="e.value" :label="e.name" :value="e.value"></el-option>
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="所属学院">
            <el-select v-model="employee.deptId" placeholder="请选择学院" style="width: 100%;">
              <el-option v-for="d in depts" :key="d.id" :label="d.name" :value="d.id"></el-option>
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <!-- 第五行 -->
      <el-row :gutter="20">
        <el-col :span="24">
          <el-form-item label="头像">
            <el-upload
              class="avatar-uploader"
              action="/api/upload"
              :headers="{'token': token}"
              :show-file-list="false"
              :on-success="handleAvatarSuccess"
              :before-upload="beforeAvatarUpload"
              >
              <img v-if="employee.image" :src="employee.image" class="avatar" />
              <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
            </el-upload>
          </el-form-item>
        </el-col>
      </el-row>
      

      <!-- 学习任务 -->
      <!-- 第六行 -->
      <el-row :gutter="10">
        <el-col :span="24">
          <el-form-item label="学习任务">
            <el-button type="success" size="small" @click="addExprItem">+ 添加学习任务</el-button>
          </el-form-item>
        </el-col>
      </el-row>
      
      <!-- 第七行 ... 学习任务 -->
      <el-row :gutter="3" v-for="(expr,index) in employee.exprList">
        <el-col :span="9">
          <el-form-item size="small" label="时间" label-width="80px">
            <el-date-picker type="daterange" v-model="expr.exprDate" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" format="YYYY-MM-DD" value-format="YYYY-MM-DD" ></el-date-picker>
          </el-form-item>
        </el-col>

        <el-col :span="6">
          <el-form-item size="small" label="任务" label-width="60px">
            <el-input placeholder="学习任务名称" v-model="expr.taskName"></el-input>
          </el-form-item>
        </el-col>

        <el-col :span="7">
          <el-form-item size="small" label="状态" label-width="60px">
            <div class="expr-status">
              <el-tag v-if="expr.status === 1" type="success" size="small" effect="plain">已学完</el-tag>
              <el-tag v-else-if="expr.status === 2" type="info" size="small" effect="plain">已放弃</el-tag>
              <el-tag v-else type="warning" size="small" effect="plain">学习中</el-tag>
              <template v-if="expr.id">
                <el-button v-if="expr.status !== 1" link type="success" size="small" @click="finishExpr(expr)">完成</el-button>
                <el-button v-if="expr.status !== 2" link type="warning" size="small" @click="abandonExpr(expr)">放弃</el-button>
              </template>
            </div>
          </el-form-item>
        </el-col>

        <el-col :span="2">
          <el-form-item size="small" label-width="0px">
            <el-button type="danger" size="small" @click="delExprItem(index)">删除</el-button>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    
    <!-- 底部按钮 -->
    <template #footer>
      <span class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </span>
    </template>
  </el-dialog>

</template>

<style scoped>
.container {
  margin: 10px 0px;
}

.avatar {
  height: 40px;
}
.avatar-uploader .avatar {
  width: 78px;
  height: 78px;
  display: block;
}
.avatar-uploader .el-upload {
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: var(--el-transition-duration-fast);
}

.avatar-uploader .el-upload:hover {
  border-color: var(--el-color-primary);
}

.el-icon.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 78px;
  height: 78px;
  text-align: center;
  border-radius: 10px;
  /* 添加灰色的虚线边框 */
  border: 1px dashed var(--el-border-color);
}
</style>