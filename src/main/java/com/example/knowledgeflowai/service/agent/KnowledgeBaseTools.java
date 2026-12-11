package com.example.knowledgeflowai.service.agent;

import com.example.knowledgeflowai.entity.KnowledgeDocument;
import com.example.knowledgeflowai.mapper.KnowledgeDocumentMapper;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class KnowledgeBaseTools {

    private final KnowledgeDocumentMapper documentMapper;

    public KnowledgeBaseTools(KnowledgeDocumentMapper documentMapper) {
        this.documentMapper = documentMapper;
    }

    /**
     * 统计知识库文档数量
     */
    @Tool(description = "统计当前知识库中上传的文档总数量。当用户询问知识库有多少篇文档、文档总数时调用此工具。")
    public String countDocuments() {

        long count = documentMapper.countDocuments();

        return "当前知识库共有 " + count + " 篇文档。";
    }

    /**
     * 查询知识库文档列表
     */
    @Tool(description = "查询当前知识库中的文档列表，包括文档名称、文件类型、文件大小、处理状态和上传时间。当用户询问有哪些文档、文档列表或文档信息时调用此工具。")
    public String listDocuments() {

        List<KnowledgeDocument> documents = documentMapper.findAll();

        if (documents == null || documents.isEmpty()) {
            return "当前知识库中没有任何文档。";
        }

        StringBuilder result = new StringBuilder();

        result.append("知识库文档列表，共 ")
                .append(documents.size())
                .append(" 篇：\n");

        for (KnowledgeDocument document : documents) {

            result.append("\n文档ID：")
                    .append(document.getId());

            result.append("\n文档名称：")
                    .append(document.getOriginalFilename());

            result.append("\n文件类型：")
                    .append(document.getFileType());

            result.append("\n文件大小：")
                    .append(formatFileSize(document.getFileSize()));

            result.append("\n处理状态：")
                    .append(formatStatus(document.getStatus()));

            result.append("\n上传时间：")
                    .append(document.getCreatedAt());

            result.append("\n--------------------\n");
        }

        return result.toString();
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(Long fileSize) {

        if (fileSize == null) {
            return "未知";
        }

        if (fileSize < 1024) {
            return fileSize + " B";
        }

        if (fileSize < 1024 * 1024) {
            return String.format("%.2f KB", fileSize / 1024.0);
        }

        return String.format("%.2f MB", fileSize / (1024.0 * 1024.0));
    }

    /**
     * 格式化文档处理状态
     */
    private String formatStatus(Integer status) {

        if (status == null) {
            return "未知";
        }

        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "处理中";
            case 2 -> "处理成功";
            case 3 -> "处理失败";
            default -> "未知状态";
        };
    }
}