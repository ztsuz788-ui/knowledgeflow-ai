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
    public ChatConversation createConversation(String title, Long userId) {

        ChatConversation conversation = new ChatConversation();

        conversation.setUserId(userId);

        if (title == null || title.isBlank()) {
            conversation.setTitle("新建对话");
        } else {
            conversation.setTitle(title.trim());
        }

        conversationMapper.insert(conversation);

        return conversationMapper.findById(
                conversation.getId(),
                userId
        );
    }

    /**
     * 删除当前用户的空对话
     */
    @Override
    public boolean deleteEmptyConversation(Long conversationId, Long userId) {

        // 先验证对话是否属于当前用户
        getConversation(conversationId, userId);

        // 数据库只允许删除没有聊天消息的对话
        int rows = conversationMapper.deleteIfEmpty(
                conversationId,
                userId
        );

        return rows > 0;
    }

    /**
     * 查询当前用户的全部对话
     */
    @Override
    public List<ChatConversation> getAllConversations(Long userId) {
        return conversationMapper.findAll(userId);
    }

    /**
     * 查询当前用户指定对话
     */
    @Override
    public ChatConversation getConversation(
            Long conversationId,
            Long userId) {

        ChatConversation conversation = conversationMapper.findById(
                conversationId,
                userId
        );

        if (conversation == null) {
            throw new IllegalArgumentException("对话不存在");
        }

        return conversation;
    }

    /**
     * 查询当前用户指定对话的聊天记录
     */
    @Override
    public List<ChatMessage> getMessages(
            Long conversationId,
            Long userId) {

        getConversation(conversationId, userId);

        return messageMapper.findByConversationId(
                conversationId,
                userId
        );
    }

    /**
     * 保存一条聊天消息
     */
    @Override
    public ChatMessage saveMessage(
            Long conversationId,
            Long userId,
            String role,
            String content) {

        // 必须先验证对话归属
        getConversation(conversationId, userId);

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

        // 1. 保存消息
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
                userId,
                title
        );

        return message;
    }
}