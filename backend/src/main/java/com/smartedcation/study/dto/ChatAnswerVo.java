package com.smartedcation.study.dto;

import lombok.Data;

/**
 * 答疑返回
 */
@Data
public class ChatAnswerVo {

    private Long sessionId;
    private String sessionTitle;
    private Long messageId;
    private String answer; //Markdown
    private String model; //local / 模型名
    private Boolean fromAi;
    /** 是否建议用户去生成学习规划（前端展示快捷按钮） */
    private Boolean suggestPlan;
}
