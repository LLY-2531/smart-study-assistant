import request from "@/utils/request";

//查询学员列表数据（入职日期字段已删除，不再传 begin/end）
export const queryPageApi = (name,gender,page,pageSize) => 
  request.get(`/emps?name=${name || ''}&gender=${gender || ''}&page=${page}&pageSize=${pageSize}`)

//新增
export const addApi = (emp) =>  request.post('/emps', emp);

//根据ID查询
export const queryInfoApi = (id) =>  request.get(`/emps/${id}`);

//修改
export const updateApi = (emp) =>  request.put('/emps', emp);

//删除
export const deleteApi = (ids) =>  request.delete(`/emps?ids=${ids}`);

//查询全部学员(用于班级管理的班主任下拉)
export const queryAllApi = () => request.get('/emps/list');

//更新学习任务状态：0学习中 1已学完 2已放弃
export const updateExprStatusApi = (id, status) => request.put(`/empExprs/${id}/status?status=${status}`);

//删除学习任务（物理删除该行）
export const deleteExprApi = (id) => request.delete(`/empExprs/${id}`);

