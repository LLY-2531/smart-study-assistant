package com.smartedcation.study.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 答疑会话
 */
@Data
public class AiChatSession {

    private Long id;
    private Long userId;
    private String title;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /** 会话消息数（列表展示用，非表字段） */
    private Integer messageCount;
    /** 最后一条消息摘要（列表展示用，非表字段） */
    private String lastMessage;
}
