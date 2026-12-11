package com.example.knowledgeflowai.service.rag;

import java.util.List;

public record RagContext(
        String prompt,
        List<KnowledgeSource> sources
) {
}