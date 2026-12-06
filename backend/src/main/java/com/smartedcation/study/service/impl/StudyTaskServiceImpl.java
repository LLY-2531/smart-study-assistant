package com.smartedcation.study.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.smartedcation.mapper.EmpExprMapper;
import com.smartedcation.pojo.EmpExpr;
import com.smartedcation.pojo.PageResult;
import com.smartedcation.study.common.UserContext;
import com.smartedcation.study.dto.CheckinStatus;
import com.smartedcation.study.dto.TaskQuery;
import com.smartedcation.study.dto.TaskStats;
import com.smartedcation.study.dto.TrendPoint;
import com.smartedcation.study.exception.ApiException;
import com.smartedcation.study.mapper.StudyTaskMapper;
import com.smartedcation.study.pojo.StudyTask;
import com.smartedcation.study.service.CheckinService;
import com.smartedcation.study.service.StudyTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class StudyTaskServiceImpl implements StudyTaskService {

    @Autowired
    private StudyTaskMapper studyTaskMapper;

    @Autowired
    private EmpExprMapper empExprMapper;

    @Autowired
    private CheckinService checkinService;

    @Override
    public PageResult<StudyTask> page(TaskQuery query) {
        Long userId = UserContext.currentUserId();
        int page = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? 10 : Math.min(query.getPageSize(), 100);

        PageHelper.startPage(page, pageSize);
        List<StudyTask> list = studyTaskMapper.list(query, userId);
        Page<StudyTask> p = (Page<StudyTask>) list;
        return new PageResult<>(p.getTotal(), p.getResult());
    }

    @Override
    public StudyTask getById(Long id) {
        Long userId = UserContext.currentUserId();
        StudyTask task = studyTaskMapper.getById(id);
        if (task == null) {
            throw ApiException.notFound("任务不存在");
        }
        if (!userId.equals(task.getUserId())) {
            throw ApiException.forbidden("无权访问该任务");
        }
        return task;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudyTask create(StudyTask task) {
        Long userId = UserContext.currentUserId();
        task.setUserId(userId);
        if (task.getStatus() == null) {
            task.setStatus(0);
        }
        if (task.getSource() == null) {
            task.setSource(0);
        }
        validate(task);
        studyTaskMapper.insert(task);
        // 同步到 emp_expr，学员管理里能看到这条学习任务
        syncToExpr(List.of(task));
        log.info("新增学习任务: userId={}, id={}, title={}", userId, task.getId(), task.getTitle());
        return task;
    }

    @Override
    public void update(StudyTask task) {
        Long userId = UserContext.currentUserId();
        if (task.getId() == null) {
            throw ApiException.badRequest("任务ID不能为空");
        }
        // 归属校验，防止越权修改他人任务
        StudyTask exist = studyTaskMapper.getById(task.getId());
        if (exist == null) {
            throw ApiException.notFound("任务不存在");
        }
        if (!userId.equals(exist.getUserId())) {
            throw ApiException.forbidden("无权修改该任务");
        }
        task.setUserId(userId);
        validate(task);
        studyTaskMapper.update(task);

        // 标题/日期/状态可能变了，同步一次
        StudyTask latest = studyTaskMapper.getById(task.getId());
        if (latest != null) {
            syncToExpr(List.of(latest));
        }
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Long userId = UserContext.currentUserId();
        if (status == null || (status != 0 && status != 1 && status != 2)) {
            throw ApiException.badRequest("状态值非法");
        }
        int rows = studyTaskMapper.updateStatus(id, userId, status);
        if (rows == 0) {
            StudyTask exist = studyTaskMapper.getById(id);
            if (exist == null) {
                throw ApiException.notFound("任务不存在");
            }
            throw ApiException.forbidden("无权操作该任务");
        }
        // 完成 / 放弃 / 改回待完成，同步到 emp_expr
        empExprMapper.updateStatusByTaskId(id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Long userId = UserContext.currentUserId();
        int rows = studyTaskMapper.deleteById(id, userId);
        if (rows == 0) {
            StudyTask exist = studyTaskMapper.getById(id);
            if (exist == null) {
                throw ApiException.notFound("任务不存在");
            }
            throw ApiException.forbidden("无权删除该任务");
        }
        // 任务删除，emp_expr 里对应的行一起删掉
        empExprMapper.deleteByTaskId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(List<Long> ids) {
        Long userId = UserContext.currentUserId();
        if (ids == null || ids.isEmpty()) {
            throw ApiException.badRequest("请选择要删除的任务");
        }
        int rows = studyTaskMapper.deleteBatch(ids, userId);
        if (rows > 0) {
            empExprMapper.deleteByTaskIds(ids);
        }
        log.info("批量删除任务: userId={}, 传入{}条, 实际删除{}条", userId, ids.size(), rows);
    }

    /**
     * 把学习任务同步到 emp_expr（学员管理里的「学习任务」）
     * 一天一条对应关系：task_id 关联，重复同步走更新
     */
    @Override
    public void syncToExpr(List<StudyTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        for (StudyTask t : tasks) {
            if (t == null || t.getId() == null || t.getUserId() == null) {
                continue;
            }
            LocalDate day = t.getTaskDate() == null ? LocalDate.now() : t.getTaskDate();

            EmpExpr expr = new EmpExpr();
            expr.setEmpId(t.getUserId().intValue());
            expr.setTaskId(t.getId());
            expr.setTaskName(t.getTitle());
            expr.setBegin(day);
            expr.setEnd(day);
            expr.setStatus(t.getStatus() == null ? 0 : t.getStatus());

            EmpExpr exist = empExprMapper.getByTaskId(t.getId());
            if (exist == null) {
                empExprMapper.insertOne(expr);
            } else {
                empExprMapper.updateByTaskId(expr);
            }
        }
    }

    @Override
    public TaskStats stats(LocalDate date) {
        Long userId = UserContext.currentUserId();
        LocalDate target = date == null ? LocalDate.now() : date;

        TaskStats stats = studyTaskMapper.statsByDate(userId, target);
        if (stats == null) {
            stats = new TaskStats();
        }
        int total = nvl(stats.getTotal());
        int finished = nvl(stats.getFinished());
        stats.setTotal(total);
        stats.setFinished(finished);
        stats.setPending(nvl(stats.getPending()));
        stats.setAbandoned(nvl(stats.getAbandoned()));
        stats.setRate(total == 0 ? 0.0 : Math.round(finished * 1000.0 / total) / 10.0);
        if (stats.getPlanHours() == null) {
            stats.setPlanHours(BigDecimal.ZERO);
        }
        if (stats.getFinishedHours() == null) {
            stats.setFinishedHours(BigDecimal.ZERO);
        }

        CheckinStatus checkin = checkinService.today();
        stats.setCheckedIn(checkin.getCheckedIn());
        stats.setStreak(checkin.getStreak());
        stats.setTotalCheckinDays(checkin.getTotalDays());
        return stats;
    }

    @Override
    public List<TrendPoint> trend(int days) {
        Long userId = UserContext.currentUserId();
        int n = days <= 0 ? 7 : Math.min(days, 30);
        LocalDate end = LocalDate.now();
        LocalDate begin = end.minusDays(n - 1L);

        List<TrendPoint> raw = studyTaskMapper.trend(userId, begin, end);
        Map<String, TrendPoint> map = new HashMap<>();
        for (TrendPoint p : raw) {
            int total = nvl(p.getTotal());
            int finished = nvl(p.getFinished());
            p.setTotal(total);
            p.setFinished(finished);
            p.setRate(total == 0 ? 0.0 : Math.round(finished * 1000.0 / total) / 10.0);
            map.put(p.getDate(), p);
        }

        // 补齐没有任务的日期，保证图表连续
        List<TrendPoint> result = new ArrayList<>();
        for (LocalDate d = begin; !d.isAfter(end); d = d.plusDays(1)) {
            String key = d.toString();
            TrendPoint p = map.get(key);
            if (p == null) {
                p = new TrendPoint(key, 0, 0, 0.0);
            }
            result.add(p);
        }
        return result;
    }

    private void validate(StudyTask task) {
        if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            throw ApiException.badRequest("任务名称不能为空");
        }
        task.setTitle(task.getTitle().trim());
        if (task.getTitle().length() > 120) {
            throw ApiException.badRequest("任务名称不能超过120个字符");
        }
        if (task.getTaskDate() == null) {
            throw ApiException.badRequest("请选择计划学习日期");
        }
        if (task.getPlanHours() != null) {
            double h = task.getPlanHours().doubleValue();
            if (h <= 0 || h > 24) {
                throw ApiException.badRequest("计划时长需在0-24小时之间");
            }
        }
        if (task.getCategory() != null && task.getCategory().length() > 30) {
            throw ApiException.badRequest("分类名称不能超过30个字符");
        }
        if (task.getStatus() != null && task.getStatus() != 0 && task.getStatus() != 1 && task.getStatus() != 2) {
            throw ApiException.badRequest("状态值非法");
        }
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }
}
