package com.smartedcation.study.ai;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 本地降级答疑结果
 */
@Data
@AllArgsConstructor
public class AiChatAnswer {

    private String content;
    private boolean suggestPlan;
}
