package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.entity.KnowledgeChunk;
import com.example.knowledgeflowai.entity.KnowledgeDocument;
import com.example.knowledgeflowai.mapper.KnowledgeChunkMapper;
import com.example.knowledgeflowai.mapper.KnowledgeDocumentMapper;
import com.example.knowledgeflowai.service.KnowledgeDocumentService;
import com.example.knowledgeflowai.service.vector.VectorStoreService;
import com.example.knowledgeflowai.security.CurrentUser;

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

    /**
     * 获取当前登录用户 ID
     */
    private Long currentUserId() {
        return CurrentUser.getId();
    }

    /**
     * 上传文档
     */
    @PostMapping("/upload")
    public KnowledgeDocument upload(
            @RequestParam("file") MultipartFile file) {

        Long userId = currentUserId();

        return documentService.upload(file, userId);
    }

    /**
     * 查询当前用户的文档列表
     */
    @GetMapping
    public List<KnowledgeDocument> list() {

        Long userId = currentUserId();

        return documentMapper.findAll(userId);
    }

    /**
     * 查询当前用户的指定文档
     */
    @GetMapping("/{id}")
    public KnowledgeDocument getById(
            @PathVariable Long id) {

        Long userId = currentUserId();

        KnowledgeDocument document =
                documentMapper.findById(id, userId);

        if (document == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "文档不存在"
            );
        }

        return document;
    }

    /**
     * 根据文本块 ID 查询原始文本内容
     */
    @GetMapping("/chunks/{chunkId}")
    public KnowledgeChunk getChunkById(
            @PathVariable Long chunkId) {

        Long userId = currentUserId();

        KnowledgeChunk chunk =
                chunkMapper.findById(chunkId, userId);

        if (chunk == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "没有找到对应的文本块"
            );
        }

        return chunk;
    }

    /**
     * 解析文档
     */
    @PostMapping("/{id}/parse")
    public KnowledgeDocument parse(
            @PathVariable Long id) {

        Long userId = currentUserId();

        return documentService.parse(id, userId);
    }

    /**
     * 文档分块
     */
    @PostMapping("/{id}/chunk")
    public List<KnowledgeChunk> chunk(
            @PathVariable Long id) {

        Long userId = currentUserId();

        return documentService.chunkDocument(id, userId);
    }

    /**
     * 一键处理文档：解析 -> 分块 -> 向量化
     */
    @PostMapping("/{id}/process")
    public KnowledgeDocument process(
            @PathVariable Long id) {

        Long userId = currentUserId();

        return documentService.process(id, userId);
    }

    /**
     * 单独执行向量化
     */
    @PostMapping("/{id}/embed")
    public String embed(
            @PathVariable Long id) {

        Long userId = currentUserId();

        // 先验证文档属于当前用户
        KnowledgeDocument document =
                documentMapper.findById(id, userId);

        if (document == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "文档不存在"
            );
        }

        int count = vectorStoreService.embedDocument(id, userId);

        return "文档向量化成功，共处理 " + count + " 个文本块";
    }

    /**
     * 删除文档及其关联数据
     */
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(
            @PathVariable Long id) {

        Long userId = currentUserId();

        documentService.delete(id, userId);

        return Map.of(
                "success", true,
                "message", "文档删除成功",
                "documentId", id
        );
    }
}