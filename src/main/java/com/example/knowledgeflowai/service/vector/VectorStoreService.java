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
     * 文档向量化
     */
    public int embedDocument(Long documentId) {

        List<KnowledgeChunk> chunks =
                chunkMapper.findByDocumentId(documentId);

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
                            "chunkIndex", chunk.getChunkIndex()
                    )
            );

            documents.add(document);
        }

        vectorStore.add(documents);

        return documents.size();
    }

    /**
     * 语义检索
     */
    public List<Document> search(String query) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("检索内容不能为空");
        }

        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(5)
                // 只返回相似度不低于 0.55 的结果
                .similarityThreshold(0.55)
                .build();

        return vectorStore.similaritySearch(searchRequest);
    }

    /**
     * 删除指定文档的所有向量记录
     */
    public int deleteDocumentVectors(Long documentId) {

        String sql = """
                DELETE FROM vector_store
                WHERE metadata ->> 'documentId' = ?
                """;

        return jdbcTemplate.update(sql, documentId.toString());
    }
}