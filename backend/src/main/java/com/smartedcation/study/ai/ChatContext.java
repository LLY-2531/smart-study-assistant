package com.smartedcation.study.ai;

import com.smartedcation.study.pojo.StudyTask;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 答疑时注入给模型的用户学习上下文
 */
@Data
@Builder
public class ChatContext {

    private LocalDate today;
    private int totalTasks; //今日任务数
    private int finishedTasks; //今日已完成
    private double rate; //今日完成率
    private double planHours; //今日计划时长
    private int streak; //连续打卡天数
    private List<StudyTask> todayTasks; //今日任务（最多 5 条）
    private List<StudyTask> unfinishedTasks; //昨日遗留 + 今日未完成
    private String lastReview; //最近一次复盘摘要
    private String lastPlan; //最近一次规划摘要

    /**
     * 渲染成提示词里的文本上下文
     */
    public String toPromptText() {
        StringBuilder sb = new StringBuilder();
        sb.append("日期：").append(today).append("\n");
        sb.append("今日任务：共 ").append(totalTasks).append(" 项，已完成 ").append(finishedTasks)
                .append(" 项，完成率 ").append(rate).append("%，计划投入约 ").append(planHours).append(" 小时\n");
        sb.append("连续打卡：").append(streak).append(" 天\n");

        if (todayTasks != null && !todayTasks.isEmpty()) {
            sb.append("今日任务清单：\n");
            for (StudyTask t : todayTasks) {
                sb.append("- ").append(t.getTitle())
                        .append("｜").append(t.getCategory() == null ? "未分类" : t.getCategory())
                        .append("｜").append(t.getPlanHours() == null ? "-" : t.getPlanHours() + "h")
                        .append("｜").append(statusText(t.getStatus()))
                        .append("\n");
            }
        }
        if (unfinishedTasks != null && !unfinishedTasks.isEmpty()) {
            sb.append("待补/未完成任务：\n");
            for (StudyTask t : unfinishedTasks) {
                sb.append("- ").append(t.getTitle())
                        .append("（").append(t.getPlanHours() == null ? "-" : t.getPlanHours() + "h").append("）\n");
            }
        }
        if (lastReview != null && !lastReview.isBlank()) {
            sb.append("最近一次学习复盘摘要：").append(lastReview).append("\n");
        }
        if (lastPlan != null && !lastPlan.isBlank()) {
            sb.append("最近一次学习规划摘要：").append(lastPlan).append("\n");
        }
        return sb.toString();
    }

    private String statusText(Integer status) {
        if (status == null) return "未完成";
        return switch (status) {
            case 1 -> "已完成";
            case 2 -> "已放弃";
            default -> "未完成";
        };
    }
}
