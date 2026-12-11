package com.example.knowledgeflowai.service.impl;

import com.example.knowledgeflowai.entity.ChatConversation;
import com.example.knowledgeflowai.entity.ChatMessage;
import com.example.knowledgeflowai.mapper.ChatConversationMapper;
import com.example.knowledgeflowai.mapper.ChatMessageMapper;
import com.example.knowledgeflowai.service.ChatConversationService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ChatConversationServiceImpl implements ChatConversationService {

    private final ChatConversationMapper conversationMapper;
    private final ChatMessageMapper messageMapper;

    public ChatConversationServiceImpl(
            ChatConversationMapper conversationMapper,
            ChatMessageMapper messageMapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
    }

    /**
     * 创建新对话
     */
    @Override
    public ChatConversation createConversation(String title) {
        ChatConversation conversation = new ChatConversation();

        if (title == null || title.isBlank()) {
            conversation.setTitle("新建对话");
        } else {
            conversation.setTitle(title.trim());
        }

        conversationMapper.insert(conversation);

        return conversationMapper.findById(conversation.getId());
    }

    /**
     * 删除空对话
     */
    @Override
    public boolean deleteEmptyConversation(Long conversationId) {

        // 检查对话是否存在
        getConversation(conversationId);

        // 数据库只允许删除没有聊天消息的对话
        int rows = conversationMapper.deleteIfEmpty(conversationId);

        return rows > 0;
    }

    /**
     * 查询全部对话
     */
    @Override
    public List<ChatConversation> getAllConversations() {
        return conversationMapper.findAll();
    }

    /**
     * 查询指定对话
     */
    @Override
    public ChatConversation getConversation(Long conversationId) {
        ChatConversation conversation =
                conversationMapper.findById(conversationId);

        if (conversation == null) {
            throw new IllegalArgumentException("对话不存在");
        }

        return conversation;
    }

    /**
     * 查询指定对话的聊天记录
     */
    @Override
    public List<ChatMessage> getMessages(Long conversationId) {
        getConversation(conversationId);

        return messageMapper.findByConversationId(conversationId);
    }

    /**
     * 保存一条聊天消息
     */
    @Override
    public ChatMessage saveMessage(
            Long conversationId,
            String role,
            String content) {

        getConversation(conversationId);

        if (!"user".equals(role) && !"assistant".equals(role)) {
            throw new IllegalArgumentException("不支持的消息角色");
        }

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("消息内容不能为空");
        }

        ChatMessage message = new ChatMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);

        // 1. 先保存消息
        messageMapper.insert(message);

        // 2. 用户第一条消息作为对话标题
        String title = null;

        if ("user".equals(role)) {
            String trimmedContent = content.trim();

            if (trimmedContent.length() > 20) {
                title = trimmedContent.substring(0, 19) + "…";
            } else {
                title = trimmedContent;
            }
        }

        // 3. 更新对话标题和最后活跃时间
        conversationMapper.updateAfterMessage(
                conversationId,
                title
        );

        return message;
    }
}