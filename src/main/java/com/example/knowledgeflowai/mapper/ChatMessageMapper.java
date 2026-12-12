package com.example.knowledgeflowai.mapper;

import com.example.knowledgeflowai.entity.ChatMessage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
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
                #{message.conversationId},
                #{message.role},
                #{message.content}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "message.id")
    int insert(
            @Param("message") ChatMessage message
    );

    /**
     * 查询当前用户指定对话的全部消息
     *
     * 通过 chat_conversation.user_id 验证对话归属
     */
    @Select("""
            SELECT
                m.id,
                m.conversation_id AS conversationId,
                m.role,
                m.content,
                m.created_at AS createdAt
            FROM chat_message m
            INNER JOIN chat_conversation c
                ON m.conversation_id = c.id
            WHERE m.conversation_id = #{conversationId}
              AND c.user_id = #{userId}
            ORDER BY m.id ASC
            """)
    List<ChatMessage> findByConversationId(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId
    );

    /**
     * 查询当前用户指定对话的消息数量
     */
    @Select("""
            SELECT COUNT(*)
            FROM chat_message m
            INNER JOIN chat_conversation c
                ON m.conversation_id = c.id
            WHERE m.conversation_id = #{conversationId}
              AND c.user_id = #{userId}
            """)
    int countByConversationId(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId
    );
}