package com.smartedcation.study.dto;

import com.smartedcation.study.pojo.StudyTask;
import lombok.Data;

import java.util.List;

/**
 * AI 生成结果（规划 / 复盘通用）
 */
@Data
public class AiGenerateVo {

    private Long reportId;
    private String reportType; //plan / review
    private String reportDate; //业务日期
    private String content; //Markdown 正文
    private String model; //local 表示本地降级生成
    private Boolean fromAi; //true=真实大模型，false=本地规则降级
    private List<StudyTask> tasks; //规划解析出的任务列表（复盘为空）
    private Integer savedCount; //已自动写入任务数
}
