package com.smartedcation.study.service;

import com.smartedcation.study.dto.ChatAnswerVo;
import com.smartedcation.study.dto.ChatRequest;
import com.smartedcation.study.pojo.AiChatMessage;
import com.smartedcation.study.pojo.AiChatSession;

import java.util.List;

/**
 * AI 答疑（多轮对话）
 */
public interface AiChatService {

    /** 提问，返回 AI 回答 */
    ChatAnswerVo chat(ChatRequest request);

    /** 我的会话列表 */
    List<AiChatSession> sessions();

    /** 某会话的历史消息 */
    List<AiChatMessage> messages(Long sessionId);

    /** 删除会话及其消息 */
    void deleteSession(Long sessionId);
}
