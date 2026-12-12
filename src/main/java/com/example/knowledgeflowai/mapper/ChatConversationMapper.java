package com.example.knowledgeflowai.mapper;

import com.example.knowledgeflowai.entity.ChatConversation;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ChatConversationMapper {

    /**
     * 创建一条新对话
     */
    @Insert("""
            INSERT INTO chat_conversation (title, user_id)
            VALUES (#{title}, #{userId})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ChatConversation conversation);

    /**
     * 根据 ID 和用户 ID 查询对话
     */
    @Select("""
            SELECT
                id,
                user_id AS userId,
                title,
                created_at AS createdAt,
                updated_at AS updatedAt
            FROM chat_conversation
            WHERE id = #{conversationId}
              AND user_id = #{userId}
            """)
    ChatConversation findById(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId
    );

    /**
     * 查询当前用户的全部对话
     */
    @Select("""
            SELECT
                id,
                user_id AS userId,
                title,
                created_at AS createdAt,
                updated_at AS updatedAt
            FROM chat_conversation
            WHERE user_id = #{userId}
            ORDER BY updated_at DESC, id DESC
            """)
    List<ChatConversation> findAll(@Param("userId") Long userId);

    /**
     * 更新对话时间，并在第一条用户消息到来时设置标题
     */
    @Update("""
            UPDATE chat_conversation
            SET
                title = CASE
                    WHEN CAST(#{title} AS VARCHAR) IS NOT NULL
                         AND (
                            SELECT COUNT(*)
                            FROM chat_message
                            WHERE conversation_id = #{conversationId}
                              AND role = 'user'
                         ) = 1
                    THEN CAST(#{title} AS VARCHAR)
                    ELSE title
                END,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{conversationId}
              AND user_id = #{userId}
            """)
    int updateAfterMessage(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId,
            @Param("title") String title
    );

    /**
     * 只删除当前用户没有任何聊天消息的对话
     */
    @Delete("""
            DELETE FROM chat_conversation c
            WHERE c.id = #{conversationId}
              AND c.user_id = #{userId}
              AND NOT EXISTS (
                  SELECT 1
                  FROM chat_message m
                  WHERE m.conversation_id = c.id
              )
            """)
    int deleteIfEmpty(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId
    );
}