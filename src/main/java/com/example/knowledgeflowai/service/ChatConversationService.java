package com.example.knowledgeflowai.service;

import com.example.knowledgeflowai.entity.ChatConversation;
import com.example.knowledgeflowai.entity.ChatMessage;

import java.util.List;

public interface ChatConversationService {

    /**
     * 创建新对话
     */
    ChatConversation createConversation(String title, Long userId);

    /**
     * 查询当前用户的全部对话
     */
    List<ChatConversation> getAllConversations(Long userId);

    /**
     * 查询当前用户指定对话
     */
    ChatConversation getConversation(Long conversationId, Long userId);

    /**
     * 查询当前用户指定对话的聊天记录
     */
    List<ChatMessage> getMessages(Long conversationId, Long userId);

    /**
     * 保存一条聊天消息
     */
    ChatMessage saveMessage(
            Long conversationId,
            Long userId,
            String role,
            String content
    );

    /**
     * 删除当前用户的空对话
     */
    boolean deleteEmptyConversation(Long conversationId, Long userId);
}