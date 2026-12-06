package com.smartedcation.study.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.smartedcation.study.ai.*;
import com.smartedcation.study.common.UserContext;
import com.smartedcation.study.dto.*;
import com.smartedcation.study.exception.ApiException;
import com.smartedcation.study.mapper.AiReportMapper;
import com.smartedcation.study.mapper.StudyDiaryMapper;
import com.smartedcation.study.mapper.StudyTaskMapper;
import com.smartedcation.study.pojo.AiReport;
import com.smartedcation.study.pojo.StudyDiary;
import com.smartedcation.study.pojo.StudyTask;
import com.smartedcation.study.service.AiAgentService;
import com.smartedcation.study.service.StudyTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI Agent：业务数据 → 提示词 → 大模型 → 结果入库
 * 未配置密钥或调用失败时，自动降级为本地规则生成，保证链路完整可用
 */
@Slf4j
@Service
public class AiAgentServiceImpl implements AiAgentService {

    private static final Pattern JSON_BLOCK = Pattern.compile("(?is)```json\\s*(\\{.*?})\\s*```");

    @Autowired
    private StudyTaskMapper studyTaskMapper;
    @Autowired
    private StudyTaskService studyTaskService;
    @Autowired
    private StudyDiaryMapper studyDiaryMapper;
    @Autowired
    private AiReportMapper aiReportMapper;
    @Autowired
    private LlmClient llmClient;
    @Autowired
    private LocalStudyAgent localStudyAgent;
    @Autowired
    private AiProperties aiProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public AiGenerateVo generatePlan(PlanRequest request) {
        Long userId = UserContext.currentUserId();

        String requirement = request == null ? null : request.getRequirement();
        if (requirement == null || requirement.trim().length() < 5) {
            throw ApiException.badRequest("请先描述你的学习需求（至少 5 个字）");
        }
        requirement = requirement.trim();
        if (requirement.length() > 500) {
            throw ApiException.badRequest("需求描述不能超过 500 字");
        }

        LocalDate date = request.getDate() == null ? LocalDate.now() : request.getDate();
        if (date.isAfter(LocalDate.now().plusDays(7))) {
            throw ApiException.badRequest("最多只能为未来 7 天制定规划");
        }

        // 1. 组装业务上下文：昨日遗留任务 + 历史分类偏好 + 可用时长
        List<StudyTask> unfinished = studyTaskMapper.listUnfinished(userId, date.minusDays(1));
        List<Map<String, Object>> categoryStat = studyTaskMapper.categoryStat(userId, LocalDate.now().minusDays(30));
        double hours = localStudyAgent.availableHours(requirement);

        // 2. 调用大模型；不可用时本地降级
        AiGeneration generation;
        String aiText = llmClient.chat(PromptBuilder.PLAN_SYSTEM,
                PromptBuilder.planUser(requirement, date, unfinished, categoryStat, hours));
        if (aiText != null) {
            List<StudyTask> parsed = parsePlanTasks(aiText, date);
            generation = AiGeneration.byModel(stripJsonBlock(aiText), aiProperties.getModel(), parsed);
            log.info("AI 规划生成成功: userId={}, model={}, 解析任务{}条", userId, aiProperties.getModel(), parsed.size());
        } else if (aiProperties.isFallbackEnabled()) {
            generation = localStudyAgent.plan(requirement, date, unfinished, categoryStat);
            log.warn("规划降级为规则生成: userId={}", userId);
        } else {
            log.warn("规划生成失败（未开启降级）: userId={}", userId);
            throw ApiException.serverError("AI 服务暂时不可用，请稍后再试");
        }

        // 3. 报告入库（当天同类型覆盖，避免重复生成产生多条）
        AiReport report = saveReport(userId, "plan", date, generation.getContent(), requirement, generation.getModel());

        // 4. 可选：把规划落地成今日任务
        int saved = 0;
        if (Boolean.TRUE.equals(request.getAutoSave())
                && generation.getTasks() != null && !generation.getTasks().isEmpty()) {
            List<StudyTask> toSave = new ArrayList<>();
            for (StudyTask t : generation.getTasks()) {
                StudyTask copy = new StudyTask();
                copy.setUserId(userId);
                copy.setTaskDate(date);
                copy.setTitle(clip(t.getTitle(), 120));
                copy.setDescription(t.getDescription());
                copy.setCategory(clip(t.getCategory(), 30));
                copy.setPlanHours(t.getPlanHours());
                copy.setStatus(0);
                copy.setSource(1);
                toSave.add(copy);
            }
            studyTaskMapper.insertBatch(toSave);
            // 批量插入不回填 id，按当天任务重新查一遍再同步，避免遗漏
            studyTaskService.syncToExpr(studyTaskMapper.listByDate(userId, date));
            saved = toSave.size();
            log.info("AI 规划已导入任务: userId={}, {}条", userId, saved);
        }

        AiGenerateVo vo = new AiGenerateVo();
        vo.setReportId(report.getId());
        vo.setReportType("plan");
        vo.setReportDate(date.toString());
        vo.setContent(generation.getContent());
        vo.setModel(generation.getModel());
        vo.setFromAi(generation.isFromAi());
        vo.setTasks(generation.getTasks());
        vo.setSavedCount(saved);
        return vo;
    }

    @Override
    public AiGenerateVo generateReview(LocalDate requestDate) {
        Long userId = UserContext.currentUserId();

        LocalDate date = requestDate == null ? LocalDate.now().minusDays(1) : requestDate;
        if (date.isAfter(LocalDate.now())) {
            throw ApiException.badRequest("不能复盘未来的日期");
        }
        if (date.isBefore(LocalDate.now().minusDays(30))) {
            throw ApiException.badRequest("只能复盘最近 30 天的记录");
        }

        List<StudyTask> tasks = studyTaskMapper.listByDate(userId, date);
        TaskStats stats = studyTaskMapper.statsByDate(userId, date);
        stats = fillStats(stats);

        // 带上当天的学习日记，复盘才能说清"学到了什么"，而不只是"勾了几项"
        StudyDiary diary = studyDiaryMapper.getByDate(userId, date);
        String diaryText = (diary == null || diary.getContent() == null) ? null : clip(diary.getContent(), 1500);

        AiGeneration generation;
        String aiText = llmClient.chat(PromptBuilder.REVIEW_SYSTEM,
                PromptBuilder.reviewUser(date, tasks, stats, diaryText));
        if (aiText != null) {
            generation = AiGeneration.byModel(aiText, aiProperties.getModel(), null);
            log.info("AI 复盘生成成功: userId={}, date={}, 含日记={}", userId, date, diaryText != null);
        } else if (aiProperties.isFallbackEnabled()) {
            generation = localStudyAgent.review(date, tasks, stats, diaryText);
            log.warn("复盘降级为规则生成: userId={}, date={}", userId, date);
        } else {
            log.warn("复盘生成失败（未开启降级）: userId={}, date={}", userId, date);
            throw ApiException.serverError("AI 服务暂时不可用，请稍后再试");
        }

        AiReport report = saveReport(userId, "review", date, generation.getContent(), null, generation.getModel());

        AiGenerateVo vo = new AiGenerateVo();
        vo.setReportId(report.getId());
        vo.setReportType("review");
        vo.setReportDate(date.toString());
        vo.setContent(generation.getContent());
        vo.setModel(generation.getModel());
        vo.setFromAi(generation.isFromAi());
        vo.setSavedCount(0);
        return vo;
    }

    @Override
    public AiReportPage history(String type, int page, int pageSize) {
        Long userId = UserContext.currentUserId();
        int p = page < 1 ? 1 : page;
        int s = pageSize < 1 ? 10 : Math.min(pageSize, 50);

        PageHelper.startPage(p, s);
        List<AiReport> list = aiReportMapper.list(userId, type);
        Page<AiReport> pageInfo = (Page<AiReport>) list;
        return new AiReportPage(pageInfo.getTotal(), pageInfo.getResult());
    }

    @Override
    public AiReport detail(Long id) {
        Long userId = UserContext.currentUserId();
        AiReport report = aiReportMapper.getById(id);
        if (report == null) {
            throw ApiException.notFound("报告不存在");
        }
        if (!userId.equals(report.getUserId())) {
            throw ApiException.forbidden("无权访问该报告");
        }
        return report;
    }

    // ==================== 内部方法 ====================

    private AiReport saveReport(Long userId, String type, LocalDate date,
                                String content, String requirement, String model) {
        AiReport exist = aiReportMapper.findByDate(userId, type, date);
        AiReport report = new AiReport();
        report.setUserId(userId);
        report.setReportType(type);
        report.setContent(content);
        report.setReportDate(date);
        report.setRequirement(requirement);
        report.setModel(model);

        if (exist != null) {
            aiReportMapper.updateContent(exist.getId(), content, model, requirement);
            report.setId(exist.getId());
            report.setCreatedAt(LocalDateTime.now());
        } else {
            aiReportMapper.insert(report);
        }
        return report;
    }

    /**
     * 解析模型返回中的 json 代码块，转成任务列表
     */
    private List<StudyTask> parsePlanTasks(String text, LocalDate date) {
        List<StudyTask> tasks = new ArrayList<>();
        Matcher matcher = JSON_BLOCK.matcher(text);
        if (!matcher.find()) {
            log.warn("AI 返回内容中未找到任务 JSON 代码块");
            return tasks;
        }
        try {
            JsonNode root = objectMapper.readTree(matcher.group(1));
            JsonNode arr = root.get("tasks");
            if (arr == null || !arr.isArray()) {
                return tasks;
            }
            for (JsonNode node : arr) {
                String title = node.path("title").asText("").trim();
                if (title.isEmpty()) {
                    continue;
                }
                StudyTask task = new StudyTask();
                task.setTitle(clip(title, 120));
                task.setCategory(clip(node.path("category").asText(""), 30));
                double hours = node.path("planHours").asDouble(1.0);
                if (hours <= 0 || hours > 12) {
                    hours = 1.0;
                }
                task.setPlanHours(BigDecimal.valueOf(Math.round(hours * 2) / 2.0));
                task.setTaskDate(date);
                task.setStatus(0);
                task.setSource(1);

                String range = node.path("startTime").asText("").trim();
                String goal = node.path("goal").asText("").trim();
                StringBuilder desc = new StringBuilder();
                if (!range.isEmpty()) {
                    desc.append("建议时段：").append(range);
                }
                if (!goal.isEmpty()) {
                    if (desc.length() > 0) {
                        desc.append("\n");
                    }
                    desc.append("目标：").append(goal);
                }
                task.setDescription(desc.length() == 0 ? null : desc.toString());
                tasks.add(task);
            }
        } catch (Exception e) {
            log.warn("解析 AI 规划 JSON 失败: {}", e.getMessage());
        }
        return tasks;
    }

    private String stripJsonBlock(String text) {
        return JSON_BLOCK.matcher(text).replaceAll("").trim();
    }

    private TaskStats fillStats(TaskStats stats) {
        if (stats == null) {
            stats = new TaskStats();
        }
        int total = stats.getTotal() == null ? 0 : stats.getTotal();
        int finished = stats.getFinished() == null ? 0 : stats.getFinished();
        stats.setTotal(total);
        stats.setFinished(finished);
        stats.setPending(stats.getPending() == null ? 0 : stats.getPending());
        stats.setAbandoned(stats.getAbandoned() == null ? 0 : stats.getAbandoned());
        stats.setRate(total == 0 ? 0.0 : Math.round(finished * 1000.0 / total) / 10.0);
        if (stats.getPlanHours() == null) {
            stats.setPlanHours(BigDecimal.ZERO);
        }
        if (stats.getFinishedHours() == null) {
            stats.setFinishedHours(BigDecimal.ZERO);
        }
        return stats;
    }

    private String clip(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() > max ? text.substring(0, max) : text;
    }
}
