package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.entity.KnowledgeChunk;
import com.example.knowledgeflowai.entity.KnowledgeDocument;
import com.example.knowledgeflowai.mapper.KnowledgeChunkMapper;
import com.example.knowledgeflowai.mapper.KnowledgeDocumentMapper;
import com.example.knowledgeflowai.service.KnowledgeDocumentService;
import com.example.knowledgeflowai.service.vector.VectorStoreService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class KnowledgeDocumentController {

    private final KnowledgeDocumentService documentService;
    private final KnowledgeDocumentMapper documentMapper;
    private final KnowledgeChunkMapper chunkMapper;
    private final VectorStoreService vectorStoreService;

    public KnowledgeDocumentController(
            KnowledgeDocumentService documentService,
            KnowledgeDocumentMapper documentMapper,
            KnowledgeChunkMapper chunkMapper,
            VectorStoreService vectorStoreService) {

        this.documentService = documentService;
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.vectorStoreService = vectorStoreService;
    }

    @PostMapping("/upload")
    public KnowledgeDocument upload(
            @RequestParam("file") MultipartFile file) {
        return documentService.upload(file);
    }

    @GetMapping
    public List<KnowledgeDocument> list() {
        return documentMapper.findAll();
    }

    @GetMapping("/{id}")
    public KnowledgeDocument getById(@PathVariable Long id) {
        return documentMapper.findById(id);
    }

    /**
     * 根据文本块 ID 查询原始文本内容
     */
    @GetMapping("/chunks/{chunkId}")
    public KnowledgeChunk getChunkById(
            @PathVariable Long chunkId) {

        KnowledgeChunk chunk = chunkMapper.findById(chunkId);

        if (chunk == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "没有找到对应的文本块"
            );
        }

        return chunk;
    }

    @PostMapping("/{id}/parse")
    public KnowledgeDocument parse(@PathVariable Long id) {
        return documentService.parse(id);
    }

    @PostMapping("/{id}/chunk")
    public List<KnowledgeChunk> chunk(@PathVariable Long id) {
        return documentService.chunkDocument(id);
    }

    /**
     * 一键处理文档：解析 -> 分块 -> 向量化
     */
    @PostMapping("/{id}/process")
    public KnowledgeDocument process(@PathVariable Long id) {
        return documentService.process(id);
    }

    @PostMapping("/{id}/embed")
    public String embed(@PathVariable Long id) {
        int count = vectorStoreService.embedDocument(id);
        return "文档向量化成功，共处理 " + count + " 个文本块";
    }

    /**
     * 删除文档及其关联数据
     */
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {

        documentService.delete(id);

        return Map.of(
                "success", true,
                "message", "文档删除成功",
                "documentId", id
        );
    }
}