package com.smartedcation.study.mapper;

import com.smartedcation.study.pojo.AiChatSession;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * AI 答疑会话
 */
@Mapper
public interface AiChatSessionMapper {

    @Options(useGeneratedKeys = true, keyProperty = "id")
    @Insert("insert into ai_chat_session(user_id, title, created_at, updated_at) values (#{userId}, #{title}, now(), now())")
    void insert(AiChatSession session);

    @Select("select * from ai_chat_session where id = #{id}")
    AiChatSession getById(Long id);

    /**
     * 会话列表：带消息条数与最后一条摘要
     */
    @Select("select s.*, " +
            "(select count(*) from ai_chat_message m where m.session_id = s.id) as messageCount, " +
            "(select left(m.content, 40) from ai_chat_message m where m.session_id = s.id order by m.id desc limit 1) as lastMessage " +
            "from ai_chat_session s where s.user_id = #{userId} order by s.updated_at desc limit 50")
    List<AiChatSession> listByUser(@Param("userId") Long userId);

    @Update("update ai_chat_session set updated_at = now() where id = #{id}")
    int touch(Long id);

    @Delete("delete from ai_chat_session where id = #{id} and user_id = #{userId}")
    int delete(@Param("id") Long id, @Param("userId") Long userId);
}
