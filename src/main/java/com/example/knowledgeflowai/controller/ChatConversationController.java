package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.entity.ChatConversation;
import com.example.knowledgeflowai.entity.ChatMessage;
import com.example.knowledgeflowai.security.CurrentUser;
import com.example.knowledgeflowai.service.ChatConversationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ChatConversationController {

    private final ChatConversationService conversationService;

    public ChatConversationController(
            ChatConversationService conversationService) {
        this.conversationService = conversationService;
    }

    /**
     * 创建新对话
     */
    @PostMapping
    public ChatConversation createConversation(
            @RequestParam(required = false) String title) {

        Long userId = CurrentUser.getId();

        return conversationService.createConversation(title, userId);
    }

    /**
     * 查询当前用户的全部对话
     */
    @GetMapping
    public List<ChatConversation> getAllConversations() {

        Long userId = CurrentUser.getId();

        return conversationService.getAllConversations(userId);
    }

    /**
     * 删除当前用户的空对话
     */
    @DeleteMapping("/{id}")
    public boolean deleteEmptyConversation(@PathVariable Long id) {

        Long userId = CurrentUser.getId();

        return conversationService.deleteEmptyConversation(id, userId);
    }

    /**
     * 查询当前用户指定对话
     */
    @GetMapping("/{id}")
    public ChatConversation getConversation(@PathVariable Long id) {

        Long userId = CurrentUser.getId();

        return conversationService.getConversation(id, userId);
    }

    /**
     * 查询当前用户指定对话的聊天记录
     */
    @GetMapping("/{id}/messages")
    public List<ChatMessage> getMessages(@PathVariable Long id) {

        Long userId = CurrentUser.getId();

        return conversationService.getMessages(id, userId);
    }
}