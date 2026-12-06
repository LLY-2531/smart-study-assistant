package com.smartedcation.study.ai;

import com.smartedcation.study.dto.TaskStats;
import com.smartedcation.study.pojo.StudyTask;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 本地降级生成器：没有配置大模型密钥 / 调用失败时使用，
 * 基于用户需求文本 + 历史任务数据，按规则生成规划与复盘，保证功能闭环可用。
 */
@Component
public class LocalStudyAgent {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    /** 各学习方向的默认任务模板 */
    private static final Map<String, String[][]> TEMPLATES = new LinkedHashMap<>();

    static {
        TEMPLATES.put("前端", new String[][]{
                {"梳理 Vue3 核心语法与响应式原理", "理解 ref/reactive、计算属性与侦听器的差异，写 2 个对比示例"},
                {"组件通信与状态管理实战", "完成父子传参、事件回传、跨组件共享三个小练习"},
                {"页面复刻练习", "挑选一个真实页面，独立完成布局与交互，输出 1 份复盘笔记"}
        });
        TEMPLATES.put("后端", new String[][]{
                {"梳理 Spring Boot 核心机制", "理解自动配置、依赖注入与常用注解，手写 2 个验证 demo"},
                {"接口开发与参数校验实战", "完成 1 组 REST 接口，补齐参数校验与统一返回"},
                {"MySQL 联表查询专项", "写 5 条多表查询 SQL，整理索引命中情况"}
        });
        TEMPLATES.put("算法", new String[][]{
                {"数组与链表专题", "完成 5 道题，先独立思考 15 分钟再看题解"},
                {"双指针 / 滑动窗口专题", "完成 4 道题，提炼可复用的代码模板"},
                {"错题重做", "重做昨天的 3 道错题，写出思路差异"}
        });
        TEMPLATES.put("英语", new String[][]{
                {"高频词汇 50 个", "背诵 + 例句跟读，标记 10 个易混词"},
                {"阅读理解 2 篇", "限时完成后精读长难句，整理 5 个句型"},
                {"听力精听 1 段", "逐句跟读并记录生词，复述大意"}
        });
        TEMPLATES.put("综合", new String[][]{
                {"整理知识框架", "把本次学习目标拆成知识清单，输出一张思维导图"},
                {"核心内容精读", "精读重点章节，做笔记并标注 3 个疑问"},
                {"动手练习", "完成 2 个可运行的小练习，验证理解是否到位"}
        });
    }

    private static final String[] ENCOURAGE = {
            "今天不用完美，能推进 60% 就已经超过大多数人了。",
            "把大目标拆成今天这几步，剩下的交给时间。",
            "先完成再完美，动起来比想清楚更重要。",
            "保持节奏，明天的复盘会感谢今天动手的自己。"
    };

    // ==================== 今日规划 ====================

    public AiGeneration plan(String requirement, LocalDate date,
                             List<StudyTask> unfinished, List<Map<String, Object>> categoryStat) {
        double hours = availableHours(requirement);
        String domain = detectDomain(requirement);
        List<StudyTask> tasks = buildTasks(domain, requirement, date, unfinished, hours);
        String content = renderPlan(requirement, date, domain, hours, tasks, unfinished, categoryStat);
        return AiGeneration.local(content, tasks);
    }

    private List<StudyTask> buildTasks(String domain, String requirement, LocalDate date,
                                       List<StudyTask> unfinished, double hours) {
        List<StudyTask> tasks = new ArrayList<>();
        double remaining = roundHalf(hours);

        // 1. 优先补齐昨日遗留任务（最多 1 条，且不超过总时长的 40%，避免挤占新内容）
        if (unfinished != null && !unfinished.isEmpty()) {
            StudyTask u = unfinished.get(0);
            double maxCarry = Math.max(0.5, Math.floor(hours * 0.4 * 2) / 2);
            double h = Math.max(0.5, Math.min(roundHalf(
                    u.getPlanHours() == null ? 1.0 : u.getPlanHours().doubleValue()), maxCarry));
            StudyTask t = newTask(date, "补齐昨日遗留：" + u.getTitle(),
                    u.getCategory() == null ? domain : u.getCategory(), h, 1);
            t.setDescription("原因：昨日未完成，今天优先补齐，避免任务滚雪球");
            tasks.add(t);
            remaining -= h;
        }

        // 2. 预留 0.5h 给当日复盘，剩余预算按方向生成 1-3 条主任务
        boolean needReview = remaining >= 1.0;
        double budget = Math.max(0, roundHalf(remaining - (needReview ? 0.5 : 0)));
        String[][] template = TEMPLATES.getOrDefault(domain, TEMPLATES.get("综合"));
        int mainCount = budget >= 2 ? 3 : (budget >= 1 ? 2 : (budget >= 0.5 ? 1 : 0));
        double each = mainCount == 0 ? 0 : Math.max(0.5, Math.floor(budget / mainCount * 2) / 2);
        for (int i = 0; i < mainCount; i++) {
            String[] tpl = template[i % template.length];
            // 最后一条吸收余数，保证总时长刚好等于可用时长
            double h = (i == mainCount - 1) ? Math.max(0.5, budget - each * (mainCount - 1)) : each;
            StudyTask t = newTask(date, tpl[0], domain, h, 1);
            t.setDescription("目标：" + tpl[1]);
            tasks.add(t);
        }

        // 3. 收尾：当日复盘（0.5h）
        if (needReview) {
            StudyTask review = newTask(date, "当日复盘：整理笔记 + 记录疑问", "复盘", 0.5, 1);
            review.setDescription("目标：回顾今日完成情况，写下 1 个收获和 1 个待解决问题，用于生成复盘报告");
            tasks.add(review);
        }

        // 按顺序分配建议时间段
        LocalTime cursor = startTime(hours);
        for (StudyTask t : tasks) {
            LocalTime start = cursor;
            cursor = cursor.plusMinutes((long) (t.getPlanHours().doubleValue() * 60));
            String range = start.format(TIME_FMT) + "-" + cursor.format(TIME_FMT);
            t.setDescription("建议时段：" + range + "\n" + (t.getDescription() == null ? "" : t.getDescription()));
        }
        return tasks;
    }

    private StudyTask newTask(LocalDate date, String title, String category, double hours, int source) {
        StudyTask t = new StudyTask();
        t.setTitle(title);
        t.setCategory(category);
        t.setPlanHours(BigDecimal.valueOf(roundHalf(hours)));
        t.setTaskDate(date);
        t.setStatus(0);
        t.setSource(source);
        return t;
    }

    private String renderPlan(String requirement, LocalDate date, String domain, double hours,
                              List<StudyTask> tasks, List<StudyTask> unfinished,
                              List<Map<String, Object>> categoryStat) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 今日学习规划 · ").append(date).append("\n\n");
        sb.append("**你的需求**：").append(requirement == null || requirement.isBlank() ? "（未填写，按历史偏好制定）" : requirement).append("\n\n");
        sb.append("**可用时长**：约 ").append(fmt(hours)).append(" 小时　|　**学习方向**：").append(domain);

        if (categoryStat != null && !categoryStat.isEmpty()) {
            sb.append("　|　**历史偏好**：");
            List<String> parts = new ArrayList<>();
            for (Map<String, Object> m : categoryStat) {
                parts.add(m.get("category") + " " + m.get("cnt") + " 次");
            }
            sb.append(String.join("、", parts));
        }
        sb.append("\n\n");

        sb.append("### 一、今日目标\n");
        sb.append("把「").append(shortGoal(requirement, domain)).append("」推进一小步，完成下列 ")
                .append(tasks.size()).append(" 项任务，累计投入约 ").append(fmt(hours)).append(" 小时。\n\n");

        sb.append("### 二、时间段安排\n\n");
        sb.append("| 时间段 | 任务 | 学习目标 | 时长 |\n|---|---|---|---|\n");
        for (StudyTask t : tasks) {
            String desc = t.getDescription() == null ? "" : t.getDescription();
            String range = "";
            String goal = desc;
            if (desc.startsWith("建议时段：")) {
                int idx = desc.indexOf('\n');
                range = idx > 0 ? desc.substring(5, idx) : desc.substring(5);
                goal = idx > 0 ? desc.substring(idx + 1) : "";
            } else if (desc.startsWith("目标：")) {
                goal = desc.substring(3);
            }
            if (goal.startsWith("目标：")) {
                goal = goal.substring(3);
            }
            goal = goal.replace("\n", " ").replace("|", "/");
            sb.append("| ").append(range).append(" | ").append(t.getTitle()).append(" | ")
                    .append(goal).append(" | ").append(t.getPlanHours()).append("h |\n");
        }
        sb.append("\n");

        sb.append("### 三、学习建议\n");
        int i = 1;
        if (unfinished != null && !unfinished.isEmpty()) {
            sb.append(i++).append(". 昨天有 ").append(unfinished.size())
                    .append(" 项任务未完成，已优先排进今天的前半段，先补再学新内容。\n");
        }
        if (hours >= 4) {
            sb.append(i++).append(". 总时长较长，建议每 90 分钟休息 10 分钟，后半程效率更容易保住。\n");
        }
        switch (domain) {
            case "前端", "后端" -> sb.append(i++).append(". 看完文档/视频立刻动手敲一遍，只看不写很容易\"以为会了\"。\n");
            case "算法" -> sb.append(i++).append(". 每题先独立思考 15 分钟再看题解，错题当天重做一次效果最好。\n");
            case "英语" -> sb.append(i++).append(". 单词用间隔重复，阅读严格限时，训练考场节奏。\n");
            default -> sb.append(i++).append(". 先搭框架再填细节，每完成一项就在任务列表里勾掉，正反馈能撑住节奏。\n");
        }
        sb.append(i).append(". 今天结束后到「AI 助手」生成一次复盘，形成\"规划 → 执行 → 复盘\"的闭环。\n\n");
        sb.append("> ").append(ENCOURAGE[Math.floorMod(date.getDayOfYear(), ENCOURAGE.length)]).append("\n");
        return sb.toString();
    }

    // ==================== 昨日复盘 ====================

    public AiGeneration review(LocalDate date, List<StudyTask> tasks, TaskStats stats, String diary) {
        String content = renderReview(date, tasks, stats, diary);
        return AiGeneration.local(content, null);
    }

    private String renderReview(LocalDate date, List<StudyTask> tasks, TaskStats stats, String diary) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 昨日学习复盘 · ").append(date).append("\n\n");

        // 1. 概况
        sb.append("### 昨日学习概况\n");
        if (stats.getTotal() == null || stats.getTotal() == 0) {
            sb.append("昨天没有安排学习任务，也没有执行记录。\n\n");
        } else {
            sb.append("共计划 ").append(stats.getTotal()).append(" 项任务，完成 ")
                    .append(stats.getFinished()).append(" 项，完成率 ")
                    .append(stats.getRate()).append("%")
                    .append("，投入约 ").append(stats.getFinishedHours() == null ? "0" : fmt(stats.getFinishedHours().doubleValue()))
                    .append(" 小时。\n\n");
            for (StudyTask t : tasks) {
                String flag = switch (t.getStatus() == null ? 0 : t.getStatus()) {
                    case 1 -> "✅";
                    case 2 -> "⛔";
                    default -> "⬜";
                };
                sb.append("- ").append(flag).append(" ").append(t.getTitle())
                        .append("（").append(t.getCategory() == null ? "未分类" : t.getCategory())
                        .append("，").append(t.getPlanHours() == null ? "-" : t.getPlanHours() + "h")
                        .append("）\n");
            }
            sb.append("\n");
        }

        // 1.1 当天日记摘录（用户自己写的收获与卡点）
        if (diary != null && !diary.isBlank()) {
            String snippet = diary.replaceAll("\\s+", " ").trim();
            if (snippet.length() > 100) {
                snippet = snippet.substring(0, 100) + "…";
            }
            sb.append("**当天日记**：").append(snippet).append("\n\n");
        }

        // 2. 存在问题
        sb.append("### 存在问题\n");
        double rate = stats.getRate() == null ? 0 : stats.getRate();
        int problems = 1;
        if (stats.getTotal() == null || stats.getTotal() == 0) {
            sb.append("1. 昨日完全没有任务记录，学习处于\"无计划\"状态，难以形成积累。\n");
        } else if (rate >= 80) {
            sb.append("1. 整体完成率较高（").append(rate).append("%），主要问题不在执行，而在于任务颗粒度还可以更细，便于评估掌握程度。\n");
        } else if (rate >= 50) {
            sb.append("1. 完成率 ").append(rate).append("% 处于中等水平，说明部分任务被拖延或时间预估偏乐观。\n");
            problems++;
            if (stats.getPending() != null && stats.getPending() > 0) {
                sb.append("2. 仍有 ").append(stats.getPending()).append(" 项任务未完成，容易滚动到第二天，形成任务积压。\n");
            }
        } else {
            sb.append("1. 完成率仅 ").append(rate).append("% ，要么任务量超过实际可用时间，要么执行时被打断较多。\n");
            problems++;
            sb.append("2. ").append(stats.getPending() == null ? 0 : stats.getPending())
                    .append(" 项任务未完成，继续按原计划推进会越来越难收尾。\n");
        }
        if (stats.getAbandoned() != null && stats.getAbandoned() > 0) {
            problems++;
            sb.append(problems).append(". 有 ").append(stats.getAbandoned())
                    .append(" 项任务被主动放弃，建议记录放弃原因，用于校准下次的任务拆解。\n");
        }
        sb.append("\n");

        // 3. 改进建议
        sb.append("### 改进建议\n");
        int idx = 1;
        if (stats.getTotal() == null || stats.getTotal() == 0) {
            idx++;
            sb.append("1. 到「AI 助手」输入你的学习目标，先生成一版今日规划，让任务有落点。\n");
            sb.append("2. 每天固定一个学习时段并打卡，先建立习惯，再谈强度。\n");
        } else if (rate < 50) {
            sb.append("1. 把明天任务压缩到 3 项以内，优先保证完成率，而不是任务数量。\n");
            sb.append("2. 给每项任务设一个明确结束条件（如\"写完 2 个练习\"），避免无限延长。\n");
            sb.append("3. 用「AI 助手 → 生成今日规划」把未完成任务重新排序，先补再学新内容。\n");
        } else if (rate < 80) {
            sb.append("1. 时间预估按\"实际耗时 × 1.3\"来排，把缓冲留出来。\n");
            sb.append("2. 未完成的任务先判断是\"没时间\"还是\"没理解\"，前者顺延，后者拆成更小的步骤。\n");
            sb.append("3. 今天优先完成昨日遗留项，避免任务滚雪球。\n");
        } else {
            sb.append("1. 在保持完成率的前提下，适当提高单任务难度，例如从\"看懂\"升级到\"能讲清楚 + 能写出示例\"。\n");
            sb.append("2. 把知识点做一次主动回忆测试，检验是否真的掌握。\n");
        }
        if (stats.getAbandoned() != null && stats.getAbandoned() > 0) {
            sb.append(idx + 2).append(". 放弃的任务不要直接丢掉，记一句放弃原因，下次规划会自动避开同类问题。\n");
        }
        sb.append("\n> ").append(rate >= 80 ? "完成率不错，保持这个节奏，可以开始加难度了。"
                : "先把明天的任务减到能完成的量，完成感比数量更重要。").append("\n");
        return sb.toString();
    }

    // ==================== 工具方法 ====================

    /**
     * 从需求文本中解析每天可用学习时长（小时），默认 3 小时
     */
    public double availableHours(String requirement) {
        if (requirement == null) return 3.0;
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:个)?\\s*(?:小时|h|H)").matcher(requirement);
        if (m.find()) {
            return clamp(Double.parseDouble(m.group(1)), 0.5, 8);
        }
        return 3.0;
    }

    private String detectDomain(String requirement) {
        String text = requirement == null ? "" : requirement.toLowerCase();
        if (text.matches(".*(vue|react|前端|css|html|javascript|element|js).*")) return "前端";
        if (text.matches(".*(java|spring|boot|mysql|redis|sql|后端|mybatis).*")) return "后端";
        if (text.matches(".*(算法|leetcode|刷题|数据结构).*")) return "算法";
        if (text.matches(".*(英语|单词|四级|六级|雅思|托福|考研英语).*")) return "英语";
        return "综合";
    }

    private String shortGoal(String requirement, String domain) {
        if (requirement == null || requirement.isBlank()) return "今天的学习计划";
        String s = requirement.trim().replaceAll("\\s+", " ");
        return s.length() > 40 ? s.substring(0, 40) + "…" : s;
    }

    private LocalTime startTime(double hours) {
        if (hours >= 5) return LocalTime.of(14, 0);
        if (hours >= 4) return LocalTime.of(18, 0);
        return LocalTime.of(19, 0);
    }

    private double roundHalf(double v) {
        return Math.round(v * 2) / 2.0;
    }

    private double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private String fmt(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
