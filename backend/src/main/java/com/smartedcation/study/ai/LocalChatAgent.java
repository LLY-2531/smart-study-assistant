package com.smartedcation.study.ai;

import com.smartedcation.study.pojo.StudyTask;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 本地降级答疑：未配置大模型密钥 / 调用失败时，按意图 + 用户真实学习数据生成回答，
 * 保证答疑功能可用；回答里会明确说明当前是本地模式。
 */
@Component
public class LocalChatAgent {

    public AiChatAnswer answer(String question, ChatContext ctx) {
        String q = question == null ? "" : question.toLowerCase();

        if (match(q, "计划", "规划", "安排", "路线", "先学", "顺序", "节奏", "怎么学", "学什么",
                "先做", "优先", "从哪", "哪个先", "先干")) {
            return planAdvice(ctx);
        }
        if (match(q, "完成率", "进度", "效率", "拖延", "落后", "状态", "怎么样")) {
            return progressAdvice(ctx);
        }
        if (match(q, "累", "焦虑", "坚持", "放弃", "没动力", "摆烂", "烦")) {
            return moodAdvice(ctx);
        }
        if (match(q, "怎么", "如何", "为什么", "不懂", "不会", "原理", "区别", "是什么", "报错")) {
            return methodAdvice(question, ctx);
        }
        return generalAdvice(ctx);
    }

    // ==================== 各类意图 ====================

    private AiChatAnswer planAdvice(ChatContext ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("按你今天的安排（共 ").append(ctx.getTotalTasks()).append(" 项，已完成 ")
                .append(ctx.getFinishedTasks()).append(" 项，计划约 ").append(ctx.getPlanHours()).append(" 小时），建议这样排：\n\n");

        List<StudyTask> todo = ctx.getUnfinishedTasks();
        if (todo == null || todo.isEmpty()) {
            sb.append("1. 今天没有待补任务，直接从最需要动手的那项开始；\n");
            sb.append("2. 每完成一项就勾掉，保持反馈节奏。\n");
        } else {
            int i = 1;
            for (StudyTask t : todo.subList(0, Math.min(4, todo.size()))) {
                sb.append(i++).append(". ").append(t.getTitle());
                if (t.getPlanHours() != null) {
                    sb.append("（约 ").append(t.getPlanHours()).append(" 小时）");
                }
                if (i == 2) {
                    sb.append(" —— 先把它清掉，避免继续往后滚");
                }
                sb.append("\n");
            }
        }

        sb.append("\n**执行建议**\n");
        sb.append("- 先做需要动脑的（写代码 / 刷题），把听课、整理笔记放到精力低谷期；\n");
        sb.append("- 每 45-50 分钟休息 10 分钟，别一口气排满；\n");
        sb.append("- 结束前留 5 分钟记一句\"今天卡在哪\"，明天复盘会更快。\n\n");
        sb.append("> 想要带时间段的完整计划，点下面的「生成今日规划」，会自动拆好任务并可直接导入。");
        return new AiChatAnswer(sb.toString(), true);
    }

    private AiChatAnswer progressAdvice(ChatContext ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("今天共 ").append(ctx.getTotalTasks()).append(" 项任务，完成 ").append(ctx.getFinishedTasks())
                .append(" 项，完成率 **").append(ctx.getRate()).append("%**，连续打卡 ").append(ctx.getStreak()).append(" 天。\n\n");

        if (ctx.getTotalTasks() == 0) {
            sb.append("今天还没有任务记录，先安排 2-3 项具体任务，才谈得上进度。\n");
        } else if (ctx.getRate() >= 80) {
            sb.append("完成率不错，执行没问题，可以把其中一项的难度提一档（比如从\"看完\"改成\"能讲出来\"）。\n");
        } else if (ctx.getRate() >= 50) {
            sb.append("进度中规中矩，主要风险是剩余任务继续顺延。\n");
        } else {
            sb.append("完成率偏低，通常是任务量超过实际可用时间，或者被切碎了。\n");
        }

        sb.append("\n**可以马上做的一件事**\n");
        sb.append("把今天剩下的任务砍到 1 项，选最容易启动的那项，先拿到一个完成感。\n");
        return new AiChatAnswer(sb.toString(), false);
    }

    private AiChatAnswer methodAdvice(String question, ChatContext ctx) {
        String domain = detectDomain(question);
        StringBuilder sb = new StringBuilder();
        sb.append("关于「").append(shorten(question, 30)).append("」，一个能落地的做法：\n\n");

        switch (domain) {
            case "前端" -> {
                sb.append("1. 先跑一个最小示例，把 API 的输入输出打印出来，别只看文档；\n");
                sb.append("2. 用最小改动验证假设：改一处 → 刷新看变化 → 记录结论；\n");
                sb.append("3. 卡住超过 20 分钟就去搜官方文档或示例仓库，别硬啃。\n");
            }
            case "后端" -> {
                sb.append("1. 先确认请求链路：前端参数 → Controller → Service → SQL，逐段打日志；\n");
                sb.append("2. 用 Postman/curl 直接打接口，排除前端干扰；\n");
                sb.append("3. 报错先看第一行 Caused by，通常根因在那。\n");
            }
            case "算法" -> {
                sb.append("1. 先写暴力解法，确保思路对；再考虑优化；\n");
                sb.append("2. 手写一遍样例推演，标出每一步状态变化；\n");
                sb.append("3. 做完写一句\"这类题的识别特征\"，比刷十道不复盘有用。\n");
            }
            case "英语" -> {
                sb.append("1. 单词用间隔重复（当天 / 次日 / 第 4 天 / 第 7 天）；\n");
                sb.append("2. 阅读限时做，做完再精读长难句，先快后细；\n");
                sb.append("3. 听力精听一段胜过泛听十段，跟读到能复述。\n");
            }
            default -> {
                sb.append("1. 把问题拆成\"我已经知道什么 / 卡在哪一步\"两句话写下来；\n");
                sb.append("2. 找一个最小可运行例子验证你的理解；\n");
                sb.append("3. 讲给不存在的人听一遍（费曼技巧），讲不通的地方就是缺口。\n");
            }
        }
        sb.append("\n如果能把具体的代码、报错或题目发给我，我可以给更针对性的建议。");
        return new AiChatAnswer(sb.toString(), false);
    }

    private AiChatAnswer moodAdvice(ChatContext ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("累是正常的，尤其在你已经连续打卡 ").append(ctx.getStreak()).append(" 天之后。\n\n");
        sb.append("**今天的止损方案**\n");
        sb.append("1. 把任务砍到 1 项，只做 25 分钟，做完就算赢；\n");
        sb.append("2. 别用\"今天全废了\"评价自己，用\"今天推进了 25 分钟\"；\n");
        sb.append("3. 明天再回到正常节奏，连续性比单日强度重要。\n\n");
        sb.append("> 学习是长跑，掉速不可怕，停下来才可怕。");
        return new AiChatAnswer(sb.toString(), false);
    }

    private AiChatAnswer generalAdvice(ChatContext ctx) {
        StringBuilder sb = new StringBuilder();

        if (ctx.getTotalTasks() > 0) {
            sb.append("你今天有 ").append(ctx.getTotalTasks()).append(" 项任务，完成 ")
                    .append(ctx.getFinishedTasks()).append(" 项，完成率 ").append(ctx.getRate()).append("%。\n\n");
        } else {
            sb.append("你今天还没有任务记录。\n\n");
        }

        sb.append("可以这样问我：\n");
        sb.append("- 「今天先做哪个」→ 我按遗留任务和时长给你排序\n");
        sb.append("- 「我进度怎么样」→ 汇总完成率和打卡情况\n");
        sb.append("- 「这个概念怎么理解」→ 给学习方法建议\n\n");
        sb.append("> 当前是本地模式（后端未配置大模型密钥），回答基于规则；配置密钥后会切换成真实大模型。");
        return new AiChatAnswer(sb.toString(), false);
    }

    // ==================== 工具 ====================

    private boolean match(String q, String... keywords) {
        for (String k : keywords) {
            if (q.contains(k)) return true;
        }
        return false;
    }

    private String detectDomain(String question) {
        String t = question == null ? "" : question.toLowerCase();
        if (t.matches(".*(vue|react|前端|css|html|js|javascript|组件).*")) return "前端";
        if (t.matches(".*(java|spring|mysql|sql|redis|后端|接口|mybatis).*")) return "后端";
        if (t.matches(".*(算法|leetcode|题|数组|链表|递归|动态规划).*")) return "算法";
        if (t.matches(".*(英语|单词|阅读|听力|四级|六级|雅思).*")) return "英语";
        return "通用";
    }

    private String shorten(String text, int max) {
        if (text == null) return "";
        String s = text.replaceAll("\\s+", " ").trim();
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
