package com.smartedcation.study.mapper;

import com.smartedcation.study.pojo.AiChatMessage;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * AI 答疑消息
 */
@Mapper
public interface AiChatMessageMapper {

    @Options(useGeneratedKeys = true, keyProperty = "id")
    @Insert("insert into ai_chat_message(session_id, user_id, role, content, model, created_at) " +
            "values (#{sessionId}, #{userId}, #{role}, #{content}, #{model}, now())")
    void insert(AiChatMessage message);

    @Select("select * from ai_chat_message where session_id = #{sessionId} order by id asc")
    List<AiChatMessage> listBySession(Long sessionId);

    /**
     * 最近 N 条消息（倒序，调用方按需反转作为上下文）
     */
    @Select("select * from ai_chat_message where session_id = #{sessionId} order by id desc limit #{limit}")
    List<AiChatMessage> recent(@Param("sessionId") Long sessionId, @Param("limit") Integer limit);

    @Delete("delete from ai_chat_message where session_id = #{sessionId}")
    int deleteBySession(Long sessionId);
}
