package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.security.CurrentUser;
import com.example.knowledgeflowai.service.rag.RagService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @GetMapping("/ask")
    public String ask(@RequestParam("question") String question) {
        return ragService.ask(question, CurrentUser.getId());
    }
}