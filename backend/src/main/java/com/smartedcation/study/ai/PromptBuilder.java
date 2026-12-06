package com.smartedcation.study.ai;

import com.smartedcation.study.dto.TaskStats;
import com.smartedcation.study.pojo.StudyTask;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Agent 提示词模板（对应说明文档中的模板1/模板2）
 */
public class PromptBuilder {

    public static final String REVIEW_SYSTEM =
            "你是大学生学习助理，严格基于下面给到的用户昨日学习任务数据生成学习汇报，禁止编造不存在任务。\n" +
            "如果用户当天写了学习日记，要结合日记内容评估他真实的收获与卡点，不要只罗列任务数字；任务状态与日记描述冲突时，以日记为准。\n" +
            "输出固定三个板块：【昨日学习概况】【存在问题】【改进建议】\n" +
            "要求语言简洁，贴合学生，客观评估完成情况。使用 Markdown 输出，不要输出与三个板块无关的内容。";

    public static final String PLAN_SYSTEM =
            "你是学习规划助手，参考下面信息为用户制定今天合理的学习计划。\n" +
            "优先安排昨天遗留未完成任务，任务量不能过载，分配合理。\n" +
            "输出格式：任务名称 + 建议时间段 + 学习目标。最后加一句简短鼓励。\n" +
            "严格用 Markdown 输出，并在最后附加一个 json 代码块描述结构化任务，不要输出其它代码块。";

    /**
     * 答疑（多轮对话）的系统提示词，会把用户真实学习数据拼进上下文
     */
    public static final String CHAT_SYSTEM_TEMPLATE =
            "你是「SE 学习助手」的学习教练，帮大学生答疑解惑、安排学习。\n" +
            "回答要求：\n" +
            "1. 先直接回答用户的问题，简洁务实，控制在 300 字以内；\n" +
            "2. 结合下面提供的用户真实学习数据给建议，禁止编造不存在的数据；\n" +
            "3. 涉及学习安排时给出可执行步骤（不超过 5 条），能拆到时间就拆到时间；\n" +
            "4. 不确定的内容直接说\"我不确定\"，不要硬答；\n" +
            "5. 用 Markdown 输出，不要客套话，不要重复用户的问题。\n\n" +
            "【用户学习数据】\n{{context}}";

    public static String chatSystem(String context) {
        return CHAT_SYSTEM_TEMPLATE.replace("{{context}}",
                (context == null || context.isBlank()) ? "（暂无学习数据）" : context);
    }

    /**
     * 昨日复盘的用户消息
     */
    public static String reviewUser(LocalDate date, List<StudyTask> taskList, TaskStats stats, String diary) {
        StringBuilder sb = new StringBuilder();
        sb.append("日期：").append(date).append("\n");
        sb.append("用户昨日任务数据：\n");
        if (taskList == null || taskList.isEmpty()) {
            sb.append("（昨日没有任何学习任务记录）\n");
        } else {
            for (StudyTask t : taskList) {
                sb.append("- ").append(t.getTitle())
                        .append("｜分类：").append(t.getCategory() == null ? "未分类" : t.getCategory())
                        .append("｜计划时长：").append(t.getPlanHours() == null ? "-" : t.getPlanHours() + "小时")
                        .append("｜状态：").append(statusText(t.getStatus()))
                        .append("\n");
            }
        }
        sb.append("任务统计：总数：").append(stats.getTotal())
                .append("，已完成：").append(stats.getFinished())
                .append("，完成率：").append(stats.getRate()).append("%");

        // 用户当天写的学习日记：让复盘有"学到什么"的依据，而不是只看任务勾选
        if (diary != null && !diary.isBlank()) {
            sb.append("\n\n用户当天写的学习日记：\n").append(diary);
            sb.append("\n（日记是用户自己的描述，请结合它判断真实收获与卡点，与任务状态冲突时以日记为准）");
        } else {
            sb.append("\n\n（用户当天没有写学习日记）");
        }
        return sb.toString();
    }

    /**
     * 今日规划的用户消息
     */
    public static String planUser(String requirement, LocalDate date,
                                  List<StudyTask> unfinished, List<Map<String, Object>> categoryStat,
                                  double availableHours) {
        StringBuilder sb = new StringBuilder();
        sb.append("用户本次学习需求：").append(requirement).append("\n");
        sb.append("需要规划的日期：").append(date).append("\n");
        sb.append("预计可用学习时长：").append(availableHours).append(" 小时\n");

        sb.append("昨日遗留未完成任务：\n");
        if (unfinished == null || unfinished.isEmpty()) {
            sb.append("（无）\n");
        } else {
            for (StudyTask t : unfinished) {
                sb.append("- ").append(t.getTitle())
                        .append("｜分类：").append(t.getCategory() == null ? "未分类" : t.getCategory())
                        .append("｜计划时长：").append(t.getPlanHours() == null ? "-" : t.getPlanHours() + "小时")
                        .append("\n");
            }
        }

        sb.append("用户平时常学习分类：");
        if (categoryStat == null || categoryStat.isEmpty()) {
            sb.append("暂无历史记录\n");
        } else {
            for (Map<String, Object> m : categoryStat) {
                sb.append(m.get("category")).append("(").append(m.get("cnt")).append("次) ");
            }
            sb.append("\n");
        }

        sb.append("\n输出要求：\n");
        sb.append("1. 先用 Markdown 输出规划，包含【今日目标】【时间段安排】【学习建议】三个板块；\n");
        sb.append("2. 任务数量 3-5 条，总时长不超过可用时长；\n");
        sb.append("3. 最后附一个 json 代码块，格式严格如下：\n");
        sb.append("```json\n");
        sb.append("{\"tasks\":[{\"title\":\"任务名称\",\"category\":\"前端\",\"planHours\":1.5,\"startTime\":\"19:00-20:30\",\"goal\":\"学习目标\"}]}\n");
        sb.append("```");
        return sb.toString();
    }

    private static String statusText(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 1 -> "已完成";
            case 2 -> "已放弃";
            default -> "未完成";
        };
    }
}
