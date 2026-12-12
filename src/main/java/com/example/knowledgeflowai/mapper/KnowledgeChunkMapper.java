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
     * 插入文本分块。
     * 只有文档属于当前用户时，才允许插入。
     */
    @Insert("""
            INSERT INTO knowledge_chunk (
                document_id,
                chunk_index,
                content
            )
            SELECT
                id,
                #{chunk.chunkIndex},
                #{chunk.content}
            FROM knowledge_document
            WHERE id = #{chunk.documentId}
              AND user_id = #{userId}
            """)
    @Options(useGeneratedKeys = true, keyProperty = "chunk.id")
    int insert(
            @Param("chunk") KnowledgeChunk chunk,
            @Param("userId") Long userId
    );

    /**
     * 查询当前用户指定文档的全部文本块。
     */
    @Select("""
            SELECT kc.*
            FROM knowledge_chunk kc
            INNER JOIN knowledge_document kd
                ON kc.document_id = kd.id
            WHERE kc.document_id = #{documentId}
              AND kd.user_id = #{userId}
            ORDER BY kc.chunk_index ASC
            """)
    List<KnowledgeChunk> findByDocumentId(
            @Param("documentId") Long documentId,
            @Param("userId") Long userId
    );

    /**
     * 根据文本块 ID 查询。
     * 必须验证所属文档属于当前用户。
     */
    @Select("""
            SELECT kc.*
            FROM knowledge_chunk kc
            INNER JOIN knowledge_document kd
                ON kc.document_id = kd.id
            WHERE kc.id = #{id}
              AND kd.user_id = #{userId}
            """)
    KnowledgeChunk findById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    /**
     * 删除当前用户指定文档的全部文本块。
     */
    @Delete("""
            DELETE FROM knowledge_chunk kc
            USING knowledge_document kd
            WHERE kc.document_id = kd.id
              AND kc.document_id = #{documentId}
              AND kd.user_id = #{userId}
            """)
    int deleteByDocumentId(
            @Param("documentId") Long documentId,
            @Param("userId") Long userId
    );
}