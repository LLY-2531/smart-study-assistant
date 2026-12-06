package com.smartedcation.study.service;

import com.smartedcation.pojo.PageResult;
import com.smartedcation.study.dto.TaskQuery;
import com.smartedcation.study.dto.TaskStats;
import com.smartedcation.study.dto.TrendPoint;
import com.smartedcation.study.pojo.StudyTask;

import java.time.LocalDate;
import java.util.List;

/**
 * 学习任务服务
 */
public interface StudyTaskService {

    PageResult<StudyTask> page(TaskQuery query);

    StudyTask getById(Long id);

    StudyTask create(StudyTask task);

    void update(StudyTask task);

    void updateStatus(Long id, Integer status);

    void delete(Long id);

    void deleteBatch(List<Long> ids);

    /**
     * 同步学习任务到 emp_expr（学员管理里的「学习任务」明细）
     * 手动新增由 create 自动同步；AI 规划批量导入需显式调用
     */
    void syncToExpr(List<StudyTask> tasks);

    /** 每日任务指标 */
    TaskStats stats(LocalDate date);

    /** 近 N 天完成趋势 */
    List<TrendPoint> trend(int days);
}
