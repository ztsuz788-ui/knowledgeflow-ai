package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.entity.ChatConversation;
import com.example.knowledgeflowai.entity.ChatMessage;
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

        return conversationService.createConversation(title);
    }

    /**
     * 查询全部对话
     */
    @GetMapping
    public List<ChatConversation> getAllConversations() {
        return conversationService.getAllConversations();
    }

    /**
     * 删除空对话
     */
    @DeleteMapping("/{id}")
    public boolean deleteEmptyConversation(@PathVariable Long id) {
        return conversationService.deleteEmptyConversation(id);
    }

    /**
     * 查询指定对话
     */
    @GetMapping("/{id}")
    public ChatConversation getConversation(@PathVariable Long id) {
        return conversationService.getConversation(id);
    }

    /**
     * 查询指定对话的聊天记录
     */
    @GetMapping("/{id}/messages")
    public List<ChatMessage> getMessages(@PathVariable Long id) {
        return conversationService.getMessages(id);
    }
}