package com.example.knowledgeflowai.service.impl;

import com.example.knowledgeflowai.entity.KnowledgeChunk;
import com.example.knowledgeflowai.entity.KnowledgeDocument;
import com.example.knowledgeflowai.mapper.KnowledgeChunkMapper;
import com.example.knowledgeflowai.mapper.KnowledgeDocumentMapper;
import com.example.knowledgeflowai.service.KnowledgeDocumentService;
import com.example.knowledgeflowai.service.chunk.TextChunker;
import com.example.knowledgeflowai.service.parser.DocumentParser;
import com.example.knowledgeflowai.service.vector.VectorStoreService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class KnowledgeDocumentServiceImpl implements KnowledgeDocumentService {

    private final KnowledgeDocumentMapper documentMapper;
    private final DocumentParser documentParser;
    private final KnowledgeChunkMapper chunkMapper;
    private final TextChunker textChunker;
    private final VectorStoreService vectorStoreService;

    @Value("${knowledgeflow.upload-dir:./uploads/knowledge-documents}")
    private String uploadDir;

    private static final long MAX_FILE_SIZE = 20 * 1024 * 1024;

    public KnowledgeDocumentServiceImpl(
            KnowledgeDocumentMapper documentMapper,
            DocumentParser documentParser,
            KnowledgeChunkMapper chunkMapper,
            TextChunker textChunker,
            VectorStoreService vectorStoreService) {

        this.documentMapper = documentMapper;
        this.documentParser = documentParser;
        this.chunkMapper = chunkMapper;
        this.textChunker = textChunker;
        this.vectorStoreService = vectorStoreService;
    }

    /**
     * 上传文档
     */
    @Override
    public KnowledgeDocument upload(MultipartFile file, Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("用户身份不能为空");
        }

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("文件大小不能超过20MB");
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("文件名不能为空");
        }

        String extension = originalFilename.substring(
                originalFilename.lastIndexOf('.') + 1
        ).toLowerCase();

        if (!extension.equals("pdf") && !extension.equals("txt")) {
            throw new IllegalArgumentException("目前只支持 PDF 和 TXT 文件");
        }

        String storedFilename = UUID.randomUUID() + "." + extension;

        Path uploadPath = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();

        Path targetPath = uploadPath.resolve(storedFilename);

        try {
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), targetPath);

            KnowledgeDocument document = new KnowledgeDocument();

            document.setUserId(userId);
            document.setOriginalFilename(originalFilename);
            document.setStoredFilename(storedFilename);
            document.setFilePath(targetPath.toString());
            document.setFileType(extension.toUpperCase());
            document.setFileSize(file.getSize());
            document.setStatus(0);

            int rows = documentMapper.insert(document);

            if (rows != 1) {
                Files.deleteIfExists(targetPath);
                throw new IllegalStateException("文档信息保存失败");
            }

            return document;

        } catch (IOException e) {
            throw new IllegalStateException("文件上传失败：" + e.getMessage(), e);
        }
    }

    /**
     * 解析文档
     */
    @Override
    public KnowledgeDocument parse(Long id, Long userId) {

        KnowledgeDocument document = documentMapper.findById(id, userId);

        if (document == null) {
            throw new IllegalArgumentException("文档不存在或无权访问");
        }

        try {
            documentMapper.updateStatusToProcessing(id, userId);

            Path filePath = Paths.get(document.getFilePath());

            if (!Files.exists(filePath)) {
                throw new IllegalStateException("上传的文件不存在");
            }

            String extractedText = documentParser.parse(
                    filePath,
                    document.getFileType()
            );

            extractedText = extractedText.replace("\u0000", "");

            if (extractedText.isBlank()) {
                throw new IllegalStateException("未能从文档中提取到有效文本");
            }

            int rows = documentMapper.updateExtractedText(
                    id,
                    userId,
                    extractedText
            );

            if (rows != 1) {
                throw new IllegalStateException("提取文本保存失败");
            }

            return documentMapper.findById(id, userId);

        } catch (Exception e) {

            documentMapper.updateStatusToFailed(
                    id,
                    userId,
                    e.getMessage()
            );

            throw new IllegalStateException("文档解析失败：" + e.getMessage(), e);
        }
    }

    /**
     * 文档分块
     */
    @Override
    public List<KnowledgeChunk> chunkDocument(Long id, Long userId) {

        KnowledgeDocument document = documentMapper.findById(id, userId);

        if (document == null) {
            throw new IllegalArgumentException("文档不存在或无权访问");
        }

        if (document.getStatus() != 2) {
            throw new IllegalStateException("请先完成文档解析");
        }

        String extractedText = document.getExtractedText();

        if (extractedText == null || extractedText.isBlank()) {
            throw new IllegalStateException("文档提取内容为空，无法分块");
        }

        List<String> contents = textChunker.split(extractedText);

        if (contents.isEmpty()) {
            throw new IllegalStateException("文档分块结果为空");
        }

        // 删除该用户该文档之前的旧分块
        chunkMapper.deleteByDocumentId(id, userId);

        List<KnowledgeChunk> chunks = new ArrayList<>();

        for (int i = 0; i < contents.size(); i++) {

            KnowledgeChunk chunk = new KnowledgeChunk();

            chunk.setDocumentId(id);
            chunk.setChunkIndex(i);
            chunk.setContent(contents.get(i));

            int rows = chunkMapper.insert(chunk, userId);

            if (rows != 1) {
                throw new IllegalStateException(
                        "第 " + i + " 个文本块保存失败"
                );
            }

            chunks.add(chunk);
        }

        return chunks;
    }

    /**
     * 一键处理文档：解析 -> 分块 -> 向量化
     */
    @Override
    public KnowledgeDocument process(Long id, Long userId) {

        KnowledgeDocument document = documentMapper.findById(id, userId);

        if (document == null) {
            throw new IllegalArgumentException("文档不存在或无权访问");
        }

        try {
            // 第一步：解析
            parse(id, userId);

            // 第二步：分块
            chunkDocument(id, userId);

            // 第三步：删除旧向量
            vectorStoreService.deleteDocumentVectors(id, userId);

            // 第四步：重新生成向量
            int count = vectorStoreService.embedDocument(id, userId);

            if (count <= 0) {
                throw new IllegalStateException("文档向量化结果为空");
            }

            return documentMapper.findById(id, userId);

        } catch (Exception e) {

            documentMapper.updateStatusToFailed(
                    id,
                    userId,
                    e.getMessage()
            );

            throw new IllegalStateException(
                    "文档处理失败：" + e.getMessage(), e
            );
        }
    }

    /**
     * 删除文档及其关联数据
     */
    @Override
    @Transactional
    public void delete(Long id, Long userId) {

        KnowledgeDocument document = documentMapper.findById(id, userId);

        if (document == null) {
            throw new IllegalArgumentException("文档不存在或无权访问");
        }

        // 删除当前用户该文档的向量
        vectorStoreService.deleteDocumentVectors(id, userId);

        // 删除文档记录，文本块由外键级联删除
        int rows = documentMapper.deleteById(id, userId);

        if (rows != 1) {
            throw new IllegalStateException("文档数据库记录删除失败");
        }

        // 删除本地文件
        try {
            Files.deleteIfExists(Paths.get(document.getFilePath()));
        } catch (IOException e) {
            throw new IllegalStateException("本地文件删除失败：" + e.getMessage(), e);
        }
    }
}