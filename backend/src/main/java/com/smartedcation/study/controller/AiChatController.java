package com.smartedcation.study.controller;

import com.smartedcation.study.common.ApiResult;
import com.smartedcation.study.dto.ChatAnswerVo;
import com.smartedcation.study.dto.ChatRequest;
import com.smartedcation.study.pojo.AiChatMessage;
import com.smartedcation.study.pojo.AiChatSession;
import com.smartedcation.study.service.AiChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AI 答疑（多轮对话）
 */
@Slf4j
@RestController
@RequestMapping("/ai/chat")
public class AiChatController {

    @Autowired
    private AiChatService aiChatService;

    /**
     * 提问，sessionId 为空表示新建会话
     */
    @PostMapping
    public ApiResult<ChatAnswerVo> chat(@RequestBody ChatRequest request) {
        return ApiResult.ok(aiChatService.chat(request));
    }

    /**
     * 我的会话列表
     */
    @GetMapping("/sessions")
    public ApiResult<List<AiChatSession>> sessions() {
        return ApiResult.ok(aiChatService.sessions());
    }

    /**
     * 会话历史消息
     */
    @GetMapping("/sessions/{id}/messages")
    public ApiResult<List<AiChatMessage>> messages(@PathVariable Long id) {
        return ApiResult.ok(aiChatService.messages(id));
    }

    /**
     * 删除会话
     */
    @DeleteMapping("/sessions/{id}")
    public ApiResult<Void> delete(@PathVariable Long id) {
        aiChatService.deleteSession(id);
        return ApiResult.ok();
    }
}
