package com.example.knowledgeflowai.service;

import com.example.knowledgeflowai.entity.KnowledgeChunk;
import com.example.knowledgeflowai.entity.KnowledgeDocument;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface KnowledgeDocumentService {

    KnowledgeDocument upload(MultipartFile file, Long userId);

    KnowledgeDocument parse(Long id, Long userId);

    List<KnowledgeChunk> chunkDocument(Long id, Long userId);

    KnowledgeDocument process(Long id, Long userId);

    void delete(Long id, Long userId);
}