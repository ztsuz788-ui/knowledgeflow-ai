package com.example.knowledgeflowai.mapper;

import com.example.knowledgeflowai.entity.KnowledgeDocument;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface KnowledgeDocumentMapper {

    // 统计当前用户的文档数量
    @Select("""
        SELECT COUNT(*)
        FROM knowledge_document
        WHERE user_id = #{userId}
        """)
    long countDocuments(@Param("userId") Long userId);

    // 新增文档，同时保存所属用户
    @Insert("""
        INSERT INTO knowledge_document (
            user_id,
            original_filename,
            stored_filename,
            file_path,
            file_type,
            file_size,
            status
        ) VALUES (
            #{userId},
            #{originalFilename},
            #{storedFilename},
            #{filePath},
            #{fileType},
            #{fileSize},
            #{status}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(KnowledgeDocument document);

    // 根据文档ID和用户ID查询
    @Select("""
        SELECT *
        FROM knowledge_document
        WHERE id = #{id}
          AND user_id = #{userId}
        """)
    KnowledgeDocument findById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    // 查询当前用户的全部文档
    @Select("""
        SELECT *
        FROM knowledge_document
        WHERE user_id = #{userId}
        ORDER BY created_at DESC
        """)
    List<KnowledgeDocument> findAll(@Param("userId") Long userId);

    // 更新处理状态：处理中
    @Update("""
        UPDATE knowledge_document
        SET status = 1,
            error_message = NULL,
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
          AND user_id = #{userId}
        """)
    int updateStatusToProcessing(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    // 保存解析文本
    @Update("""
        UPDATE knowledge_document
        SET extracted_text = #{extractedText},
            status = 2,
            error_message = NULL,
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
          AND user_id = #{userId}
        """)
    int updateExtractedText(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("extractedText") String extractedText
    );

    // 更新处理状态：失败
    @Update("""
        UPDATE knowledge_document
        SET status = 3,
            error_message = #{errorMessage},
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
          AND user_id = #{userId}
        """)
    int updateStatusToFailed(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("errorMessage") String errorMessage
    );

    // 只能删除当前用户自己的文档
    @Delete("""
        DELETE FROM knowledge_document
        WHERE id = #{id}
          AND user_id = #{userId}
        """)
    int deleteById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );
}