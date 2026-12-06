package com.smartedcation.study.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 答疑消息
 */
@Data
public class AiChatMessage {

    private Long id;
    private Long sessionId;
    private Long userId;
    private String role; //user / assistant
    private String content; //Markdown
    private String model; //local 表示本地降级
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
