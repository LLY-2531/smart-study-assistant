package com.smartedcation.service;

/**
 * 学习任务明细（原工作经历）
 */
public interface EmpExprService {

    /** 更新学习任务状态：0学习中 1已学完 2已放弃 */
    void updateStatus(Integer id, Integer status);

    /** 删除学习任务（物理删除该行） */
    void delete(Integer id);
}
