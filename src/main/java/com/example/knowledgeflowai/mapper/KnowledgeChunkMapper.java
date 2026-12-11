package com.example.knowledgeflowai.mapper;

import com.example.knowledgeflowai.entity.KnowledgeChunk;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Delete;

import java.util.List;

@Mapper
public interface KnowledgeChunkMapper {

    /**
     * 插入一条文本分块记录
     */
    @Insert("""
        INSERT INTO knowledge_chunk (
            document_id,
            chunk_index,
            content
        ) VALUES (
            #{documentId},
            #{chunkIndex},
            #{content}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(KnowledgeChunk chunk);

    /**
     * 根据文档 ID 查询所有文本块
     */
    @Select("""
        SELECT *
        FROM knowledge_chunk
        WHERE document_id = #{documentId}
        ORDER BY chunk_index ASC
        """)
    List<KnowledgeChunk> findByDocumentId(
            @Param("documentId") Long documentId
    );

    /**
     * 根据文本块 ID 查询单个文本块
     */
    @Select("""
        SELECT *
        FROM knowledge_chunk
        WHERE id = #{id}
        """)
    KnowledgeChunk findById(@Param("id") Long id);

    /**
     * 删除某个文档之前生成的所有文本块
     */
    @Delete("""
        DELETE FROM knowledge_chunk
        WHERE document_id = #{documentId}
        """)
    int deleteByDocumentId(
            @Param("documentId") Long documentId
    );
}