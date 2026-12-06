package com.smartedcation.study.controller;

import com.smartedcation.pojo.PageResult;
import com.smartedcation.study.common.ApiResult;
import com.smartedcation.study.dto.TaskQuery;
import com.smartedcation.study.dto.TaskStats;
import com.smartedcation.study.dto.TrendPoint;
import com.smartedcation.study.pojo.StudyTask;
import com.smartedcation.study.service.StudyTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 学习任务（所有接口均从 token 解析 userId，只操作自己的数据）
 */
@Slf4j
@RestController
@RequestMapping("/tasks")
public class StudyTaskController {

    @Autowired
    private StudyTaskService studyTaskService;

    /**
     * 条件分页查询
     */
    @GetMapping
    public ApiResult<PageResult<StudyTask>> page(TaskQuery query) {
        return ApiResult.ok(studyTaskService.page(query));
    }

    /**
     * 每日任务指标：总数/已完成/完成率/计划时长/打卡状态
     */
    @GetMapping("/stats")
    public ApiResult<TaskStats> stats(@RequestParam(required = false)
                                      @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        return ApiResult.ok(studyTaskService.stats(date));
    }

    /**
     * 近 N 天完成趋势
     */
    @GetMapping("/trend")
    public ApiResult<List<TrendPoint>> trend(@RequestParam(defaultValue = "7") Integer days) {
        return ApiResult.ok(studyTaskService.trend(days));
    }

    @GetMapping("/{id}")
    public ApiResult<StudyTask> getById(@PathVariable Long id) {
        return ApiResult.ok(studyTaskService.getById(id));
    }

    @PostMapping
    public ApiResult<StudyTask> create(@RequestBody StudyTask task) {
        return ApiResult.ok(studyTaskService.create(task));
    }

    @PutMapping("/{id}")
    public ApiResult<Void> update(@PathVariable Long id, @RequestBody StudyTask task) {
        task.setId(id);
        studyTaskService.update(task);
        return ApiResult.ok();
    }

    /**
     * 更新状态：0 待完成 / 1 已完成 / 2 放弃
     */
    @PutMapping("/{id}/status")
    public ApiResult<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        studyTaskService.updateStatus(id, status);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(@PathVariable Long id) {
        studyTaskService.delete(id);
        return ApiResult.ok();
    }

    /**
     * 批量删除（用 POST 承载 body，避免部分客户端不支持 DELETE 带 body）
     */
    @PostMapping("/batch-delete")
    public ApiResult<Void> deleteBatch(@RequestBody List<Long> ids) {
        studyTaskService.deleteBatch(ids);
        return ApiResult.ok();
    }
}
