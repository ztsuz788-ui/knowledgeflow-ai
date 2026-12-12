package com.example.knowledgeflowai.service.vector;

import com.example.knowledgeflowai.entity.KnowledgeChunk;
import com.example.knowledgeflowai.mapper.KnowledgeChunkMapper;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class VectorStoreService {

    private final VectorStore vectorStore;
    private final KnowledgeChunkMapper chunkMapper;
    private final JdbcTemplate jdbcTemplate;

    public VectorStoreService(
            VectorStore vectorStore,
            KnowledgeChunkMapper chunkMapper,
            JdbcTemplate jdbcTemplate) {

        this.vectorStore = vectorStore;
        this.chunkMapper = chunkMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 文档向量化。
     * 只处理当前用户拥有的文档分块。
     */
    public int embedDocument(Long documentId, Long userId) {

        if (documentId == null || userId == null) {
            throw new IllegalArgumentException("文档ID和用户ID不能为空");
        }

        // 只查询当前用户有权访问的文本块
        List<KnowledgeChunk> chunks =
                chunkMapper.findByDocumentId(documentId, userId);

        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalStateException("该文档没有可向量化的文本块");
        }

        List<Document> documents = new ArrayList<>();

        for (KnowledgeChunk chunk : chunks) {

            Document document = new Document(
                    chunk.getContent(),
                    Map.of(
                            "documentId", chunk.getDocumentId(),
                            "chunkId", chunk.getId(),
                            "chunkIndex", chunk.getChunkIndex(),
                            "userId", userId
                    )
            );

            documents.add(document);
        }

        // 保存向量及其元数据
        vectorStore.add(documents);

        return documents.size();
    }

    /**
     * 当前用户范围内的语义检索。
     */
    public List<Document> search(String query, Long userId) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("检索内容不能为空");
        }

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(5)
                .similarityThreshold(0.55)
                // 只检索当前用户自己的向量
                .filterExpression("userId == " + userId)
                .build();

        return vectorStore.similaritySearch(searchRequest);
    }

    /**
     * 删除当前用户指定文档的所有向量记录。
     */
    public int deleteDocumentVectors(Long documentId, Long userId) {

        if (documentId == null || userId == null) {
            throw new IllegalArgumentException("文档ID和用户ID不能为空");
        }

        String sql = """
                DELETE FROM vector_store
                WHERE metadata ->> 'documentId' = ?
                  AND metadata ->> 'userId' = ?
                """;

        return jdbcTemplate.update(
                sql,
                documentId.toString(),
                userId.toString()
        );
    }
}