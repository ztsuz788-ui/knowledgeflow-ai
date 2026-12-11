package com.example.knowledgeflowai.service;

import com.example.knowledgeflowai.entity.ChatConversation;
import com.example.knowledgeflowai.entity.ChatMessage;

import java.util.List;

public interface ChatConversationService {

    /**
     * 创建新对话
     */
    ChatConversation createConversation(String title);

    /**
     * 查询全部对话
     */
    List<ChatConversation> getAllConversations();

    /**
     * 查询指定对话
     */
    ChatConversation getConversation(Long conversationId);

    /**
     * 查询指定对话的聊天记录
     */
    List<ChatMessage> getMessages(Long conversationId);

    /**
     * 保存一条聊天消息
     */
    ChatMessage saveMessage(
            Long conversationId,
            String role,
            String content
    );

    /**
     * 删除空对话
     */
    boolean deleteEmptyConversation(Long conversationId);
}