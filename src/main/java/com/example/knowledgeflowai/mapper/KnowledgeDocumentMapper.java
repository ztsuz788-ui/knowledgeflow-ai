package com.example.knowledgeflowai.mapper;

import com.example.knowledgeflowai.entity.KnowledgeDocument;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface KnowledgeDocumentMapper {

    @Select("""
    SELECT COUNT(*)
    FROM knowledge_document
    """)
    long countDocuments();

    @Insert("""
        INSERT INTO knowledge_document (
            original_filename,
            stored_filename,
            file_path,
            file_type,
            file_size,
            status
        ) VALUES (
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


    @Select("""
        SELECT *
        FROM knowledge_document
        WHERE id = #{id}
    """)
    KnowledgeDocument findById(@Param("id") Long id);


    @Select("""
        SELECT
            id,
            original_filename,
            stored_filename,
            file_path,
            file_type,
            file_size,
            status,
            error_message,
            created_at,
            updated_at
        FROM knowledge_document
        ORDER BY created_at DESC
    """)
    List<KnowledgeDocument> findAll();


    @Update("""
        UPDATE knowledge_document
        SET status = 1,
            error_message = NULL,
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
    """)
    int updateStatusToProcessing(@Param("id") Long id);


    @Update("""
        UPDATE knowledge_document
        SET extracted_text = #{extractedText},
            status = 2,
            error_message = NULL,
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
    """)
    int updateExtractedText(
            @Param("id") Long id,
            @Param("extractedText") String extractedText
    );


    @Update("""
        UPDATE knowledge_document
        SET status = 3,
            error_message = #{errorMessage},
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
    """)
    int updateStatusToFailed(
            @Param("id") Long id,
            @Param("errorMessage") String errorMessage
    );

    @org.apache.ibatis.annotations.Delete("""
    DELETE FROM knowledge_document
    WHERE id = #{id}
""")
    int deleteById(@Param("id") Long id);
}