package com.smartedcation.study.ai;

import com.smartedcation.study.pojo.StudyTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AI 生成结果（大模型或本地降级统一结构）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiGeneration {

    private String content; //Markdown 正文
    private String model; //local = 本地降级
    private boolean fromAi; //是否真实大模型生成
    private List<StudyTask> tasks; //结构化任务（复盘时为 null）

    public static AiGeneration local(String content, List<StudyTask> tasks) {
        return new AiGeneration(content, "local", false, tasks);
    }

    public static AiGeneration byModel(String content, String model, List<StudyTask> tasks) {
        return new AiGeneration(content, model, true, tasks);
    }
}
