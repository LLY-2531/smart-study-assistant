package com.smartedcation.study.service.impl;

import com.smartedcation.study.ai.*;
import com.smartedcation.study.common.UserContext;
import com.smartedcation.study.dto.ChatAnswerVo;
import com.smartedcation.study.dto.ChatRequest;
import com.smartedcation.study.dto.TaskStats;
import com.smartedcation.study.exception.ApiException;
import com.smartedcation.study.mapper.*;
import com.smartedcation.study.pojo.AiChatMessage;
import com.smartedcation.study.pojo.AiChatSession;
import com.smartedcation.study.pojo.AiReport;
import com.smartedcation.study.pojo.StudyTask;
import com.smartedcation.study.service.AiChatService;
import com.smartedcation.study.service.CheckinService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * AI 答疑：把用户真实学习数据注入上下文，再交给大模型；无密钥时本地降级
 */
@Slf4j
@Service
public class AiChatServiceImpl implements AiChatService {

    /** 送进模型的历史消息条数（含本轮提问） */
    private static final int HISTORY_LIMIT = 10;

    @Autowired
    private AiChatSessionMapper sessionMapper;
    @Autowired
    private AiChatMessageMapper messageMapper;
    @Autowired
    private StudyTaskMapper studyTaskMapper;
    @Autowired
    private AiReportMapper aiReportMapper;
    @Autowired
    private CheckinService checkinService;
    @Autowired
    private LlmClient llmClient;
    @Autowired
    private LocalChatAgent localChatAgent;
    @Autowired
    private AiProperties aiProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatAnswerVo chat(ChatRequest request) {
        Long userId = UserContext.currentUserId();

        String question = request == null || request.getQuestion() == null ? "" : request.getQuestion().trim();
        if (question.length() < 2) {
            throw ApiException.badRequest("请先输入你的问题");
        }
        if (question.length() > 1000) {
            throw ApiException.badRequest("问题不能超过 1000 字");
        }

        // 1. 会话：为空则新建
        AiChatSession session;
        if (request.getSessionId() == null) {
            session = new AiChatSession();
            session.setUserId(userId);
            session.setTitle(clip(question, 30));
            sessionMapper.insert(session);
            log.info("新建答疑会话: userId={}, sessionId={}", userId, session.getId());
        } else {
            session = requireSession(request.getSessionId(), userId);
        }

        // 2. 存用户消息
        AiChatMessage userMessage = new AiChatMessage();
        userMessage.setSessionId(session.getId());
        userMessage.setUserId(userId);
        userMessage.setRole("user");
        userMessage.setContent(question);
        messageMapper.insert(userMessage);

        // 3. 组装上下文（今日任务 + 遗留任务 + 最近复盘/规划）
        ChatContext context = buildContext(userId);

        // 4. 最近若干轮对话 + 本轮提问
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", PromptBuilder.chatSystem(context.toPromptText())));

        List<AiChatMessage> history = messageMapper.recent(session.getId(), HISTORY_LIMIT);
        Collections.reverse(history); // 转成时间正序
        for (AiChatMessage m : history) {
            messages.add(Map.of("role", m.getRole(), "content", m.getContent()));
        }

        // 5. 调模型：默认只走大模型，失败直接提示，不再返回规则化答案
        String answer;
        String model;
        boolean fromAi;
        boolean suggestPlan;

        String aiText = llmClient.chatMessages(messages);
        if (aiText != null) {
            answer = aiText;
            model = aiProperties.getModel();
            fromAi = true;
            suggestPlan = looksLikePlanIntent(question);
            log.info("AI 答疑成功: userId={}, sessionId={}, 模型={}", userId, session.getId(), model);
        } else if (aiProperties.isFallbackEnabled()) {
            AiChatAnswer local = localChatAgent.answer(question, context);
            answer = local.getContent();
            model = aiProperties.getModel();
            fromAi = false;
            suggestPlan = local.isSuggestPlan();
            log.warn("答疑降级为规则生成: userId={}, sessionId={}", userId, session.getId());
        } else {
            log.warn("答疑失败（未开启降级）: userId={}, sessionId={}", userId, session.getId());
            throw ApiException.serverError("AI 服务暂时不可用，请稍后再试");
        }

        // 6. 存 AI 回复并更新会话活跃时间
        AiChatMessage assistantMessage = new AiChatMessage();
        assistantMessage.setSessionId(session.getId());
        assistantMessage.setUserId(userId);
        assistantMessage.setRole("assistant");
        assistantMessage.setContent(answer);
        assistantMessage.setModel(model);
        messageMapper.insert(assistantMessage);
        sessionMapper.touch(session.getId());

        ChatAnswerVo vo = new ChatAnswerVo();
        vo.setSessionId(session.getId());
        vo.setSessionTitle(session.getTitle());
        vo.setMessageId(assistantMessage.getId());
        vo.setAnswer(answer);
        vo.setModel(model);
        vo.setFromAi(fromAi);
        vo.setSuggestPlan(suggestPlan);
        return vo;
    }

    @Override
    public List<AiChatSession> sessions() {
        return sessionMapper.listByUser(UserContext.currentUserId());
    }

    @Override
    public List<AiChatMessage> messages(Long sessionId) {
        Long userId = UserContext.currentUserId();
        requireSession(sessionId, userId);
        return messageMapper.listBySession(sessionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSession(Long sessionId) {
        Long userId = UserContext.currentUserId();
        requireSession(sessionId, userId);
        messageMapper.deleteBySession(sessionId);
        sessionMapper.delete(sessionId, userId);
    }

    // ==================== 内部方法 ====================

    private AiChatSession requireSession(Long sessionId, Long userId) {
        if (sessionId == null) {
            throw ApiException.badRequest("会话ID不能为空");
        }
        AiChatSession session = sessionMapper.getById(sessionId);
        if (session == null) {
            throw ApiException.notFound("会话不存在");
        }
        if (!userId.equals(session.getUserId())) {
            throw ApiException.forbidden("无权访问该会话");
        }
        return session;
    }

    /**
     * 组装用户学习上下文
     */
    private ChatContext buildContext(Long userId) {
        LocalDate today = LocalDate.now();
        TaskStats stats = studyTaskMapper.statsByDate(userId, today);
        List<StudyTask> todayTasks = studyTaskMapper.listByDate(userId, today);

        // 待补任务：今天未完成的优先，再补昨天的；"补齐昨日遗留：X" 与昨天的 X 视为同一条，避免重复
        List<StudyTask> unfinished = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (StudyTask t : todayTasks) {
            if (t.getStatus() != null && t.getStatus() == 0) {
                unfinished.add(t);
                seen.add(dedupKey(t.getTitle()));
            }
        }
        for (StudyTask t : studyTaskMapper.listUnfinished(userId, today.minusDays(1))) {
            if (seen.add(dedupKey(t.getTitle()))) {
                unfinished.add(t);
            }
        }

        AiReport review = aiReportMapper.latest(userId, "review");
        AiReport plan = aiReportMapper.latest(userId, "plan");

        int total = stats == null || stats.getTotal() == null ? 0 : stats.getTotal();
        int finished = stats == null || stats.getFinished() == null ? 0 : stats.getFinished();
        // statsByDate 只查原始计数，完成率在这里算，避免上游拿到 null
        double rate = total == 0 ? 0.0 : Math.round(finished * 1000.0 / total) / 10.0;

        return ChatContext.builder()
                .today(today)
                .totalTasks(total)
                .finishedTasks(finished)
                .rate(rate)
                .planHours(stats == null || stats.getPlanHours() == null ? 0 : stats.getPlanHours().doubleValue())
                .streak(checkinService.streakDays(userId))
                .todayTasks(limit(todayTasks, 5))
                .unfinishedTasks(limit(unfinished, 6))
                .lastReview(review == null ? null : plain(review.getContent(), 400))
                .lastPlan(plan == null ? null : plain(plan.getContent(), 300))
                .build();
    }

    private List<StudyTask> limit(List<StudyTask> list, int max) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        return list.size() <= max ? list : list.subList(0, max);
    }

    /**
     * Markdown 压成纯文本，避免把大量表格塞进提示词
     */
    private String plain(String markdown, int max) {
        if (markdown == null || markdown.isBlank()) {
            return null;
        }
        String text = markdown.replaceAll("[#>*`|\\-]", " ").replaceAll("\\s+", " ").trim();
        return text.length() > max ? text.substring(0, max) + "…" : text;
    }

    private boolean looksLikePlanIntent(String question) {
        String q = question == null ? "" : question.toLowerCase();
        String[] keys = {"计划", "规划", "安排", "路线", "先学", "顺序", "怎么学", "学什么",
                "先做", "优先", "从哪", "哪个先", "先干"};
        for (String k : keys) {
            if (q.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private String clip(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() > max ? text.substring(0, max) : text;
    }

    /**
     * 去重键：把 AI 生成的"补齐昨日遗留：X"还原成 X，与昨天的原任务视为同一条
     */
    private String dedupKey(String title) {
        if (title == null) {
            return "";
        }
        return title.replace("补齐昨日遗留：", "").replace("补齐昨日遗留:", "").trim();
    }

    /**
     * 是否包含上下文指代（本地模式下无法处理）
     */
    private boolean containsAnaphora(String question) {
        String q = question == null ? "" : question;
        String[] keys = {"上面", "刚才", "之前说", "你说的", "第一步", "第二步", "那条", "上一条"};
        for (String k : keys) {
            if (q.contains(k)) {
                return true;
            }
        }
        return false;
    }
}
