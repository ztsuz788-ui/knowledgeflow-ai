package com.example.knowledgeflowai.mapper;

import com.example.knowledgeflowai.entity.ChatMessage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMessageMapper {

    /**
     * 保存一条聊天消息
     */
    @Insert("""
        INSERT INTO chat_message (
            conversation_id,
            role,
            content
        )
        VALUES (
            #{conversationId},
            #{role},
            #{content}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ChatMessage message);

    /**
     * 查询指定对话的全部消息
     */
    @Select("""
        SELECT
            id,
            conversation_id,
            role,
            content,
            created_at
        FROM chat_message
        WHERE conversation_id = #{conversationId}
        ORDER BY id ASC
        """)
    List<ChatMessage> findByConversationId(Long conversationId);

    /**
     * 查询指定对话的消息数量
     */
    @Select("""
        SELECT COUNT(*)
        FROM chat_message
        WHERE conversation_id = #{conversationId}
        """)
    int countByConversationId(Long conversationId);
}