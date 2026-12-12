package com.example.knowledgeflowai.service.agent;

import com.example.knowledgeflowai.entity.KnowledgeDocument;
import com.example.knowledgeflowai.mapper.KnowledgeDocumentMapper;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class KnowledgeBaseTools {

    private final KnowledgeDocumentMapper documentMapper;

    public KnowledgeBaseTools(KnowledgeDocumentMapper documentMapper) {
        this.documentMapper = documentMapper;
    }

    /**
     * 从 ToolContext 获取当前用户 ID
     */
    private Long getUserId(ToolContext toolContext) {

        if (toolContext == null) {
            throw new IllegalStateException("缺少用户上下文");
        }

        Map<String, Object> context = toolContext.getContext();

        Object userIdValue = context.get("userId");

        if (!(userIdValue instanceof Number number)) {
            throw new IllegalStateException("用户身份信息无效");
        }

        return number.longValue();
    }

    /**
     * 统计当前用户的知识库文档数量
     */
    @Tool(description = "统计当前登录用户知识库中上传的文档总数量。当用户询问知识库有多少篇文档、文档总数时调用此工具。")
    public String countDocuments(ToolContext toolContext) {

        Long userId = getUserId(toolContext);

        long count = documentMapper.countDocuments(userId);

        return "当前知识库共有 " + count + " 篇文档。";
    }

    /**
     * 查询当前用户的知识库文档列表
     */
    @Tool(description = "查询当前登录用户知识库中的文档列表，包括文档名称、文件类型、文件大小、处理状态和上传时间。当用户询问有哪些文档、文档列表或文档信息时调用此工具。")
    public String listDocuments(ToolContext toolContext) {

        Long userId = getUserId(toolContext);

        List<KnowledgeDocument> documents =
                documentMapper.findAll(userId);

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

        return String.format(
                "%.2f MB",
                fileSize / (1024.0 * 1024.0)
        );
    }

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