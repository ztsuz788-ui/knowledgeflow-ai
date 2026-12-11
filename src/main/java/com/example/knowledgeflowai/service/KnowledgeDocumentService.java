package com.example.knowledgeflowai.service;

import com.example.knowledgeflowai.entity.KnowledgeChunk;
import com.example.knowledgeflowai.entity.KnowledgeDocument;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface KnowledgeDocumentService {

    KnowledgeDocument upload(MultipartFile file);

    KnowledgeDocument parse(Long id);

    List<KnowledgeChunk> chunkDocument(Long id);

    KnowledgeDocument process(Long id);

    void delete(Long id);
}