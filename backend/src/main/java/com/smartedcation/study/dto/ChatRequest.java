package com.smartedcation.study.dto;

import lombok.Data;

/**
 * 提问请求
 */
@Data
public class ChatRequest {

    /** 会话ID，为空表示新建会话 */
    private Long sessionId;

    /** 用户问题 */
    private String question;
}
