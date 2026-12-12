package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.security.CurrentUser;
import com.example.knowledgeflowai.service.vector.VectorStoreService;
import org.springframework.ai.document.Document;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeSearchController {

    private final VectorStoreService vectorStoreService;

    public KnowledgeSearchController(VectorStoreService vectorStoreService) {
        this.vectorStoreService = vectorStoreService;
    }

    /**
     * 语义检索
     */
    @GetMapping("/search")
    public List<Document> search(
            @RequestParam("query") String query) {

        return vectorStoreService.search(query, CurrentUser.getId());
    }
}