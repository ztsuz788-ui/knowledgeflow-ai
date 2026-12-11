package com.example.knowledgeflowai.service.rag;

public record KnowledgeSource(
        Long documentId,
        Long chunkId,
        Integer chunkIndex,
        String fileName
) {
}